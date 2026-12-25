import io, json, tempfile, unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from offcash_sync import Service, now, digest

class SyncTest(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.service=Service(Path(self.tmp.name)/"db")
        self.a=self.service.provision("Toko A")
        self.b=self.service.provision("Toko B")
        self.dev="hp-utama"
        self.assertEqual(self.req("GET","/v1/health",self.a,self.dev)[0],200)
        self.assertEqual(self.req("GET","/v1/health",self.b,"hp-b")[0],200)
    def tearDown(self): self.tmp.cleanup()
    def req(self,method,path,auth=None,dev="",body=None,peer="127.0.0.1"):
        route,_,query=path.partition("?")
        data=json.dumps(body).encode() if body is not None else b""
        env={"PATH_INFO":route,"REQUEST_METHOD":method,"HTTP_X_DEVICE_ID":dev,"QUERY_STRING":query,
             "CONTENT_LENGTH":str(len(data)),"wsgi.input":io.BytesIO(data),"REMOTE_ADDR":peer}
        if auth: env["HTTP_AUTHORIZATION"]="Bearer "+auth["token"]
        result=[]
        raw=b"".join(self.service(env,lambda status,headers:result.append(int(status.split()[0]))))
        return result[0],json.loads(raw)
    def change(self,typ,eid,out,**payload):
        return dict(entityType=typ,entityId=eid,outletId=out,operasi="UPSERT",updatedAt=now(),payload=dict(id=eid,**payload))
    def push(self,changes,auth=None,dev=None):
        auth=auth or self.a; dev=dev or self.dev
        return self.req("POST","/v1/sync/push",auth,dev,{"deviceId":dev,"changes":changes})
    def seed(self):
        c=self.change("outlets","out-A","out-A",nama="Toko A",kodeStruk="TA",mode="RETAIL")
        self.assertEqual(self.push([c])[1]["accepted"],["out-A"])
        return c
    def invite(self):
        status,result=self.req("POST","/v1/pairing/invite",self.a,self.dev,{"outletIds":["out-A"]})
        self.assertEqual(status,200)
        return result
    def redeem(self,invite,dev="hp-dua",outlets=None,peer="127.0.0.1"):
        return self.req("POST","/v1/pairing/redeem",body={"code":invite["code"],"deviceId":dev,"outletIds":outlets or ["out-A"]},peer=peer)
    def test_pairing_and_bidirectional_sync(self):
        self.seed(); invite=self.invite()
        status,paired=self.redeem(invite); self.assertEqual(status,200)
        self.assertNotEqual(paired["deviceCode"],self.a["deviceCode"])
        self.assertEqual(self.redeem(invite,"hp-tiga")[0],404)
        self.assertEqual(self.req("POST","/v1/pairing/invite",paired,"hp-dua",{"outletIds":["out-A"]})[0],403)
        c=self.change("products","p1","out-A",nama="Kopi",hargaJual=10000)
        self.assertEqual(self.push([c],paired,"hp-dua")[1]["accepted"],["p1"])
        p=self.req("GET","/v1/sync/pull?outletId=out-A&limit=1",self.a,self.dev)[1]
        self.assertTrue(p["hasMore"])
        p2=self.req("GET","/v1/sync/pull?outletId=out-A&cursor="+p["nextCursor"],self.a,self.dev)[1]
        self.assertEqual([x["entityId"] for x in p2["changes"]],["p1"])
        self.assertFalse(p2["hasMore"])
    def test_wrong_outlet_does_not_consume(self):
        self.seed(); i=self.invite()
        self.assertEqual(self.redeem(i,outlets=["wrong"])[0],409)
        self.assertEqual(self.redeem(i)[0],200)
    def test_rate_limit_committed(self):
        invalid={"code":"AAAAAAAAAA"}
        for _ in range(12): self.assertEqual(self.redeem(invalid)[0],404)
        self.assertEqual(self.redeem(invalid)[0],429)
    def test_invalidates_old_invite_and_expiry(self):
        self.seed(); prev=self.invite(); current=self.invite()
        self.assertEqual(self.redeem(prev)[0],404)
        with self.service.connect() as db: db.execute("UPDATE invites SET until_ms=0 WHERE code_hash=?",(digest(current["code"]),))
        self.assertEqual(self.redeem(current)[0],404)
    def test_no_pairing_before_seed(self):
        self.assertEqual(self.req("POST","/v1/pairing/invite",self.a,self.dev,{"outletIds":["out-A"]})[0],409)
    def test_tenant_auth_and_revocation(self):
        self.seed(); i=self.invite(); _,paired=self.redeem(i)
        pull=self.req("GET","/v1/sync/pull?outletId=out-A",self.b,"hp-b")[1]
        self.assertEqual(pull["changes"],[])
        self.assertEqual(self.req("GET","/v1/health",self.a,"other")[0],403)
        self.assertEqual(self.req("GET","/v1/health")[0],401)
        self.service.revoke(self.a["storeId"],paired["deviceCode"])
        self.assertEqual(self.req("GET","/v1/health",paired,"hp-dua")[0],401)
    def test_idempotence_and_conflicts(self):
        self.seed(); c=self.change("products","p","out-A",nama="Kopi")
        self.assertEqual(self.push([c,c])[1]["accepted"],["p","p"])
        p=self.req("GET","/v1/sync/pull?outletId=out-A",self.a,self.dev)[1]
        self.assertEqual(len(p["changes"]),2)
        c2={**c,"payload":{"id":"p","nama":"Teh"}}
        self.assertEqual(self.push([c2])[1]["rejected"][0]["entityId"],"p")
        c3={**c,"updatedAt":c["updatedAt"]-1}
        self.assertEqual(self.push([c3])[1]["accepted"],["p"])
        self.assertEqual(self.push([{**c,"outletId":"out-B","updatedAt":c["updatedAt"]+1}])[1]["rejected"][0]["entityId"],"p")
    def test_no_credentials_open_orders_or_delete_final(self):
        secret=self.change("users","u","",nama="Name",hashPin="never")
        order=self.change("orders","o","out-A",status="OPEN")
        pay=self.change("payments","pay","out-A",status="PAID"); pay["operasi"]="DELETE"
        result=self.push([secret,order,pay])[1]
        self.assertEqual(len(result["rejected"]),3)
        self.assertNotIn("never",json.dumps(result))
    def test_pairing_atomic_race(self):
        self.seed(); i=self.invite()
        with ThreadPoolExecutor(max_workers=2) as pool:
            results=list(pool.map(lambda n:self.redeem(i,"hp-"+str(n),peer=f"127.0.0.{n}")[0],[2,3]))
        self.assertEqual(sorted(results),[200,404])
    def test_open_shift_stays_local_until_closed(self):
        self.seed()
        c=self.change("shifts","shift1","out-A",mulai=1,selesai=None)
        self.assertEqual(self.push([c])[1]["accepted"],["shift1"])
        p=self.req("GET","/v1/sync/pull?outletId=out-A",self.a,self.dev)[1]
        self.assertNotIn("shift1",[x["entityId"] for x in p["changes"]])
        c["payload"]["selesai"]=2; c["updatedAt"]+=1
        self.assertEqual(self.push([c])[1]["accepted"],["shift1"])
        p=self.req("GET","/v1/sync/pull?outletId=out-A",self.a,self.dev)[1]
        self.assertIn("shift1",[x["entityId"] for x in p["changes"]])
    def test_repair_rotates_token_retains_device_code(self):
        self.seed(); _,first=self.redeem(self.invite())
        status,second=self.redeem(self.invite())
        self.assertEqual(status,200)
        self.assertEqual(first["deviceCode"],second["deviceCode"])
        self.assertNotEqual(first["token"],second["token"])
        self.assertEqual(self.req("GET","/v1/health",first,"hp-dua")[0],401)
        self.assertEqual(self.req("GET","/v1/health",second,"hp-dua")[0],200)
        self.assertEqual(self.redeem(self.invite(),self.dev)[0],409)
    def test_no_plain_tokens_or_pairing_codes_in_database(self):
        self.seed(); i=self.invite()
        with self.service.connect() as db:
            raw=" ".join(str(tuple(r)) for table in ["devices","invites"] for r in db.execute("SELECT * FROM "+table))
        self.assertNotIn(self.a["token"],raw)
        self.assertNotIn(i["code"],raw)

    def test_primary_only_revoke_and_cancel_invites(self):
        self.seed()
        _,paired=self.redeem(self.invite())
        another=self.invite()
        def revoke(owner,device,code):
            return self.req("POST","/v1/pairing/revoke",owner,device,{"deviceCode":code})[0]
        short=paired["deviceCode"]
        self.assertEqual(revoke(paired,"hp-dua",short),403)
        self.assertEqual(revoke(self.b,"hp-b",short),404)
        self.assertEqual(revoke(self.a,self.dev,self.a["deviceCode"]),404)
        self.assertEqual(revoke(self.a,self.dev,short),200)
        self.assertEqual(self.req("GET","/v1/health",paired,"hp-dua")[0],401)
        self.assertEqual(self.redeem(another,"hp-lain")[0],404)

    def test_secondary_cannot_create_outlets_or_change_users(self):
        self.seed()
        _,paired=self.redeem(self.invite())
        items=[self.change("outlets","B","B"),self.change("users","u",""),self.change("products","p","B")]
        self.assertEqual(len(self.push(items,paired,"hp-dua")[1]["rejected"]),3)

    def test_divergent_older_change_not_acknowledged(self):
        self.seed()
        c=self.change("products","p","out-A",nama="A")
        self.push([c])
        c["updatedAt"]-=1
        c["payload"]["nama"]="B"
        self.assertEqual(self.push([c])[1]["accepted"],[])

if __name__=="__main__": unittest.main()
