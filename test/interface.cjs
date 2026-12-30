const fs=require('fs'),vm=require('vm'),assert=require('assert');
const els={},el=id=>els[id]||(els[id]={classList:{add(){},remove(){}},style:{},innerHTML:'',hidden:false,value:''});
const fake={window:{scrollTo:()=>{},scrollY:0},document:{getElementById:id=>['quickSOS','session','sessionMsg'].includes(id)&&!el('main').innerHTML.includes('id="'+id+'"')?null:el(id)},setInterval:()=>0,clearInterval:()=>{},setTimeout:()=>{},clearTimeout:()=>{}}
vm.createContext(fake);
const evaluate=str=>vm.runInContext(str,fake);evaluate(fs.readFileSync('app/src/main/assets/index.html','utf8').split('<script>')[1].split('</script>')[0]);
for(let i=0;i<11;i++){evaluate('show('+i+')');assert(el('main').innerHTML.length>100)}
for (const choice of ['child','parent']){
 evaluate("viewChoice='"+choice+"';show(9);beginSOS()");
 for(const ev of ['fall','out','gps','net','sos','']){
  evaluate("demoEvent('"+ev+"')");
  assert(el('session').innerHTML.includes('Durante a sessão'));
  assert(!el('session').innerHTML.includes('undefined'));
  if(ev==='net')assert(el('session').innerHTML.includes('Sem conexão'));
  if(ev==='fall'&&choice==='child'){assert(el('session').innerHTML.includes('Cancelar aviso'));evaluate("doSOS('ok')");assert(!el('session').innerHTML.includes('Cancelar aviso'))}
 }
 evaluate("doSOS('end')");
}
console.log('11 screens, 2 roles, 12 simulated cases, cancel and stop: PASS')


function testQR(generate,read){
let tested=0;
for(const type of ['R','S']){
for(const secret of ['abcdefghijklmnopqrstuv','0000000000000000000000','AAABBBccc000___---1234']){
 const matrix=generate(secret,type);
 const payload='F4'+type+':'+secret;
 const masks=(x,y)=> x===6||y===6|| (x<9&&y<9) || (x>=17&&y<9) || (x<9&&y>=17) || (x>=16&&x<=20&&y>=16&&y<=20);
 const bits=[];
 for(const [i,x] of [24,22,20,18,16,14,12,10,8,5,3,1].entries()){
  for(let r=0;r<25;r++){
   let y=i%2?r:24-r;
   for(const col of [x,x-1]) if(!masks(col,y))bits.push(matrix[y][col]^Number((col+y)%2===0))
  }
 }
 let get=(n)=>parseInt(bits.splice(0,n).join(''),2);
 if(bits.length!==359)throw Error('size');
 let data=bits.slice(0,352).join('').match(/.{8}/g).map(q=>parseInt(q,2));
 if(get(4)!==4||get(8)!==payload.length)throw Error('header');
 for(const c of payload) if(get(8)!==c.charCodeAt(0)) throw Error('data');
 let logs=[1],idx={1:0};
 for(let i=1;i<255;i++){let k=logs.at(-1)*2; if(k>=256)k^=285; logs.push(k);idx[k]=i}
 for(let j=0;j<10;j++){
  let t=0;
  for(const v of data)t=(t?logs[(idx[t]+j)%255]:0)^v;
  if(t!==0)throw Error('ecc')
 }
 if(read(payload,type)!==secret||read(payload,type==='R'?'S':'R')!=='')throw Error('scope');
 tested++;
}}
return tested;
}
function testTimes(){
const date=new Date(2026,11,28,14,30,10);
const cases=[['0','',0],['60','',60],['240','',240],['480','',480],['720','',720],['1440','',1440],['end','17:00',149],['end','14:00',-1],['end','24:00',-1],['-1','',-1]];
for(const [choice,at,n] of cases) if(farolDuration(choice,at,date)!==n)throw Error('duration');
let calls=[];
const fake={duration:n=>n===60,act:(...args)=>{calls.push(args)}};
farolStart(fake,'internet','60','',300,false);
if(calls.length)throw Error('consent');
farolStart(fake,'internet','60','',300,true);
if(calls.length!==1||calls[0][0]!=='child'||!calls[0][4])throw Error('start');
if(farolLength(2147483647)!=='Até encerrar') throw Error('manual');
return cases.length+3
}

