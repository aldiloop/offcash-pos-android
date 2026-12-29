import { PGlite } from '@electric-sql/pglite';
import { pgcrypto } from '@electric-sql/pglite/contrib/pgcrypto';
import fs from 'node:fs/promises';
import assert from 'node:assert/strict';
const db=new PGlite({extensions:{pgcrypto}});
await db.exec(`create role anon; create role authenticated; create role service_role bypassrls;
create schema auth; create table auth.users(id uuid primary key,email_confirmed_at timestamptz);
create schema extensions; create extension pgcrypto with schema extensions;
grant usage on schema extensions to service_role;
-- Existing portal tables seeded, in disposable PostgreSQL only.
create table public.devices(device_id text primary key, label text);
insert into public.devices values ('existing','do not touch');
create table public.renewals(id int primary key, status text);
insert into public.renewals values(1,'pending');
insert into auth.users values ('00000000-0000-4000-8000-000000000001',now()),('00000000-0000-4000-8000-000000000002',now());`);
await db.exec(await fs.readFile('schema.sql','utf8'));
const A='00000000-0000-4000-8000-000000000001', B='00000000-0000-4000-8000-000000000002';
const validate=async()=>{const r=await db.query(`select
 has_function_privilege('anon','public.offcash_sync_v1(text,text,text,uuid,text,integer,jsonb)','execute') as anon,
 has_function_privilege('authenticated','public.offcash_sync_v1(text,text,text,uuid,text,integer,jsonb)','execute') as auth,
 has_function_privilege('service_role','public.offcash_sync_v1(text,text,text,uuid,text,integer,jsonb)','execute') as svc,
 has_table_privilege('anon','offcash_sync.devices','select') as raw,
 (select count(*) from pg_class where relnamespace='offcash_sync'::regnamespace and relkind='r' and relrowsecurity) as rls,
 (select label from public.devices where device_id='existing') as old,
 (select status from public.renewals where id=1) as renewal`);assert.deepEqual(r.rows[0],{anon:false,auth:false,svc:true,raw:false,rls:6,old:'do not touch',renewal:'pending'});};
