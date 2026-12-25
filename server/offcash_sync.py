"""OffCash REST sync v1, single-host SQLite service. Run behind HTTPS proxy.

No payment-gateway credentials, private signing keys, or PIN hashes are accepted.
Tokens are per-device; tenant isolation is derived only from the authenticated token.
"""
import argparse
import hashlib
import json
import os
import re
import secrets
import sqlite3
import time
import uuid
from contextlib import contextmanager
from urllib.parse import parse_qs
from wsgiref.simple_server import make_server

MAX_BODY = 2 * 1024 * 1024
MAX_RESPONSE = 6 * 1024 * 1024
CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
DEVICE_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
TYPES = set("""orders order_items payments stock_movements cash_movements audit_logs
products categories dining_tables outlets customers point_ledger users suppliers
purchase_orders purchase_order_items shifts expenses promos vouchers""".split())
GLOBAL = {"users", "audit_logs"}
NO_DELETE = {"orders", "order_items", "payments", "stock_movements", "point_ledger", "audit_logs", "cash_movements"}
FORBIDDEN = {"pin", "pinhash", "hashpin", "password", "secret", "token", "apikey", "privatekey", "kuncidatabase", "kodepemulihan", "recoverycode", "recoveryhash"}
SCHEMA = """
CREATE TABLE IF NOT EXISTS stores(id TEXT PRIMARY KEY, name TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS devices(token_hash TEXT PRIMARY KEY, store_id TEXT NOT NULL REFERENCES stores(id),
 device_id TEXT, code TEXT NOT NULL, can_invite INTEGER NOT NULL, revoked INTEGER NOT NULL DEFAULT 0,
 UNIQUE(store_id, device_id), UNIQUE(store_id, code));
CREATE TABLE IF NOT EXISTS invites(code_hash TEXT PRIMARY KEY, store_id TEXT NOT NULL REFERENCES stores(id),
 issuer TEXT NOT NULL, outlets TEXT NOT NULL, until_ms INTEGER NOT NULL, used INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS records(store_id TEXT NOT NULL, type TEXT NOT NULL, id TEXT NOT NULL,
 outlet TEXT NOT NULL, updated INTEGER NOT NULL, operation TEXT NOT NULL, payload TEXT NOT NULL,
 PRIMARY KEY(store_id,type,id));
CREATE TABLE IF NOT EXISTS events(seq INTEGER PRIMARY KEY AUTOINCREMENT, store_id TEXT NOT NULL,
 type TEXT NOT NULL, id TEXT NOT NULL, outlet TEXT NOT NULL, updated INTEGER NOT NULL,
 operation TEXT NOT NULL, payload TEXT NOT NULL);
CREATE INDEX IF NOT EXISTS events_scope ON events(store_id,outlet,seq);
CREATE TABLE IF NOT EXISTS rate(bucket TEXT PRIMARY KEY, window INTEGER NOT NULL, count INTEGER NOT NULL);
"""

def now(): return time.time_ns() // 1_000_000
def digest(v): return hashlib.sha256(v.encode("utf-8")).hexdigest()
def dump(v): return json.dumps(v, ensure_ascii=False, separators=(",", ":"), sort_keys=True, allow_nan=False)
def ident(v): return isinstance(v,str) and bool(re.fullmatch(r"[A-Za-z0-9_-]{1,128}",v))
def code_norm(v):
    if not isinstance(v,str): return ""
    return re.sub(r"[ -]", "", v).upper()
def valid_code(v): return len(v)==10 and all(c in CODE_ALPHABET for c in v)

def valid_payload(value, depth=0):
    if depth > 32: return False
    if isinstance(value, dict):
        if any(not isinstance(k,str) or re.sub(r"[^a-z0-9]","",k.lower()) in FORBIDDEN for k in value): return False
        return all(valid_payload(v,depth+1) for v in value.values())
    if isinstance(value,list): return len(value)<=500 and all(valid_payload(v,depth+1) for v in value)
    if isinstance(value,str): return len(value)<=100_000
    return value is None or type(value) in (bool,int,float)

class Problem(Exception):
    def __init__(self, status, message):
        self.status, self.message = status, message