evaluate("("+testQR.toString()+")(farolQR,readFarol)");
evaluate("("+testTimes.toString()+")()");
console.log("QR, duração e consentimento verificados.");

// Painel com a ponte nativa simulada, sem abrir navegador nem usar a rede.
const queries=[];
let status=['0.5.0-alpha.3','new','0.5.0-alpha.10','1730000000000','true'];
const local={...fake,window:{...fake.window,FarolSafety:{view:()=>'idle'},FarolAndroid:{
  available:()=>true,childStatus:()=>"",hasScan:()=>false,consent:()=>true,receiveFailed:()=>false,canUnlock:()=>false,created:()=>true,
  privacy:()=>['1','true','false','false','101'].join('\n'),
  pairing:()=>['internet','','','','internet','','','0','','view','abcdefghijklmn|Celular 2|view','',''].join('\n'),read:()=>evaluate('mock'),connected:()=>false,
  checkUpdates:manual=>{queries.push(manual);return true},
  automaticUpdates:enabled=>{status[4]=String(enabled)},
  updateStatus:()=>status.join('\n')
}}};
vm.createContext(local);
const run=js=>vm.runInContext(js,local);
run(fs.readFileSync('app/src/main/assets/index.html','utf8').split('<script>')[1].split('</script>')[0]);
run('checkFarol(true)');
assert.deepStrictEqual(queries,[]);
run('start(0)');
assert.deepStrictEqual(queries,[false]);
assert(el('newVersion').innerHTML.includes('0.5.0-alpha.10'));
run('show(4)');
const has=txt=>el('updates').innerHTML.includes(txt);
assert(has('Versão instalada · 0.5.0-alpha.3')&&has('Nova versão disponível')&&has('B.showRelease()')&&has('Última consulta'));
run('toggleUpdates()');
assert(has('aria-checked="false"'));
status[1]='busy';
run('checkFarol(true)');
assert.deepStrictEqual(queries,[false,true]);
assert(has('disabled')&&!has('B.showRelease()'));
status[1]='error';
run('refreshUpdates()');
assert(has('Não foi possível verificar')&&!has('B.showRelease()'));
status[1]='ok';
run('show(0)');
assert.strictEqual(el('newVersion').innerHTML,'');
run('show(4)');
assert(has('Nenhuma versão mais recente')&&!has('B.showRelease()'));
run('remote=true;checkFarol(true);toggleUpdates()');
assert.deepStrictEqual(queries,[false,true]);
assert.strictEqual(status[4],'false');
console.log('Atualizações no painel, aviso, PIN, modo remoto e falha de rede passaram.');