await validate();
await db.exec('SET ROLE service_role');
let n=0;
async function req(op,device,{token=null,actor=null,license=null,valid_until=null,body={}}={},expect=200){
  const r=await db.query('select public.offcash_sync_v1($1,$2,$3,$4,$5,$6,$7::jsonb) as result',[op,device,token,actor,license,valid_until,JSON.stringify(body)]);
  const v=r.rows[0].result;
  assert.equal(v.status,expect,op+' expected '+expect+' got '+JSON.stringify(v));
  n++;return v.body;
}
const p1=await req('provision','HP1',{actor:A,license:'license_primary_1'});
assert.equal(p1.deviceCode,'A1');assert.match(p1.token,/^[a-f0-9]{64}$/);
const p2=await req('provision','HP2',{actor:B,license:'license_primary_2'});
assert.notEqual(p1.storeId,p2.storeId);
await req('provision','evil',{actor:B,license:'license_primary_1'},409);
await req('provision','evil',{license:'license_third'},401);
await req('health','HP1',{token:p1.token}); await req('health','HP2',{token:p1.token},401);
const now=Date.now(), o='outlet1';
const ch=(type,id,payload,updatedAt=now,outletId=o,operasi='UPSERT')=>({entityType:type,entityId:id,outletId,updatedAt,operasi,payload});
const push=async(d,k,changes)=>req('push',d,{token:k,body:{deviceId:d,changes}});
let r=await push('HP1',p1.token,[ch('outlets',o,{id:o}),ch('products','p1',{id:'p1',outletId:o,nama:'Test'})]);
assert.deepEqual(r.accepted,[o,'p1']);assert.equal(r.rejected.length,0);
r=await push('HP1',p1.token,[ch('products','p1',{id:'p1',outletId:o,nama:'Test'})]);assert.deepEqual(r.accepted,['p1']);
r=await push('HP1',p1.token,[ch('products','p1',{id:'p1',outletId:o,nama:'Different'})]);assert.equal(r.rejected.length,1);
r=await push('HP1',p1.token,[ch('products','p1',{id:'p1',outletId:o,nama:'Older'},now-1)]);assert.equal(r.rejected.length,1);
r=await push('HP1',p1.token,[ch('products','p2',{id:'p2',nested:{secret:'never'}}),ch('orders','bill',{id:'bill',status:'OPEN'}),ch('orders','paid',{id:'paid',status:'PAID'},now,o,'DELETE')]);assert.equal(r.rejected.length,3);
const pull=async(d,k,outletId=o,cursor='0',limit=500,expect=200)=>req('pull',d,{token:k,body:{outletId,cursor,limit}},expect);
r=await pull('HP1',p1.token,o,'0',1);assert.equal(r.changes.length,1);assert.equal(r.hasMore,true);
const p1Cursor=r.nextCursor;
r=await pull('HP1',p1.token,o,p1Cursor);assert.equal(r.changes.length,1);
assert.equal(r.changes[0].entityId,'p1');
r=await pull('HP2',p2.token);assert.equal(r.changes.length,0); // other tenant
await req('invite','HP1',{token:p1.token,body:{outletIds:['wrong']}},409);
const inv=await req('invite','HP1',{token:p1.token,body:{outletIds:[o]}});
assert.match(inv.code,/^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{10}$/);
await req('redeem','HP3',{license:'license_secondary',body:{code:inv.code,outletIds:['wrong']}},409);
const s1=await req('redeem','HP3',{license:'license_secondary',body:{code:inv.code,outletIds:[o]}});
assert.notEqual(s1.deviceCode,'A1');
await req('redeem','HP4',{license:'license_fourth',body:{code:inv.code,outletIds:[o]}},404);
await req('invite','HP3',{token:s1.token,body:{outletIds:[o]}},403);
await req('pull','HP3',{token:s1.token,body:{outletId:'other'}},400);
r=await push('HP3',s1.token,[ch('users','different-user',{id:'different-user'},now,''),ch('outlets','other',{id:'other'},now,'other'),ch('products','foreign',{id:'foreign'},now,'other')]);assert.equal(r.rejected.length,3);
r=await pull('HP3',s1.token);assert.equal(r.changes.length,2);
await req('revoke','HP1',{token:p1.token,body:{deviceCode:s1.deviceCode}});
await req('health','HP3',{token:s1.token},401);
const inv2=await req('invite','HP1',{token:p1.token,body:{outletIds:[o]}});
const s2=await req('redeem','HP3',{license:'license_secondary',body:{code:inv2.code,outletIds:[o]}});
assert.equal(s2.deviceCode,s1.deviceCode);assert.notEqual(s2.token,s1.token);
await req('health','HP3',{token:s1.token},401);await req('health','HP3',{token:s2.token});
const rotate=await req('provision','HP1NEW',{actor:A,license:'license_primary_1'});
assert.equal(rotate.storeId,p1.storeId);await req('health','HP1',{token:p1.token},401);await req('health','HP1NEW',{token:rotate.token});
await req('provision','expired',{actor:A,license:'license_expired',valid_until:1},403);
await db.exec('RESET ROLE');
await validate();
// Confirm token hashes stored, not raw secret. Deleting owner invalidates access without deleting records.
const raw=await db.query("select token_hash from offcash_sync.devices");
assert.ok(raw.rows.every(x=>![p1.token,p2.token,s1.token,s2.token,rotate.token].includes(x.token_hash)));
await db.exec("delete from auth.users where id='00000000-0000-4000-8000-000000000001'; SET ROLE service_role;");
await req('health','HP1NEW',{token:rotate.token},401);
await db.exec('RESET ROLE');
assert.equal((await db.query("select count(*)::int as n from offcash_sync.records")).rows[0].n,2);
console.log('PASS: '+n+' RPC requests; seeded legacy portal records intact, all six tables RLS enabled, service role only, no raw tokens, owner deletion revokes access without deleting history.');
await db.close();
