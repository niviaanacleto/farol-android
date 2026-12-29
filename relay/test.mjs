import actual from './worker.mjs';
export async function run(){
const boxA='A'.repeat(43), boxB='B'.repeat(43), cipher1='Y'.repeat(76), cipher2='a'.repeat(120);
const rows=new Map();
let now=0;
let count=0;
function pass(test,label){if(!test)throw Error(label);count++}
const env={DB:{prepare(query){return {bind(...params){this.args=params;return this},async first(){const [key]=this.args;const row=rows.get(key);if(!query.startsWith('DELETE FROM envelopes WHERE box=? RETURNING'))throw Error('unexpected read');rows.delete(key);return row?{payload:row.payload,valid:row.expires>now}:null},async run(){if(query.startsWith("DELETE FROM envelopes WHERE box IN")){for(const [id,r] of rows)if(r.expires<=now)rows.delete(id)}
else if(query.startsWith("INSERT INTO envelopes")){const [key,payload]=this.args;rows.set(key,{payload,expires:now+40})}else throw Error('unexpected statement')}}}}};
async function call(body,opts={}){
const req={url:'https://example.invalid'+(opts.path||'/v1'),method:opts.method||'POST',headers:new Map([['Content-Type','text/plain'],['Content-Length',String(body.length)],['CF-Connecting-IP',opts.ip||'test']]),text:async()=>body};
if(opts.origin)req.headers.set('Origin',opts.origin);
const response=await actual.fetch(req,opts.env||env);
return {body:await response.text(),status:response.status,headers:Object.fromEntries([...response.headers].map(([k,v])=>[k.toLowerCase(),v]))};
}
const send=(key,packet='')=>call(key+'\n'+packet);
pass((await call('',{path:'/',method:'GET'})).status===200,'health');
pass((await call('',{method:'GET'})).status===404,'get disallowed');
pass((await call(boxA+'\n',{path:'/v1?q=1'})).status===404,'query disallowed');
pass((await call(boxA+'\n',{origin:'untrusted'})).status===404,'browser disallowed');
pass((await send(boxA,'?'.repeat(48))).status===400,'invalid characters');
pass((await send(boxA,'C'.repeat(18001))).status===400,'packet size');
pass((await send(boxA,'C'.repeat(20100))).status===413,'body size');
pass((await send('x',cipher2)).status===400,'length');
pass((await send(boxA,cipher1)).body==='ok','delivery');
pass((await send(boxB)).body==='','separate');
pass((await send(boxA)).body===cipher1,'retrieval');
pass((await send(boxA)).body==='','no replay');
await send(boxA,cipher1); await send(boxA,cipher2); pass((await send(boxA)).body===cipher2,'replace');
await send(boxB,cipher1); now+=40;pass((await send(boxB)).body==='','expiry');
await send(boxA,cipher1);now+=42;await actual.scheduled({},env);pass(rows.size===0,'sweep');
pass((await call(boxA+'\n',{env:{}})).status===503,'unavailable');
pass((await send(boxA)).headers['cache-control']==='no-store','no store');
let response;for(let i=0;i<161;i++)response=await call(boxB+'\n',{ip:'rate'});
pass(response.status===429,'throttle');
return count
}
console.log(await run(),'testes do serviço com D1 simulado.');
