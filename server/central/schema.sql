-- Additive migration. Isolated from existing portal tables. Mobile callers never access DB directly.
create schema if not exists offcash_sync;
revoke all on schema offcash_sync from public, anon, authenticated;
grant usage on schema offcash_sync to service_role;

create table if not exists offcash_sync.stores (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid references auth.users(id) on delete set null,
  primary_license text not null unique,
  created_at timestamptz not null default now()
);
create table if not exists offcash_sync.devices (
  id uuid primary key default gen_random_uuid(),
  store_id uuid not null references offcash_sync.stores(id) on delete cascade,
  license_id text not null unique,
  device_id text not null,
  token_hash text not null unique,
  device_code text not null check(device_code ~ '^[A-Z0-9]{2}$'),
  can_invite boolean not null,
  valid_until_day integer,
  revoked boolean not null default false,
  unique(store_id,device_id), unique(store_id,device_code)
);
create unique index if not exists offcash_sync_primary_per_store on offcash_sync.devices(store_id) where can_invite;
create table if not exists offcash_sync.invites (
  code_hash text primary key,
  store_id uuid not null references offcash_sync.stores(id) on delete cascade,
  issuer_id uuid not null references offcash_sync.devices(id) on delete cascade,
  outlet_ids text[] not null,
  expires_ms bigint not null,
  used boolean not null default false
);
create index if not exists offcash_sync_invites_store on offcash_sync.invites(store_id,expires_ms);
create table if not exists offcash_sync.records (
  store_id uuid not null references offcash_sync.stores(id) on delete cascade,
  type text not null, id text not null, outlet text not null,
  updated_ms bigint not null, operation text not null, payload jsonb not null,
  primary key(store_id,type,id)
);
create table if not exists offcash_sync.events (
  seq bigint generated always as identity primary key,
  store_id uuid not null references offcash_sync.stores(id) on delete cascade,
  type text not null, id text not null, outlet text not null,
  updated_ms bigint not null, operation text not null, payload jsonb not null
);
create index if not exists offcash_sync_events_scope on offcash_sync.events(store_id,outlet,seq);
create table if not exists offcash_sync.rate (
  bucket text primary key, window_min bigint not null, count integer not null
);
alter table offcash_sync.stores enable row level security;
alter table offcash_sync.devices enable row level security;
alter table offcash_sync.invites enable row level security;
alter table offcash_sync.records enable row level security;
alter table offcash_sync.events enable row level security;
alter table offcash_sync.rate enable row level security;
revoke all on all tables in schema offcash_sync from public,anon,authenticated;
revoke all on all sequences in schema offcash_sync from public,anon,authenticated;
grant select,insert,update,delete on all tables in schema offcash_sync to service_role;
grant usage,select on all sequences in schema offcash_sync to service_role;

create or replace function offcash_sync.hash(v text) returns text language sql immutable strict
set search_path = ''
as $$ select encode(extensions.digest(convert_to(v,'UTF8'),'sha256'),'hex') $$;

create or replace function offcash_sync.millis() returns bigint language sql volatile
set search_path = ''
as $$ select floor(extract(epoch from clock_timestamp()) * 1000)::bigint $$;

create or replace function offcash_sync.is_id(v text) returns boolean language sql immutable
set search_path = ''
as $$ select coalesce(v ~ '^[A-Za-z0-9_-]{1,128}$',false) $$;

create or replace function offcash_sync.outlets(s uuid) returns text[] language sql stable
set search_path = ''
as $$ select coalesce(array_agg(id order by id),'{}'::text[]) from offcash_sync.records
where store_id=s and type='outlets' and operation='UPSERT' and payload->>'deletedAt' is null $$;