class Service:
    def __init__(self, filename):
        self.filename = os.fspath(filename)
        with self.connect() as db:
            db.executescript(SCHEMA)
    @contextmanager
    def connect(self):
        db = sqlite3.connect(self.filename, timeout=15)
        db.row_factory = sqlite3.Row
        db.execute("PRAGMA foreign_keys=ON")
        db.execute("PRAGMA busy_timeout=15000")
        db.execute("PRAGMA journal_mode=WAL")
        try:
            yield db
            db.commit()
        except BaseException:
            db.rollback()
            raise
        finally:
            db.close()
    def provision(self,name,code="A1"):
        if not name.strip() or len(name)>120 or not re.fullmatch(r"[A-Z0-9]{2}",code):
            raise ValueError("Nama toko/kode perangkat tidak valid")
        store, token = uuid.uuid4().hex, secrets.token_urlsafe(32)
        with self.connect() as db:
            db.execute("INSERT INTO stores VALUES(?,?)",(store,name))
            db.execute("INSERT INTO devices VALUES(?,?,NULL,?,1,0)",(digest(token),store,code))
        return {"storeId":store,"token":token,"deviceCode":code}
    def revoke(self,store,code):
        with self.connect() as db:
            return db.execute("UPDATE devices SET revoked=1 WHERE store_id=? AND code=?",(store,code)).rowcount
    def revoke_secondary(self,db,dev,body):
        if not dev["can_invite"]: raise Problem(403,"Hanya perangkat utama")
        code=body.get("deviceCode")
        if not isinstance(code,str) or not re.fullmatch(r"[A-Z0-9]{2}",code):
            raise Problem(400,"Kode perangkat tidak valid")
        n=db.execute("UPDATE devices SET revoked=1 WHERE store_id=? AND code=? AND can_invite=0",
                     (dev["store_id"],code)).rowcount
        if not n: raise Problem(404,"Perangkat tambahan tidak ditemukan")
        db.execute("UPDATE invites SET used=1 WHERE store_id=?",(dev["store_id"],))
        return {"revoked":True,"deviceCode":code}

    def auth(self,db,environ):
        raw = environ.get("HTTP_AUTHORIZATION","")
        device = environ.get("HTTP_X_DEVICE_ID","")
        if not raw.startswith("Bearer ") or not ident(device) or len(raw)>160: raise Problem(401,"Kredensial tidak valid")
        row = db.execute("SELECT * FROM devices WHERE token_hash=? AND revoked=0",(digest(raw[7:]),)).fetchone()
        if row is None: raise Problem(401,"Kredensial tidak valid")
        if row["device_id"] is None:
            # Initial token can only be bound on health and never transferred to another device.
            if environ["PATH_INFO"]!="/v1/health": raise Problem(403,"Tes koneksi dahulu")
            try: db.execute("UPDATE devices SET device_id=? WHERE token_hash=? AND device_id IS NULL",(device,row["token_hash"]))
            except sqlite3.IntegrityError: raise Problem(403,"Perangkat sudah terdaftar")
        elif row["device_id"] != device: raise Problem(403,"Perangkat berbeda")
        return row, device
    def outlets(self,db,store):
        rows=db.execute("SELECT id,payload FROM records WHERE store_id=? AND type='outlets' AND operation='UPSERT'",(store,))
        return sorted(r["id"] for r in rows if json.loads(r["payload"]).get("deletedAt") is None)
    def rate(self,db,key,limit):
        window=now()//60000
        db.execute("INSERT INTO rate VALUES(?,?,1) ON CONFLICT(bucket) DO UPDATE SET count=CASE WHEN window=excluded.window THEN count+1 ELSE 1 END,window=excluded.window",(key,window))
        return db.execute("SELECT count FROM rate WHERE bucket=?",(key,)).fetchone()[0] <= limit
    def parse_outlets(self,body):
        v=body.get("outletIds")
        if not isinstance(v,list) or not 1<=len(v)<=100 or not all(ident(x) for x in v) or len(set(v))!=len(v):
            raise Problem(400,"Outlet tidak valid")
        return sorted(v)
    def invite(self,db,dev,body):
        if not dev["can_invite"]: raise Problem(403,"Hanya perangkat utama yang membuat pairing")
        outlets=self.parse_outlets(body)
        if outlets!=self.outlets(db,dev["store_id"]): raise Problem(409,"Sinkronkan seluruh outlet terlebih dahulu")
        if not self.rate(db,"invite:"+dev["token_hash"],5): return 429,{"error":"Terlalu banyak permintaan"}
        db.execute("DELETE FROM invites WHERE until_ms < ? OR used=1",(now(),))
        db.execute("UPDATE invites SET used=1 WHERE issuer=?",(dev["token_hash"],))
        expires=now()+5*60*1000
        for _ in range(10):
            code="".join(secrets.choice(CODE_ALPHABET) for _ in range(10))
            try:
                db.execute("INSERT INTO invites VALUES(?,?,?,?,?,0)",(digest(code),dev["store_id"],dev["token_hash"],dump(outlets),expires))
                return 200,{"code":code,"expiresAt":expires,"outletIds":outlets}
            except sqlite3.IntegrityError: continue
        raise Problem(503,"Tidak bisa membuat kode")
    def redeem(self,db,environ,body):
        # Atomic spend on every attempt, including invalid/rate-limited codes.
        peer=environ.get("REMOTE_ADDR","unknown")[:128]
        ip_ok=self.rate(db,"redeem-ip:"+peer,12)
        global_ok=self.rate(db,"redeem-global",120)
        db.execute("DELETE FROM rate WHERE window < ?",(now()//60000-10,))
        if not ip_ok or not global_ok: return 429,{"error":"Terlalu banyak percobaan; tunggu sebentar"}
        code=code_norm(body.get("code"))
        device=body.get("deviceId")
        if not valid_code(code) or not ident(device): return 400,{"error":"Kode/perangkat tidak valid"}
        try: outlets=self.parse_outlets(body)
        except Problem: return 400,{"error":"Outlet tidak valid"}
        inv=db.execute("SELECT * FROM invites WHERE code_hash=? AND used=0 AND until_ms>? AND EXISTS (SELECT 1 FROM devices WHERE token_hash=issuer AND revoked=0)",(digest(code),now())).fetchone()
        if inv is None: return 404,{"error":"Kode salah, kedaluwarsa, atau sudah digunakan"}
        store=inv["store_id"]
        if outlets!=json.loads(inv["outlets"]) or outlets!=self.outlets(db,store):
            return 409,{"error":"Outlet berbeda. Pulihkan backup HP utama lebih dahulu."}
        old=db.execute("SELECT * FROM devices WHERE store_id=? AND device_id=?",(store,device)).fetchone()
        if old is not None and old["can_invite"]:
            return 409,{"error":"HP utama tidak boleh dipasangkan ulang"}
        token=secrets.token_urlsafe(32)
        if old is not None:
            # A fresh Owner-issued invitation can recover a previously paired device.
            # Never reuse a two-character code for some other device, and invalidate
            # the previous token (including a token lost on an interrupted response).
            short=old["code"]
            db.execute("UPDATE devices SET token_hash=?, revoked=0 WHERE token_hash=?",(digest(token),old["token_hash"]))
        else:
            used={r["code"] for r in db.execute("SELECT code FROM devices WHERE store_id=?",(store,))}
            short=next((a+b for a in DEVICE_ALPHABET for b in DEVICE_ALPHABET if a+b not in used),None)
            if short is None: return 409,{"error":"Batas perangkat tercapai"}
            db.execute("INSERT INTO devices VALUES(?,?,?,?,0,0)",(digest(token),store,device,short))
        db.execute("UPDATE invites SET used=1 WHERE code_hash=?",(digest(code),))
        return 200,{"token":token,"deviceCode":short,"outletIds":outlets}
    def validate_change(self,c):
        if not isinstance(c,dict): raise ValueError("Perubahan bukan objek")
        typ, eid, out, updated, op, p=(c.get(k) for k in ("entityType","entityId","outletId","updatedAt","operasi","payload"))
        op=op or "UPSERT"
        if typ not in TYPES or not ident(eid) or not (ident(out) or out=="" and typ in GLOBAL):
            raise ValueError("Tipe, ID, atau outlet tidak valid")
        if typ=="outlets" and out!=eid: raise ValueError("ID outlet tidak cocok")
        if type(updated) is not int or not 0<=updated<=now()+5*60*1000: raise ValueError("Waktu perubahan tidak valid")
        if op not in ("UPSERT","DELETE") or op=="DELETE" and typ in NO_DELETE:
            raise ValueError("Operasi tidak diizinkan")
        if not isinstance(p,dict) or not valid_payload(p): raise ValueError("Payload tidak aman")
        if p.get("id") not in (None,eid) or ("outletId" in p and (p.get("outletId") or "")!=out):
            raise ValueError("Identitas payload tidak cocok")
        if typ=="orders" and (p.get("status") not in {"PAID","VOID","MERGED"}): raise ValueError("Hanya transaksi final")
        payload=dump(p)
        if len(payload.encode("utf-8")) > 128*1024: raise ValueError("Payload terlalu besar")
        return typ,eid,out,updated,op,payload
    def push(self,db,dev,device,body):
        if body.get("deviceId")!=device: raise Problem(403,"Perangkat berbeda")
        changes=body.get("changes")
        if not isinstance(changes,list) or len(changes)>200: raise Problem(400,"Batas 200 perubahan")
        accepted,rejected=[],[]
        store=dev["store_id"]
        for c in changes:
            eid=c.get("entityId") if isinstance(c,dict) else None
            if not ident(eid): raise Problem(400,"ID perubahan tidak valid")
            try:
                typ,eid,out,t,op,p=self.validate_change(c)
                if not dev["can_invite"]:
                    if typ == "outlets" or (out and out not in self.outlets(db,store)):
                        raise ValueError("Outlet bukan milik perangkat")
                    if typ == "users":
                        raise ValueError("Pengguna dikelola perangkat utama")
                # An open shift is deliberately local; drain legacy queued entries
                # without propagating them. Closing the shift sends the final record.
                if typ=="shifts" and op=="UPSERT" and json.loads(p).get("selesai") is None:
                    accepted.append(eid); continue
                old=db.execute("SELECT * FROM records WHERE store_id=? AND type=? AND id=?",(store,typ,eid)).fetchone()
                if old is not None:
                    if old["outlet"]!=out: raise ValueError("Record tidak boleh berganti outlet")
                    if old["updated"]==t and (old["operation"],old["payload"])!=(op,p):
                        raise ValueError("Konflik versi sama; tinjau data")
                    if old["updated"] > t and (old["operation"],old["payload"]) != (op,p):
                        raise ValueError("Versi server lebih baru")
                    if old["updated"]>=t:
                        accepted.append(eid); continue
                db.execute("INSERT INTO records VALUES(?,?,?,?,?,?,?) ON CONFLICT DO UPDATE SET updated=excluded.updated,operation=excluded.operation,payload=excluded.payload",(store,typ,eid,out,t,op,p))
                db.execute("INSERT INTO events(store_id,type,id,outlet,updated,operation,payload) VALUES(?,?,?,?,?,?,?)",(store,typ,eid,out,t,op,p))
                accepted.append(eid)
            except (ValueError,TypeError,RecursionError) as exc:
                # Never return raw payload or credentials.
                rejected.append({"entityId":eid,"alasan":str(exc) if isinstance(exc,ValueError) and str(exc) in {
                    "Outlet bukan milik perangkat","Pengguna dikelola perangkat utama","Versi server lebih baru","Perubahan bukan objek","Tipe, ID, atau outlet tidak valid","ID outlet tidak cocok","Waktu perubahan tidak valid","Operasi tidak diizinkan","Payload tidak aman","Identitas payload tidak cocok","Hanya transaksi final","Payload terlalu besar","Record tidak boleh berganti outlet","Konflik versi sama; tinjau data"} else "Payload tidak valid"})
        return {"accepted":accepted,"rejected":rejected,"serverTime":now()}
    def pull(self,db,dev,environ):
        q=parse_qs(environ.get("QUERY_STRING",""),keep_blank_values=True)
        outlet=q.get("outletId",[""])[0]
        if not ident(outlet): raise Problem(400,"Outlet tidak valid")
        try:
            cursor=int(q.get("cursor",["0"])[0]); limit=int(q.get("limit",["500"])[0])
            if cursor<0 or cursor>2**63-1 or not 1<=limit<=500: raise ValueError()
        except ValueError: raise Problem(400,"Cursor atau limit tidak valid")
        rows=db.execute("SELECT * FROM events WHERE store_id=? AND outlet IN (?, '') AND seq>? ORDER BY seq LIMIT ?",(dev["store_id"],outlet,cursor,limit+1)).fetchall()
        changes=[]; size=0; last=cursor
        for r in rows[:limit]:
            c={"entityType":r["type"],"entityId":r["id"],"outletId":r["outlet"],"updatedAt":r["updated"],"operasi":r["operation"],"payload":json.loads(r["payload"])}
            size+=len(dump(c).encode("utf-8"))+1
            if size>MAX_RESPONSE: break
            changes.append(c); last=r["seq"]
        return {"changes":changes,"nextCursor":str(last),"hasMore":len(rows)>len(changes),"serverTime":now()}
    def read(self,environ):
        try: length=int(environ.get("CONTENT_LENGTH","0"))
        except ValueError: raise Problem(400,"Ukuran tidak valid")
        if not 0<length<=MAX_BODY: raise Problem(413,"Permintaan terlalu besar atau kosong")
        try: b=json.loads(environ["wsgi.input"].read(length))
        except (ValueError,RecursionError): raise Problem(400,"JSON tidak valid")
        if not isinstance(b,dict): raise Problem(400,"JSON harus objek")
        return b
    def __call__(self,environ,start_response):
        path,method=environ["PATH_INFO"],environ["REQUEST_METHOD"]
        status=200
        try:
            with self.connect() as db:
                db.execute("BEGIN IMMEDIATE")
                if path=="/v1/pairing/redeem" and method=="POST":
                    status,out=self.redeem(db,environ,self.read(environ))
                else:
                    if (method,path) not in {("GET","/v1/health"),("POST","/v1/pairing/invite"),("POST","/v1/pairing/revoke"),("POST","/v1/sync/push"),("GET","/v1/sync/pull")}:
                        raise Problem(404,"Endpoint tidak tersedia")
                    dev,device=self.auth(db,environ)
                    if path=="/v1/health": out={"ok":True,"serverTime":now(),"deviceCode":dev["code"],"pairing":True}
                    elif path=="/v1/pairing/revoke": out=self.revoke_secondary(db,dev,self.read(environ))
                    elif path=="/v1/pairing/invite": status,out=self.invite(db,dev,self.read(environ))
                    elif path=="/v1/sync/push": out=self.push(db,dev,device,self.read(environ))
                    else: out=self.pull(db,dev,environ)
        except Problem as e: status,out=e.status,{"error":e.message}
        except (sqlite3.Error,ValueError,TypeError,RecursionError): status,out=503,{"error":"Server tidak dapat memproses permintaan"}
        b=dump(out).encode("utf-8")
        reason={200:"OK",400:"Bad Request",401:"Unauthorized",403:"Forbidden",404:"Not Found",409:"Conflict",413:"Payload Too Large",429:"Too Many Requests",503:"Service Unavailable"}[status]
        start_response(f"{status} {reason}",[("Content-Type","application/json; charset=utf-8"),("Content-Length",str(len(b))),("Cache-Control","no-store"),("X-Content-Type-Options","nosniff")])
        return [b]

def main():
    os.umask(0o077)
    p=argparse.ArgumentParser()
    p.add_argument("--db",default=os.environ.get("OFFCASH_DB","offcash.sqlite3"))
    sub=p.add_subparsers(dest="action",required=True)
    c=sub.add_parser("provision"); c.add_argument("name"); c.add_argument("--code",default="A1")
    r=sub.add_parser("revoke"); r.add_argument("store"); r.add_argument("code")
    run=sub.add_parser("dev"); run.add_argument("--port",type=int,default=8765)
    a=p.parse_args(); svc=Service(a.db)
    if a.action=="provision": print(dump(svc.provision(a.name,a.code)))
    elif a.action=="revoke": print("Revoked:",svc.revoke(a.store,a.code))
    else:
        # Local test only. Never expose this development server to the internet.
        with make_server("127.0.0.1",a.port,svc) as server: server.serve_forever()
if __name__=="__main__": main()