run('start(4)')
const shows=s=>el('main').innerHTML.includes(s)
assert(shows('Dados locais migrados')&&shows('Privacidade e segurança'))
assert(shows('Gerar convite')&&shows('Ler QR ou digitar código')&&shows('Como conectar os dois celulares'))
run('show(8)')
assert(shows('Ative a proteção')||shows('ative a proteção'))
run('B.connected=()=>true;show(8)')
assert(shows('onclick="invite()"')&&shows('Somente consultar')&&shows('editar regras'))
run('show(7)')
assert(shows('Ler QR Code')&&shows('Solicitar acesso'))
run("B.hasScan=()=>true;B.takeScan=()=>'internet\\nABCDEFGHIJKLMNOPQRSTUA';scanReady()")
assert(shows('QR lido')&&shows('ABCDEFGHIJKLMNOPQRSTUA'))
run("B.takeScan=()=>'invalid';scanReady()")
assert(shows('não é um convite')&&!shows('ABCDEFGHIJKLMNOPQRSTUA'))
el('alias').value='Responsavel 1';el('secret').value='erro';run("B.hasScan=()=>false;B.request=()=>false;joinDevice()")
assert(el('joinProblem').textContent.includes('Convite inválido'))
assert(run("reason('!timeout','join')").includes('outro')||run("reason('!timeout','join')").includes('modo'))
assert(run("reason('!network','join')").includes('internet'))
assert(run("reason('!response','join')").includes('hora'))
assert(run("reason('!timeout','confirm')").includes('Aprovar aparelho'))
assert(run("receiver(['internet','ABCDEFGHIJKLMNOPQRSTUA','','','internet','','','110','','view'],true)").includes('qrR'))
console.log('Guia por aparelho, leitor de convites, validações e mensagens passaram.')
run('show(10)')
assert(shows('Revogar acesso')&&shows('Celular 2')&&shows('Somente leitura')&&shows('Apagar lugares salvos'))
assert(!shows('Ativar biometria'))
run('show(7)')
assert(shows('Solicitar acesso'))
assert(run("receiver(['internet','','','','internet','','','90','Celular 1','edit'],true)").includes('Aprovar aparelho'))
// Simula somente a ponte WebView. A prova de rede fica no teste do emulador.
let timer,requestLog=[],answer='waiting'
local.setInterval=(fn,delay)=>{if(delay===160)timer=fn;return 1234}
local.window.FarolAndroid.request=(host,token,cmd)=>{requestLog.push([host,token,cmd]);return true}
local.window.FarolAndroid.answer=()=>answer
el('alias').value='Responsável 1'
el('secret').value='F4R:ABCDEFGHIJKLMNOPQRSTUA'
run('joinDevice()')
assert.deepStrictEqual(requestLog[0],['internet','ABCDEFGHIJKLMNOPQRSTUA','join\nResponsavel 1'])
timer()
assert(!el('sending').hidden)
answer='!timeout'
timer()
assert(el('sending').hidden&&el('joinProblem').textContent.includes('mesmo modo'))
run('joinDevice()')
answer='code\n384621\nview'
timer()
assert(shows('384621')&&shows('Concluir vínculo')&&shows('Somente leitura'))
run('pair(false)')
assert.deepStrictEqual(requestLog.at(-1),['internet','','confirm'])
answer='!timeout';timer()
assert(shows('Concluir vínculo')&&el('joinProblem').textContent.includes('Aprovar aparelho'))
run('pair(false)')
answer='view\ninitial\n'+evaluate('mock')
timer()
assert(shows('Celular vinculado')&&shows('apenas consultar')&&!shows('384621'))
run("start(4);show(7);B.hasScan=()=>true;B.takeScan=()=>'wifi\\nABCDEFGHIJKLMNOPQRSTUA';scanReady()")
assert(shows('Endereço mostrado no outro celular')&&shows('QR lido'))
run("B.hasScan=()=>false;start(4);show(7)")
assert(!shows('ABCDEFGHIJKLMNOPQRSTUA'))
console.log('Solicitação, espera, nova tentativa, confirmação e limpeza do convite passaram.')
run('remote=true;viewer=true;persist(serial())')
assert.strictEqual(el('toast').textContent,'Somente leitura.')
run('B.available=()=>false;gate()')
assert(shows('Dados protegidos indisponíveis')&&!shows('Salvar PIN'))
console.log('Privacidade, migração, consulta, convite, revogação e falha do armazenamento passaram.')