create or replace function offcash_sync.outlet_list(o jsonb) returns text[] language plpgsql immutable
set search_path = ''
as $$
declare a text[];
begin
 if jsonb_typeof(o) is distinct from 'array' then return null; end if;
 if jsonb_array_length(o) not between 1 and 100 then return null; end if;
 if exists(select 1 from jsonb_array_elements(o) x where jsonb_typeof(x) <> 'string' or not offcash_sync.is_id(x #>> '{}')) then return null; end if;
 select array_agg(x order by x) into a from jsonb_array_elements_text(o) x;
 if cardinality(a) <> (select count(distinct v) from unnest(a) v) then return null; end if;
 return a;
end $$;

create or replace function offcash_sync.safe_payload(v jsonb, depth integer default 0) returns boolean language plpgsql immutable
set search_path = ''
as $$
declare e record;
begin
 if depth>32 then return false; end if;
 case jsonb_typeof(v)
 when 'object' then
   for e in select key,value from jsonb_each(v) loop
     if regexp_replace(lower(e.key),'[^a-z0-9]','','g') = any(array[
       'pin','pinhash','hashpin','password','secret','token','apikey','privatekey','kuncidatabase','kodepemulihan','recoverycode','recoveryhash'])
       or not offcash_sync.safe_payload(e.value,depth+1) then return false; end if;
   end loop;
 when 'array' then
   if jsonb_array_length(v)>500 then return false; end if;
   for e in select value from jsonb_array_elements(v) loop
     if not offcash_sync.safe_payload(e.value,depth+1) then return false; end if;
   end loop;
 when 'string' then if length(v#>>'{}')>100000 then return false; end if;
 else null;
 end case;
 return true;
end $$;

create or replace function offcash_sync.rate_ok(k text, lim integer) returns boolean language plpgsql
set search_path = ''
as $$
declare w bigint := offcash_sync.millis()/60000; n integer;
begin
 insert into offcash_sync.rate(bucket,window_min,count) values(k,w,1)
 on conflict(bucket) do update set count=case when offcash_sync.rate.window_min=w
 then offcash_sync.rate.count+1 else 1 end,window_min=w
 returning count into n;
 return n<=lim;
end $$;

create or replace function offcash_sync.reply(s int, b jsonb) returns jsonb language sql immutable
set search_path = ''
as $$ select jsonb_build_object('status',s,'body',b) $$;
create or replace function offcash_sync.fail(s int, m text) returns jsonb language sql immutable
set search_path = ''
as $$ select offcash_sync.reply(s,jsonb_build_object('error',m)) $$;

-- p_actor and license fields are provided ONLY by the authenticated Edge Function after
-- validating the owner session and/or the device-bound ECDSA license; never trust body fields.
-- Device tokens are hashed; raw secrets are returned once only.
create or replace function public.offcash_sync_v1(
  p_operation text, p_device text default null, p_token text default null,
  p_actor uuid default null, p_license text default null, p_valid_until integer default null,
  p_body jsonb default '{}'::jsonb
) returns jsonb language plpgsql volatile security invoker
set search_path = ''
as $$
#variable_conflict use_variable
declare
 t bigint := offcash_sync.millis();
 store offcash_sync.stores%rowtype;
 dev offcash_sync.devices%rowtype;
 invite offcash_sync.invites%rowtype;
 previous offcash_sync.records%rowtype;
 payload jsonb; c jsonb; eid text; typ text; outlet text; op text; upd bigint;
 accepted jsonb := '[]'::jsonb; rejected jsonb := '[]'::jsonb; msg text;
 requested text[]; code text; token text; short_code text; i int;
 cursor bigint; lim int; output jsonb := '[]'::jsonb; last bigint; bytes bigint := 0;
 event record; more boolean := false; obj jsonb;
 alphabet text := '23456789ABCDEFGHJKLMNPQRSTUVWXYZ';
 slots text := '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ';
 allowed text[] := string_to_array('orders order_items payments stock_movements cash_movements audit_logs products categories dining_tables outlets customers point_ledger users suppliers purchase_orders purchase_order_items shifts expenses promos vouchers',' ');
 no_delete text[] := string_to_array('orders order_items payments stock_movements point_ledger audit_logs cash_movements',' ');
begin
 -- Only the service role may call this RPC (grants below). No session-based row bypass.
 if jsonb_typeof(p_body) is distinct from 'object' or octet_length(p_body::text)>2097152 then
   return offcash_sync.fail(400,'Permintaan tidak valid');
 end if;
 if not offcash_sync.is_id(p_device) then return offcash_sync.fail(400,'Perangkat tidak valid'); end if;
 if p_operation in ('provision','redeem') then
   if not offcash_sync.is_id(p_license) or (p_valid_until is not null and p_valid_until < floor(extract(epoch from clock_timestamp())/86400)::integer) then
     return offcash_sync.fail(403,'Lisensi tidak valid');
   end if;
 end if;

 if p_operation='provision' then
   if p_actor is null then
     return offcash_sync.fail(401,'Masuk ke akun pemilik dahulu');
   end if;
   if not offcash_sync.rate_ok('provision:'||p_actor::text,5) then return offcash_sync.fail(429,'Terlalu banyak percobaan'); end if;
   -- Serializes first claim, including two accounts racing for the same license.
   perform pg_advisory_xact_lock(hashtextextended('offcash:license:'||p_license,0));
   select * into store from offcash_sync.stores where primary_license=p_license for update;
   if found and store.owner_id is distinct from p_actor then return offcash_sync.fail(409,'Perangkat sudah terhubung ke akun lain'); end if;
   select * into dev from offcash_sync.devices where license_id=p_license;
   if found and (not dev.can_invite or store.id is null or dev.store_id<>store.id) then return offcash_sync.fail(409,'Lisensi sudah dipakai sebagai perangkat lain'); end if;
   if store.id is null then
     insert into offcash_sync.stores(owner_id,primary_license) values(p_actor,p_license) returning * into store;
   end if;
   token:=encode(extensions.gen_random_bytes(32),'hex');
   if dev.id is null then
     insert into offcash_sync.devices(store_id,license_id,device_id,token_hash,device_code,can_invite,valid_until_day)
       values(store.id,p_license,p_device,offcash_sync.hash(token),'A1',true,p_valid_until);
   else
     -- Reissue only for same verified account and signed license. Never create another store.
     update offcash_sync.devices set token_hash=offcash_sync.hash(token), device_id=p_device,
       revoked=false,valid_until_day=p_valid_until where id=dev.id;
     update offcash_sync.invites set used=true where store_id=store.id;
   end if;
   return offcash_sync.reply(200,jsonb_build_object('token',token,'deviceCode','A1','storeId',store.id));

 elsif p_operation='redeem' then
   -- Per-license and global limits independent of caller-supplied IP. Rate is committed even on bad codes.
   if not offcash_sync.rate_ok('redeem:'||p_license,12) or not offcash_sync.rate_ok('redeem:global',120) then
     return offcash_sync.fail(429,'Terlalu banyak percobaan');
   end if;
   code:=upper(regexp_replace(coalesce(p_body->>'code',''),'[ -]','','g'));
   requested:=offcash_sync.outlet_list(p_body->'outletIds');
   if code !~ '^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{10}$' or requested is null then return offcash_sync.fail(400,'Kode atau outlet tidak valid'); end if;
   perform pg_advisory_xact_lock(hashtextextended('offcash:license:'||p_license,0));
   select * into invite from offcash_sync.invites where code_hash=offcash_sync.hash(code) and not used and expires_ms>t;
   if not found then return offcash_sync.fail(404,'Kode salah, kedaluwarsa, atau sudah digunakan'); end if;
   select * into store from offcash_sync.stores where id=invite.store_id for update;
   -- Re-read under store lock; atomic single spend, including concurrent requests.
   select * into invite from offcash_sync.invites where code_hash=offcash_sync.hash(code)
     and not used and expires_ms>offcash_sync.millis()
     and exists(select 1 from offcash_sync.devices d where d.id=issuer_id and d.can_invite and not d.revoked
       and (d.valid_until_day is null or d.valid_until_day>=floor(extract(epoch from clock_timestamp())/86400)::integer));
   if not found or store.owner_id is null then return offcash_sync.fail(404,'Undangan tidak berlaku'); end if;
   if requested<>invite.outlet_ids or requested<>offcash_sync.outlets(store.id) then return offcash_sync.fail(409,'Outlet berbeda. Pulihkan backup HP utama dahulu.'); end if;
   select * into dev from offcash_sync.devices where license_id=p_license;
   if found and (dev.can_invite or dev.store_id<>store.id) then return offcash_sync.fail(409,'Lisensi sudah terhubung ke toko lain'); end if;
   if exists(select 1 from offcash_sync.devices d where d.store_id=store.id and d.device_id=p_device and (dev.id is null or d.id<>dev.id)) then
     return offcash_sync.fail(409,'Perangkat sudah terdaftar');
   end if;
   token:=encode(extensions.gen_random_bytes(32),'hex');
   if dev.id is not null then
     short_code:=dev.device_code;
     update offcash_sync.devices set token_hash=offcash_sync.hash(token),device_id=p_device,revoked=false,
       valid_until_day=p_valid_until where id=dev.id;
   else
     -- Keep device codes reserved permanently to prevent receipt number reuse.
     select substr(slots,n/36+1,1)||substr(slots,n%36+1,1) into short_code
     from generate_series(0,1295) n
     where not exists(select 1 from offcash_sync.devices d where d.store_id=store.id and
       d.device_code=substr(slots,n/36+1,1)||substr(slots,n%36+1,1)) order by n limit 1;
     if short_code is null then return offcash_sync.fail(409,'Batas perangkat tercapai'); end if;
     insert into offcash_sync.devices(store_id,license_id,device_id,token_hash,device_code,can_invite,valid_until_day)
       values(store.id,p_license,p_device,offcash_sync.hash(token),short_code,false,p_valid_until);
   end if;
   update offcash_sync.invites set used=true where code_hash=invite.code_hash;
   return offcash_sync.reply(200,jsonb_build_object('token',token,'deviceCode',short_code,'outletIds',requested));
 end if;

 -- All remaining routes authenticate device token + ID, derive tenant only from token.
 if p_token is null or p_token !~ '^[a-f0-9]{64}$' then return offcash_sync.fail(401,'Kredensial tidak valid'); end if;
 select * into dev from offcash_sync.devices where token_hash=offcash_sync.hash(p_token)
   and device_id=p_device and not revoked;
 if not found then return offcash_sync.fail(401,'Kredensial tidak valid'); end if;
 select * into store from offcash_sync.stores where id=dev.store_id for update;
 -- Re-read after locking; revoked and rotated tokens may not race through.
 select * into dev from offcash_sync.devices where token_hash=offcash_sync.hash(p_token)
   and device_id=p_device and not revoked and store_id=store.id;
 if not found or store.owner_id is null then return offcash_sync.fail(401,'Kredensial tidak valid'); end if;
 -- Primary expiration also gates secondary store access. Renew using fresh signed license.
 if (dev.valid_until_day is not null and dev.valid_until_day<floor(extract(epoch from clock_timestamp())/86400)::integer)
   or not exists(select 1 from offcash_sync.devices d where d.store_id=store.id and d.can_invite and not d.revoked
     and (d.valid_until_day is null or d.valid_until_day>=floor(extract(epoch from clock_timestamp())/86400)::integer)) then
   return offcash_sync.fail(403,'Lisensi sinkronisasi berakhir');
 end if;
 if not offcash_sync.rate_ok('device:'||dev.id::text,120) then return offcash_sync.fail(429,'Terlalu banyak permintaan'); end if;

 if p_operation='health' then
   return offcash_sync.reply(200,jsonb_build_object('ok',true,'serverTime',t,'deviceCode',dev.device_code,'pairing',true));
 elsif p_operation='invite' then
   if not dev.can_invite then return offcash_sync.fail(403,'Hanya HP utama'); end if;
   requested:=offcash_sync.outlet_list(p_body->'outletIds');
   if requested is null or requested<>offcash_sync.outlets(store.id) then return offcash_sync.fail(409,'Sinkronkan outlet dahulu'); end if;
   if not offcash_sync.rate_ok('invite:'||dev.id::text,5) then return offcash_sync.fail(429,'Terlalu banyak permintaan'); end if;
   delete from offcash_sync.invites where store_id=store.id and (used or expires_ms<t);
   update offcash_sync.invites set used=true where store_id=store.id;
   for i in 1..10 loop
     -- Unbiased 5-bit values drawn from cryptographic randomness (32-character alphabet).
     select string_agg(substr(alphabet,(get_byte(r,n)&31)+1,1),'' order by n) into code
     from (select extensions.gen_random_bytes(10) r) b cross join generate_series(0,9) n;
     insert into offcash_sync.invites(code_hash,store_id,issuer_id,outlet_ids,expires_ms)
       values(offcash_sync.hash(code),store.id,dev.id,requested,t+300000) on conflict do nothing;
     if found then return offcash_sync.reply(200,jsonb_build_object('code',code,'expiresAt',t+300000,'outletIds',requested)); end if;
   end loop;
   return offcash_sync.fail(503,'Tidak bisa membuat kode');
 elsif p_operation='revoke' then
   if not dev.can_invite then return offcash_sync.fail(403,'Hanya HP utama'); end if;
   code:=p_body->>'deviceCode';
   if code is null or code !~ '^[A-Z0-9]{2}$' then return offcash_sync.fail(400,'Kode perangkat tidak valid'); end if;
   update offcash_sync.devices set revoked=true where store_id=store.id and device_code=code and not can_invite;
   if not found then return offcash_sync.fail(404,'Perangkat tambahan tidak ditemukan'); end if;
   update offcash_sync.invites set used=true where store_id=store.id;
   return offcash_sync.reply(200,jsonb_build_object('revoked',true,'deviceCode',code));
 elsif p_operation='push' then
   -- Leave headroom on the free plan; do NOT delete event history silently. Android retains the queue on 503.
   if pg_total_relation_size('offcash_sync.records'::regclass)+pg_total_relation_size('offcash_sync.events'::regclass)>268435456 then
     return offcash_sync.fail(503,'Kapasitas penyimpanan perlu ditinjau');
   end if;
   if p_body->>'deviceId' is distinct from p_device then return offcash_sync.fail(403,'Perangkat berbeda'); end if;
   if jsonb_typeof(p_body->'changes') is distinct from 'array' then return offcash_sync.fail(400,'Perubahan salah'); end if;
   if jsonb_array_length(p_body->'changes')>200 then return offcash_sync.fail(400,'Batas 200 perubahan'); end if;
   if exists(select 1 from jsonb_array_elements(p_body->'changes') v where not offcash_sync.is_id(v->>'entityId')) then return offcash_sync.fail(400,'ID perubahan tidak valid'); end if;
   for c in select value from jsonb_array_elements(p_body->'changes') loop
     eid:=c->>'entityId'; typ:=c->>'entityType'; outlet:=c->>'outletId'; op:=coalesce(c->>'operasi','UPSERT'); payload:=c->'payload'; msg:=null; upd:=null;
     if jsonb_typeof(c->'updatedAt')='number' and (c->>'updatedAt') ~ '^[0-9]{1,16}$' then upd:=(c->>'updatedAt')::bigint; end if;
     if typ is null or not(typ=any(allowed)) or not(offcash_sync.is_id(outlet) or coalesce(outlet='',false) and typ in ('users','audit_logs')) then msg:='Tipe, ID, atau outlet tidak valid';
     elsif typ='outlets' and outlet<>eid then msg:='ID outlet tidak cocok';
     elsif upd is null or upd>t+300000 then msg:='Waktu perubahan tidak valid';
     elsif op not in ('UPSERT','DELETE') or (op='DELETE' and typ=any(no_delete)) then msg:='Operasi tidak diizinkan';
     elsif jsonb_typeof(payload) is distinct from 'object' or octet_length(payload::text)>131072 or not offcash_sync.safe_payload(payload) then msg:='Payload tidak aman';
     elsif (payload->>'id' is not null and payload->>'id'<>eid) or (payload ? 'outletId' and coalesce(payload->>'outletId','')<>outlet) then msg:='Identitas payload tidak cocok';
     elsif typ='orders' and coalesce(payload->>'status','') not in ('PAID','VOID','MERGED') then msg:='Hanya transaksi final';
     elsif not dev.can_invite and (typ='outlets' or (outlet<>'' and not outlet=any(offcash_sync.outlets(store.id)))) then msg:='Outlet bukan milik perangkat';
     elsif not dev.can_invite and typ='users' then msg:='Pengguna dikelola perangkat utama';
     elsif typ='shifts' and op='UPSERT' and payload->>'selesai' is null then accepted:=accepted||jsonb_build_array(eid); continue;
     end if;
     if msg is null then
       select * into previous from offcash_sync.records where store_id=store.id and type=typ and id=eid;
       if found then
         if previous.outlet<>outlet then msg:='Record tidak boleh berganti outlet';
         elsif previous.updated_ms=upd and (previous.operation<>op or previous.payload<>payload) then msg:='Konflik versi sama; tinjau data';
         elsif previous.updated_ms>upd and (previous.operation<>op or previous.payload<>payload) then msg:='Versi server lebih baru';
         elsif previous.updated_ms>=upd then accepted:=accepted||jsonb_build_array(eid); continue;
         end if;
       end if;
     end if;
     if msg is not null then rejected:=rejected||jsonb_build_array(jsonb_build_object('entityId',eid,'alasan',msg)); continue; end if;
     insert into offcash_sync.records(store_id,type,id,outlet,updated_ms,operation,payload)
       values(store.id,typ,eid,outlet,upd,op,payload)
       on conflict(store_id,type,id) do update set updated_ms=excluded.updated_ms,operation=excluded.operation,payload=excluded.payload;
     insert into offcash_sync.events(store_id,type,id,outlet,updated_ms,operation,payload) values(store.id,typ,eid,outlet,upd,op,payload);
     accepted:=accepted||jsonb_build_array(eid);
   end loop;
   return offcash_sync.reply(200,jsonb_build_object('accepted',accepted,'rejected',rejected,'serverTime',t));
 elsif p_operation='pull' then
   outlet:=p_body->>'outletId';
   if not offcash_sync.is_id(outlet) or (not dev.can_invite and not outlet=any(offcash_sync.outlets(store.id))) then return offcash_sync.fail(400,'Outlet tidak valid'); end if;
   if coalesce(p_body->>'cursor','0') !~ '^[0-9]{1,18}$' or coalesce(p_body->>'limit','500') !~ '^[0-9]{1,3}$' then return offcash_sync.fail(400,'Cursor atau limit tidak valid'); end if;
   cursor:=coalesce(p_body->>'cursor','0')::bigint; lim:=coalesce(p_body->>'limit','500')::integer;
   if lim not between 1 and 500 then return offcash_sync.fail(400,'Limit tidak valid'); end if;
   last:=cursor;
   for event in select * from offcash_sync.events e where e.store_id=store.id and (e.outlet=outlet or e.outlet='') and e.seq>cursor order by seq limit lim+1 loop
     if jsonb_array_length(output)>=lim then more:=true; exit; end if;
     obj:=jsonb_build_object('entityType',event.type,'entityId',event.id,'outletId',event.outlet,'updatedAt',event.updated_ms,'operasi',event.operation,'payload',event.payload);
     bytes:=bytes+octet_length(obj::text)+1;
     if bytes>6291456 then more:=true; exit; end if;
     output:=output||jsonb_build_array(obj); last:=event.seq;
   end loop;
   return offcash_sync.reply(200,jsonb_build_object('changes',output,'nextCursor',last::text,'hasMore',more,'serverTime',t));
 else return offcash_sync.fail(404,'Endpoint tidak tersedia'); end if;
exception when unique_violation then return offcash_sync.fail(409,'Perangkat atau toko sudah terdaftar');
end $$;

-- PostgreSQL grants EXECUTE to PUBLIC by default; remove it on each function in new isolated schema.
revoke all on all functions in schema offcash_sync from public,anon,authenticated;
grant execute on all functions in schema offcash_sync to service_role;
revoke all on function public.offcash_sync_v1(text,text,text,uuid,text,integer,jsonb) from public,anon,authenticated;
grant execute on function public.offcash_sync_v1(text,text,text,uuid,text,integer,jsonb) to service_role;
