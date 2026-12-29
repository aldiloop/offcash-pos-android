import { PGlite } from '@electric-sql/pglite';
import { pgcrypto } from '@electric-sql/pglite/contrib/pgcrypto';
import fs from 'node:fs/promises';
import assert from 'node:assert/strict';
import {createHandler, verifyLicense} from './edge.mjs';
const db=new PGlite({extensions:{pgcrypto}});
await db.exec(`create role anon; create role authenticated; create role service_role bypassrls;
create schema auth; create table auth.users(id uuid primary key,email_confirmed_at timestamptz);
create schema extensions; create extension pgcrypto with schema extensions;
grant usage on schema extensions to service_role;
insert into auth.users values ('00000000-0000-4000-8000-000000000001',now()),('00000000-0000-4000-8000-000000000002',now());`);
await db.exec(await fs.readFile('schema.sql','utf8'));
await db.exec('SET ROLE service_role');
const kp=await crypto.subtle.generateKey({name:'ECDSA',namedCurve:'P-256'},true,['sign','verify']);
const pub=Buffer.from(await crypto.subtle.exportKey('spki',kp.publicKey)).toString('base64');
const A='00000000-0000-4000-8000-000000000001', B='00000000-0000-4000-8000-000000000002';
const day=Math.floor(Date.now()/86400000);
function encode(buf) {
 const abc='ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; let acc=0,bits=0,s='';
 for(const v of buf){acc=(acc<<8)|v;bits+=8;while(bits>=5){bits-=5;s+=abc[(acc>>>bits)&31];acc&=(1<<bits)-1}}
 if(bits)s+=abc[(acc<<(5-bits))&31];return s;
}
async function sign(id, tier='PREMIUM', issue=day-1, expiry=day+14){
 const p=tier==='WARISAN_V2'?`pospintar-aktivasi-v2:${id}:${issue}:${expiry}`:`offcash-aktivasi-v3:${tier}:${id}:${issue}:${expiry}`;
 const signature=new Uint8Array(await crypto.subtle.sign({name:'ECDSA',hash:'SHA-256'},kp.privateKey,new TextEncoder().encode(p)));
 const bytes=new Uint8Array(68); bytes[0]=issue>>8;bytes[1]=issue&255;bytes[2]=expiry>>8;bytes[3]=expiry&255;bytes.set(signature,4);
 return (tier==='WARISAN_V2'?'':tier==='PREMIUM'?'V3P':'V3S')+encode(bytes);
}
const licA=await sign('hardwareA'),licB=await sign('hardwareB'),licC=await sign('hardwareC','WARISAN_V2');
assert.ok(await verifyLicense('hardwareA',licA,pub));
assert.ok(await verifyLicense('hardwareC',licC,pub));
assert.equal(await verifyLicense('hardwareC',licA,pub),null);
assert.equal(await verifyLicense('hardwareA',await sign('hardwareA','STANDARD'),pub),null);
assert.equal(await verifyLicense('hardwareA',await sign('hardwareA','PREMIUM',day-10,day-1),pub),null);
assert.equal(await verifyLicense('hardwareA','V3P'+licA.slice(3,-2)+'AA',pub),null);
let rpc=0,auth=0;
const handler=createHandler({url:'https://api.example.test',serviceKey:'synthetic-key-for-test-only',publicLicenseKey:pub,fetcher:async (u,o)=>{
  if(u.endsWith('/auth/v1/user')){
    auth++; const t=o.headers.Authorization;
    return t==='Bearer jwt.owner.a' ? Response.json({id:A,email_confirmed_at:'2026-01-01'}) :
      t==='Bearer jwt.owner.b' ? Response.json({id:B,email_confirmed_at:'2026-01-01'}) :
      new Response('{}',{status:401});
  }
  assert.ok(u.endsWith('/rest/v1/rpc/offcash_sync_v1'));
  assert.equal(o.headers.apikey,'synthetic-key-for-test-only');
  const x=JSON.parse(o.body);
  assert.equal('activationCode' in x.p_body,false);
  assert.equal('activationId' in x.p_body,false);
  rpc++;
  const r=await db.query('select public.offcash_sync_v1($1,$2,$3,$4,$5,$6,$7::jsonb) as result',
  [x.p_operation,x.p_device,x.p_token,x.p_actor,x.p_license,x.p_valid_until,JSON.stringify(x.p_body)]);
  return Response.json(r.rows[0].result);
}});
let count=0;
async function req(path,{method='POST',body,token,device,expect=200}={}){
 const headers={};if(token)headers.Authorization='Bearer '+token;if(device)headers['X-Device-Id']=device;
 const r=await handler(new Request('https://edge.example.test/functions/v1/offcash-sync'+path,{method,headers,body:method==='POST'?JSON.stringify(body??{}):undefined}));
 const v=await r.json();assert.equal(r.status,expect,path+' got '+JSON.stringify(v));count++;return v;
}
const pr={deviceId:'HP1',activationId:'hardwareA',activationCode:licA};
await req('/v1/provision',{body:pr,expect:401});
await req('/v1/provision',{body:{...pr,activationId:'hardwareB'},token:'jwt.owner.a',expect:403});
assert.equal(rpc,0);
const p=await req('/v1/provision',{body:pr,token:'jwt.owner.a'});
await req('/v1/provision',{body:pr,token:'jwt.owner.b',expect:409});
await req('/v1/health',{method:'GET',device:'HP1',token:p.token});
const now=Date.now(),outlet='outletA';
await req('/v1/sync/push',{device:'HP1',token:p.token,body:{deviceId:'HP1',changes:[{entityType:'outlets',entityId:outlet,outletId:outlet,updatedAt:now,operasi:'UPSERT',payload:{id:outlet,nama:'Toko uji'}}]}});
const invite=await req('/v1/pairing/invite',{device:'HP1',token:p.token,body:{outletIds:[outlet]}});
const s={deviceId:'HP2',activationId:'hardwareB',activationCode:licB,code:invite.code,outletIds:[outlet]};
await req('/v1/pairing/redeem',{body:{...s,activationCode:licA},expect:403});
const joined=await req('/v1/pairing/redeem',{body:s});
await req('/v1/pairing/redeem',{body:{...s,deviceId:'HP3'},expect:404});
const pulled=await req('/v1/sync/pull?outletId=outletA&limit=500',{method:'GET',device:'HP2',token:joined.token});
assert.equal(pulled.changes[0].entityId,outlet);
await req('/v1/sync/pull?outletId=outletA&outletId=other',{method:'GET',device:'HP2',token:joined.token,expect:400});
await req('/v1/health',{method:'GET',device:'HP1',expect:401});
await req('/v1/missing',{method:'GET',expect:404});
const large=await handler(new Request('https://edge.example.test/offcash-sync/v1/sync/push',{method:'POST',headers:{'content-length':'2097153'},body:'{}'}));assert.equal(large.status,413);
console.log('PASS: '+count+' end-to-end edge HTTP request cases + six license checks + oversized rejection; '+rpc+' authorized database RPC calls; no real customers or credentials used.');
await db.close();