// A visão pública usa somente o resumo nativo. Nenhuma regra bruta no modo infantil.
const bridge=local.window.FarolAndroid
const safety=local.window.FarolSafety
let summary='on|12|21:15-06:30|3|7',pinWanted=false,accepted=false
let privateCalls=0,blockedCalls=0
const secretMethods=['read','pairing','privacy','save','request','settings','updateStatus','checkUpdates','scanInvite','enable','invite','decide','revoke','unlink','clearPlaces']
const savedBridge={...bridge}
for(const id of secretMethods)bridge[id]=(...args)=>{
 if(!accepted){blockedCalls++;throw Error('Acesso antes do PIN: '+id)}
 privateCalls++;return savedBridge[id]?.(...args)
}
bridge.available=()=>true
bridge.created=()=>true
bridge.lock=()=>{accepted=false}
bridge.childStatus=()=>accepted?'':summary
bridge.hasScan=()=>false
bridge.enter=(pin,change)=>{pinWanted=true;accepted=!change&&pin==='123456';return accepted?'':'PIN incorreto.'}
let session='idle'
safety.view=()=>session
run('resetPanel()')
assert(shows('Meu Farol')&&shows('Área do responsável')&&shows('21:15')&&shows('12 anos'))
assert(shows('3 apps de conversa')&&!shows('id="pin"')&&!shows('Verificar agora')&&!shows('Gerar convite'))
assert(el('nav').hidden&&el('nav').innerHTML===''&&!pinWanted&&!accepted)
const lockedHtml=el('main').innerHTML
run('show(4);checkFarol(true);show(9);toggleUpdates()')
assert.strictEqual(el('main').innerHTML,lockedHtml)
assert.strictEqual(privateCalls,0)
assert.strictEqual(blockedCalls,0)
summary='pause|16|21:15-06:30|0|8';run('updateChild()')
assert(el('childInfo').innerHTML.includes('Hora de descansar')&&el('childInfo').innerHTML.includes('06:30')&&el('childInfo').innerHTML.includes('16 anos'))
summary='on|0|-|2|0';run('updateChild()')
assert(!el('childInfo').innerHTML.includes('Vídeos e jogos')&&el('childInfo').innerHTML.includes('Conversas'))
for(const [value,phrase] of [['none','Sem limites ativos'],['off','Proteção desligada'],['review','Vamos conferir'],['on|18|<img>|0|9','Vamos conferir']]){
 summary=value;run('updateChild()')
 assert(el('childInfo').innerHTML.includes(phrase)&&!el('childInfo').innerHTML.includes('<img>'))
}
summary='off';session=['child','3600000','on',0,0,0,0,''].join('\n')
run('renderSOS()')
for(const x of ['Pedir ajuda','Estou bem','Encerrar compartilhamento'])assert(el('quickSOS').innerHTML.includes(x))
assert(el('quietHelp').hidden&&!el('quickSOS').innerHTML.includes('qrS'))
session='idle';run('renderSOS()')
assert(!el('quietHelp').hidden&&el('quickSOS').innerHTML==='')
run('gate(false,true)');assert(shows('id="pin"')&&el('lock').innerHTML.includes('Voltar ao Meu Farol'))
el('pin').value='654321';el('enter').onclick()
assert(el('err').textContent==='PIN incorreto.'&&!accepted&&el('nav').hidden&&privateCalls===0)
run('gate()');assert(!shows('id="pin"')&&!accepted)
run('gate(false,true)');el('pin').value='123456';el('enter').onclick()
assert(accepted&&privateCalls>0&&!el('nav').hidden)
run('resetPanel()');assert(!accepted&&el('nav').hidden&&shows('Proteção desligada')&&!shows('id="pin"'))
summary='';run('refreshPanel()');assert(shows('Digite seu PIN')&&!shows('Área do responsável'))
bridge.created=()=>false;run('gate()');assert(shows('Crie o PIN de responsável')&&!shows('Nossos combinados'))
assert.strictEqual(blockedCalls,0)
console.log('Meu Farol: primeiro acesso, status e pausa, SOS, PIN incorreto, desbloqueio, bloqueio e privacidade passaram.')
