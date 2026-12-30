"""Executar somente no emulador descartável do CI, sem contas ou dados reais."""
import os, re, secrets, subprocess, time, xml.etree.ElementTree as XML

def adb(*args):
    try:
        return subprocess.check_output(["adb", *map(str, args)], timeout=75).decode("utf8","replace")
    except subprocess.SubprocessError:
        if args[:3]==("shell","input","text"):
            raise RuntimeError("Falha ao digitar o PIN de teste") from None
        raise
def shell(*args):
    return adb("shell",*args)
if shell("getprop","ro.kernel.qemu").strip() != "1":
    raise RuntimeError("O teste requer um emulador descartável")
def report(text):
    print(text, flush=True)
    with open(os.environ["GITHUB_STEP_SUMMARY"],"a",encoding="utf8") as f:
        f.write("- "+text+"\n")
def screen():
    for attempt in range(4):
        time.sleep(1)
        try:
            shell("uiautomator","dump","/sdcard/farol.xml")
            tree=XML.fromstring(adb("exec-out","cat","/sdcard/farol.xml").strip())
        except (XML.ParseError,subprocess.SubprocessError):
            continue
        nodes=[]
        for item in tree.iter("node"):
            a=item.attrib
            if a.get("package")!=package:continue
            secret=a.get("password")=="true" or a["class"].endswith("EditText")
            text="" if secret else (a.get("text","")+" "+a.get("content-desc","")).strip()
            x1,y1,x2,y2=map(int,re.findall(r"\d+",a["bounds"]))
            if x2>x1 and y2>y1:
                nodes.append((text,((x1+x2)//2,(y1+y2)//2),secret,a["class"].split(".")[-1]))
        if nodes:return nodes
    raise RuntimeError("Interface do Farol ausente")
def find(label, nodes=None):
    for attempt in range(4):
        if attempt or not nodes:nodes=screen()
        for text,point,secret,typ in nodes:
            if label in text:return point
    print("Geometria dos controles",[(typ,pt) for _,pt,_,typ in nodes])
    raise RuntimeError("Controle não encontrado: "+label)
def action_button(label):
    # O tutorial usa o nome dos botões. Um toque no texto não aciona o botão.
    for attempt in range(4):
        matches=[pt for t,pt,_,typ in screen() if typ=="Button" and t.strip()==label]
        if len(matches)==1:return matches[0]
        if len(matches)>1:raise RuntimeError("Ação ambígua: "+label)
        shell("input","swipe",540,2350,540,1150,520)
    raise RuntimeError("Botão não encontrado: "+label)
def touch(point):
    shell("input","tap",*point)
    time.sleep(0.6)
package="br.familia.farol"
shell("wm","size","1080x3400")
shell("wm","density","240")
shell("settings","put","secure","show_ime_with_hard_keyboard","0")
for perm in ("ACCESS_COARSE_LOCATION","ACCESS_FINE_LOCATION"):
    shell("pm","grant",package,"android.permission."+perm)
shell("am","start","-W","-n",package+"/.MainActivity")
time.sleep(4)
first=screen()
save=find("Salvar PIN",first)
first=screen()
report("Android 11 abriu a tela de criação do PIN.")
print("Geometria inicial",[(typ,pt) for _,pt,_,typ in first])
fields=sorted(set(pt for _,pt,secret,_ in first if secret),key=lambda p:p[1])
if len(fields)!=2:
    labels=[pt[1] for text,pt,_,_ in first if text.strip() in ("PIN","Repita o PIN")]
    if len(labels)!=2:raise RuntimeError("Dois campos de PIN esperados")
    fields=[(save[0],y+70) for y in sorted(labels)]
pin=str(secrets.randbelow(900000)+100000)
for point in fields:
    touch(point)
    shell("input","text",pin)
touch(save)
time.sleep(2)
find("Farol SOS")
# O responsável configura o perfil supervisionado na versão anterior.
# Testar sem ligar a acessibilidade confirma que o app não promete proteção indevida.
touch(action_button("Gerar convite"))
touch(action_button("Li e autorizo o uso descrito"))
find("Suspender regras")
report("O responsável configurou a supervisão na versão anterior com dados fictícios.")

def child_home():
    for __ in range(7):
        nodes=screen()
        if any("Área do responsável" in t and typ=="Button" for t,_,_,typ in nodes):break
    else:raise RuntimeError("O aparelho supervisionado não abriu a tela infantil")
    find("Meu Farol",nodes)
    find("Proteção desligada",nodes)
    if any(typ=="EditText" or any(x in t for x in ("Gerar convite","Fechar painel","Privacidade e segurança","Verificar agora","Abrir acessibilidade","Trocar o PIN","Salvar PIN","Digite seu PIN")) for t,_,_,typ in nodes):
        raise RuntimeError("A tela sem PIN mostrou controles do responsável")
    return nodes

def open_parent():
    touch(find("Área do responsável",child_home()))
    find("Digite seu PIN")

def enter_code(value):
    fields=[pt for _,pt,secret,k in screen() if k=="EditText" and secret]
    if len(fields)!=1:raise RuntimeError("Esperado um único campo protegido")
    touch(fields[0])
    shell("input","text",value)
    touch(action_button("Entrar"))


shell("am","force-stop",package)
if "Success" not in adb("install","-r",os.environ["APK"]):
    raise RuntimeError("A atualização sobre a 0.5.0-alpha.2 falhou")
shell("am","start","-W","-n",package+"/.MainActivity")
time.sleep(4)
child_home()
report("Meu Farol abriu sem senha após a atualização. A tela avisou que os filtros estavam desligados e ocultou o painel.")
open_parent()
enter_code(str(int(pin)%900000+100000))
find("PIN incorreto")
touch(find("Voltar ao Meu Farol"))
open_parent()
report("PIN incorreto rejeitado. A opção de voltar à tela infantil funcionou.")
# O botão e o campo precisam estar na mesma captura, depois da carga da WebView.
for attempt in range(10):
    locked=screen()
    enter=next((pt for t,pt,_,k in locked if "Entrar" in t and k=="Button"),None)
    fields=[pt for _,pt,secret,k in locked if k=="EditText" and secret]
    if enter and len(fields)==1:break
else:
    raise RuntimeError("Tela de desbloqueio incompleta após a atualização")
touch(fields[0])
time.sleep(1)
shell("input","text",pin)
time.sleep(1)
touch(find("Entrar"))
time.sleep(3)
home=screen()
family=next((pt for text,pt,_,_ in home if text.strip()=="Família"),None)
if not family:family=find("Família",home)
touch(family)
find("0.5.0-alpha.3")
report("A atualização da 0.5.0-alpha.2 para a 0.5.0-alpha.3 preservou o PIN. O painel abriu e mostrou a versão instalada.")
find("Gerar convite")
touch(find("Privacidade e segurança"))
find("Dados protegidos neste celular")
find("Nenhum responsável vinculado")
touch(find("Voltar à família"))
report("A central de privacidade abriu após a migração e não mostrou nenhum vínculo ativo.")

# Mesmo que a consulta externa esteja indisponível, executar as verificações do SOS.
# A execução continua exigindo uma resposta bem-sucedida antes de ser aprovada.
def updates():
    # A nova seção Família é maior. O Android só expõe controles na área visível.
    try:
        return check_updates()
    finally:
        shell("input","swipe",540,700,540,3050,320)
        time.sleep(1)
def check_updates():
    scrolled=False
    for attempt in range(10):
        panel=screen()
        if not scrolled and not any("Verificar agora" in t or "Consultando o GitHub" in t for t,_,_,_ in panel):
            shell("input","swipe",540,2610,540,1270,530)
            scrolled=True
            continue
        if any("Nenhuma versão mais recente" in text or "Nova versão disponível" in text for text,_,_,_ in panel):
            find("Verificar agora",panel)
            report("O Farol consultou o GitHub no painel Família e exibiu a opção de verificação manual.")
            return True
        if any("Não foi possível verificar" in text or "Verificação pendente" in text for text,_,_,_ in panel):
            if attempt>=2:return False
            time.sleep(11)
            touch(action_button("Verificar agora"))
    return False
updated=updates()
if not updated:report("Consulta externa ainda sem resposta. Nova tentativa após os testes de SOS.")
# Vínculo de ponta a ponta em HTTPS. O par sintético usa os mesmos métodos do Farol.
# Códigos efêmeros passam por pipe e nunca são exibidos no resumo ou no log.
touch(find("Ler QR ou digitar código"))
find("Ler QR Code")
find("Solicitar acesso")
jar=os.path.join(os.environ["ANDROID_HOME"],"platforms","android-35","android.jar")
peer=subprocess.Popen(["java","-cp","classes:"+jar,"br.familia.farol.PairPeer","--pipe"],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
try:
    secret=peer.stdout.readline().strip()
    if not re.fullmatch("[a-zA-Z0-9_-]{22}",secret):raise RuntimeError("Sem convite de teste")
    fields=sorted((pt for _,pt,_,typ in screen() if typ=="EditText"),key=lambda pt:pt[1])
    if len(fields)<2:raise RuntimeError("Campos do convite ausentes")
    touch(fields[0])
    # Prefixo alfanumérico para evitar que um hífen inicial se torne uma opção do shell.
    shell("input","text","F4R:"+secret)
    touch(action_button("Solicitar acesso"))
    proof=None
    for i in range(16):
        nodes=screen()
        proof=next((t.strip() for t,_,_,_ in nodes if re.fullmatch("[1-9][0-9]{5}",t.strip())),None)
        if proof:break
        for msg in ("Convite inválido","O pedido não recebeu","Não conseguimos acessar","Não foi possível validar","Muitos pedidos","Sem resposta no Wi-Fi"):
            if any(msg in t for t,_,_,_ in nodes):raise RuntimeError(msg+" no teste de solicitação")
    if not proof:raise RuntimeError("A solicitação não gerou os seis números.")
    peer.stdin.write(proof+"\n");peer.stdin.flush()
    if peer.stdout.readline().strip()!="approved":raise RuntimeError("A aprovação não foi confirmada")
    print("O convite gerou os seis números e o outro aparelho aprovou o pedido.",flush=True)
    touch(action_button("Concluir vínculo"))
    for i in range(16):
        nodes=screen()
        if any("Celular vinculado" in t for t,_,_,_ in nodes):break
        for msg in ("O celular da criança ainda não confirmou","O pedido não recebeu","Não conseguimos acessar","Não foi possível validar","Muitos pedidos","Sem resposta no Wi-Fi"):
            if any(msg in t for t,_,_,_ in nodes):raise RuntimeError(msg+" no teste de confirmação")
    else:raise RuntimeError("Vínculo não confirmado pelo emulador")
    find("apenas consultar",nodes)
    if peer.wait(timeout=20)!=0:raise RuntimeError("Falha nas verificações da autorização")
    report("Vínculo pela internet confirmado no emulador com par simulado. Convite digitado, seis números, aprovação, consulta, recusa de escrita e revogação passaram.")
    touch(find("Voltar ao meu aparelho"))
finally:
    if peer.poll() is None:peer.kill()
    peer.wait()
touch(find("Farol SOS"))
nodes=screen()
check=next((pt for _,pt,_,typ in nodes if typ=="CheckBox"),None)
if not check:check=find("Concordo em compartilhar",nodes)
touch(check)
share=find("Iniciar compartilhamento")
report("O PIN de teste abriu o painel e o módulo Farol SOS.")
touch(share)
time.sleep(4)
services=shell("dumpsys","activity","services",package)
if "SafetyService" not in services or "isForeground=true" not in services:
    raise RuntimeError("O serviço do SOS não ficou ativo em primeiro plano")
if not shell("pidof",package).strip():raise RuntimeError("Processo encerrado")
report("Sessão iniciada em primeiro plano com permissão de localização no emulador.")
# Somente emulador de CI descartável. O código nunca é gravado no log.
tested_wire=False
for attempt in range(5):
    rows=screen()
    if not tested_wire:
        code=next((m.group() for text,_,_,_ in rows if (m:=re.search(r"(?<![A-Za-z0-9_-])[A-Za-z0-9_-]{22}(?![A-Za-z0-9_-])",text))),None)
        if code:
            tested_wire=True
            jar=os.path.join(os.environ["ANDROID_HOME"],"platforms","android-35","android.jar")
            probe=subprocess.run(["java","-cp","classes:"+jar,"br.familia.farol.RelayTest","--test-emulator"],input=(code+"\n").encode("ascii"),timeout=100)
            if probe.returncode!=0:raise RuntimeError("Sem retorno do canal SOS no emulador")
            report("O emulador respondeu por HTTPS ao responsável simulado sem Tailscale.")
            rows=screen()
    stop=next((pt for text,pt,_,_ in rows if "Encerrar neste celular" in text),None)
    if stop:
        touch(stop)
        break
    shell("input","swipe",540,2850,540,600,550)
else:
    raise RuntimeError("Controle de encerramento não encontrado")
if not tested_wire: report("O código de teste não foi exposto à automação. Teste de rede do emulador pendente.")
time.sleep(2)
if "isForeground=true" in shell("dumpsys","activity","services",package):
    raise RuntimeError("Falha ao encerrar")
report("Sessão encerrada no aparelho. O serviço parou.")
if not tested_wire:raise RuntimeError("O teste do canal SOS não foi executado")
if not updated:
    family=next((pt for text,pt,_,_ in screen() if text.strip()=="Família"),None)
    touch(family or find("Família"))
    if not updates():raise RuntimeError("Não foi possível consultar o GitHub no emulador")
touch(find("Fechar painel"))
child_home()
open_parent()
enter_code(pin)
find("Fechar painel")
shell("input","keyevent","KEYCODE_HOME")
time.sleep(2)
shell("am","start","-W","-n",package+"/.MainActivity")
time.sleep(3)
child_home()
report("Fechar o painel e sair do aplicativo restauraram a tela infantil. O PIN continua necessário para editar.")
shell("am","force-stop",package)

