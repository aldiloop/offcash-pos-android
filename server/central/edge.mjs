// OffCash central sync endpoint. No provider credentials in source. Verified license and user auth
// are checked here; all database mutations are atomic and service-role RPC only.
const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const MAX_BODY = 2 * 1024 * 1024;
const UTF8 = new TextEncoder();
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const ID = /^[A-Za-z0-9_-]{1,128}$/;
const ROUTES = new Map([
  ['POST /v1/provision', 'provision'], ['POST /v1/pairing/redeem', 'redeem'],
  ['GET /v1/health','health'], ['POST /v1/pairing/invite','invite'],
  ['POST /v1/pairing/revoke','revoke'], ['POST /v1/sync/push','push'], ['GET /v1/sync/pull','pull'],
]);

export function decode32(s) {
  if (s.length!==109) return null;
  let bits=0, accum=0; const out=[];
  for(const ch of s){
    const i=ALPHABET.indexOf(ch); if(i<0)return null;
    accum=(accum<<5)|i; bits+=5;
    if(bits>=8){bits-=8;out.push((accum>>>bits)&255);accum&=(1<<bits)-1}
  }
  return out.length===68 && accum===0 ? new Uint8Array(out) : null;
}
const b64bytes = v => Uint8Array.from(atob(v),c=>c.charCodeAt(0));
const hex = b => Array.from(new Uint8Array(b), x=>x.toString(16).padStart(2,'0')).join('');
export async function verifyLicense(device, code, pemBase64, now = Date.now()) {
  if (typeof device!=='string'||!ID.test(device)||typeof code!=='string'||code.length>256) return null;
  const normalized=code.toUpperCase().replace(/[\s-]/gu,'');
  const v3=normalized.startsWith('V3P') && normalized.length===112;
  if(!v3 && normalized.length!==109)return null;
  const data=decode32(v3?normalized.slice(3):normalized);
  if(!data)return null;
  const issue=(data[0]<<8)|data[1], expiry=(data[2]<<8)|data[3], today=Math.floor(now/86400000);
  if(issue>today+1||(expiry!==0&&(expiry<issue||expiry<today)))return null;
  const message=v3?`offcash-aktivasi-v3:PREMIUM:${device}:${issue}:${expiry}`:`pospintar-aktivasi-v2:${device}:${issue}:${expiry}`;
  try{
    const key=await crypto.subtle.importKey('spki',b64bytes(pemBase64),{name:'ECDSA',namedCurve:'P-256'},false,['verify']);
    if(!await crypto.subtle.verify({name:'ECDSA',hash:'SHA-256'},key,data.slice(4),UTF8.encode(message)))return null;
    return {id:hex(await crypto.subtle.digest('SHA-256',UTF8.encode('offcash-license:'+device))),until:expiry||null};
  }catch{return null}
}
async function readJson(req) {
  const len=req.headers.get('content-length'); if(len&&(!/^\d+$/.test(len)||Number(len)>MAX_BODY)) throw new Error('size');
  const reader=req.body?.getReader(); if(!reader)throw new Error('body');
  let count=0;const parts=[];
  try{
    while(true){const {done,value}=await reader.read();if(done)break;count+=value.byteLength;if(count>MAX_BODY){await reader.cancel();throw new Error('size')}parts.push(value)}
  }finally{reader.releaseLock()}
  if(!count)throw new Error('body');
  const bytes=new Uint8Array(count); let offset=0; for(const part of parts){bytes.set(part,offset);offset+=part.length}
  const v=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes));
  if(!v||typeof v!=='object'||Array.isArray(v))throw new Error('body');return v;
}
function response(status,body){return new Response(JSON.stringify(body),{status,headers:{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}})}
const fail=(status,msg)=>response(status,{error:msg});
export function createHandler({url,serviceKey,publicLicenseKey,fetcher=fetch}) {
  if(!url?.startsWith('https://')||!serviceKey||!publicLicenseKey)throw new Error('Missing backend configuration');
  const root=url.replace(/\/$/,'');
  const adminHeaders={'apikey':serviceKey,'Authorization':'Bearer '+serviceKey,'Content-Type':'application/json'};
  async function user(jwt){
    // Validate the token with the authoritative GoTrue server. Do not trust JWT payload or client metadata.
    if(!jwt||jwt.length>4096||jwt.split('.').length!==3)return null;
    const r=await fetcher(root+'/auth/v1/user',{headers:{apikey:serviceKey,Authorization:'Bearer '+jwt},redirect:'error'});
    if(!r.ok)return null;
    const u=await r.json();return UUID.test(u.id||'') && !!u.email_confirmed_at ? u.id : null;
  }
  return async req=>{
    try {
      const parsed=new URL(req.url);
      const path=parsed.pathname.replace(/^\/(?:functions\/v1\/)?offcash-sync(?=\/v1\/)/,'');
      const operation=ROUTES.get(req.method+' '+path);
      if(!operation)return fail(404,'Endpoint tidak tersedia');
      let body={};
      if(req.method==='POST'){
        try{body=await readJson(req)}catch(e){return fail(e.message==='size'?413:400,'Permintaan tidak valid')}
      }else if(operation==='pull'){
        for(const [k,v] of parsed.searchParams){if(!['outletId','cursor','limit'].includes(k)||k in body)return fail(400,'Parameter tidak valid');body[k]=v}
      }
      const authorization=req.headers.get('authorization')||'';
      const bearer=authorization.startsWith('Bearer ')?authorization.slice(7):null;
      const provision=operation==='provision', redeem=operation==='redeem';
      const device=provision||redeem?body.deviceId:req.headers.get('x-device-id');
      if(typeof device!=='string'||!ID.test(device))return fail(400,'Perangkat tidak valid');
      let actor=null,license=null,token=null;
      if(provision||redeem){
        if(provision){actor=await user(bearer);if(!actor)return fail(401,'Masuk ke akun pemilik dahulu')}
        // Never retain the activation code or raw hardware ID; only verified result reaches RPC.
        license=await verifyLicense(body.activationId,body.activationCode,publicLicenseKey);
        if(!license)return fail(403,'Lisensi premium tidak valid atau kedaluwarsa');
        body=redeem?{code:body.code,outletIds:body.outletIds}:{};
      } else {
        token=bearer;
        if(!token||!(/^[a-f0-9]{64}$/.test(token)))return fail(401,'Kredensial tidak valid');
      }
      const r=await fetcher(root+'/rest/v1/rpc/offcash_sync_v1',{
        method:'POST',headers:adminHeaders,redirect:'error',
        body:JSON.stringify({p_operation:operation,p_device:device,p_token:token,p_actor:actor,
          p_license:license?.id??null,p_valid_until:license?.until??null,p_body:body})
      });
      if(!r.ok)return fail(503,'Server tidak dapat memproses permintaan');
      const result=await r.json();
      if(!result||![200,400,401,403,404,409,413,429,503].includes(result.status)||!result.body)return fail(503,'Server tidak dapat memproses permintaan');
      return response(result.status,result.body);
    }catch{return fail(503,'Server tidak dapat memproses permintaan')}
  }
}
