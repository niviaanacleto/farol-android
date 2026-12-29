"""Executar somente no emulador descartável do CI, sem contas ou dados reais."""
import os, re, secrets, subprocess, time, xml.etree.ElementTree as XML

def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=75).decode("utf8","replace")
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
shell("am","force-stop",package)
if "Success" not in adb("install","-r",os.environ["APK"]):
    raise RuntimeError("A atualização sobre a alpha.2 falhou")
shell("am","start","-W","-n",package+"/.MainActivity")
time.sleep(4)
locked=screen()
enter=find("Entrar",locked)
field=next((pt for _,pt,secret,_ in locked if secret),None)
if not field:
    label=find("PIN",[(t,p,s,k) for t,p,s,k in locked if t.strip()=="PIN"])
    field=(enter[0],label[1]+70)
def labels(rows):
    known=("Use seis números.","PIN incorreto.","Não foi possível validar o PIN neste aparelho.",
           "Volte ao app e tente novamente.","Aguarde um minuto antes de tentar novamente.",
           "Entrar","Salvar PIN","Fechar painel","Início","Família","Farol SOS","Digite seu PIN")
    print("Controles visíveis",[(k,pt) for t,pt,_,_ in rows for k in known if t==k],flush=True)
labels(locked)
touch(field)
time.sleep(1)
shell("input","text",pin)
time.sleep(1)
typing=screen()
labels(typing)
tree=XML.fromstring(adb("exec-out","cat","/sdcard/farol.xml").strip())
print("Campo com seis caracteres",any(len(x.get("text",""))==6 for x in tree.iter("node") if x.get("class","").endswith("EditText")),flush=True)
shell("input","keyevent","66")
time.sleep(3)
home=screen()
labels(home)
if any(t=="Entrar" for t,_,_,_ in home) and not any(t in ("PIN incorreto.","Use seis números.") for t,_,_,_ in home):
    touch(find("Entrar",home))
    time.sleep(3)
    home=screen()
    labels(home)
family=next((pt for text,pt,_,_ in home if text.strip()=="Família"),None)
if not family:family=find("Família",home)
touch(family)
find("0.4.0-alpha.3")
report("A atualização da alpha.2 para a alpha.3 preservou o PIN. O painel abriu e mostrou a versão instalada.")
for attempt in range(10):
    panel=screen()
    if any("Nenhuma versão mais recente" in text or "Nova versão disponível" in text for text,_,_,_ in panel):break
    if any("Não foi possível verificar" in text for text,_,_,_ in panel):
        if attempt>=5:raise RuntimeError("Não foi possível consultar o GitHub no emulador")
        time.sleep(11)
        touch(find("Verificar agora",panel))
else:raise RuntimeError("A consulta do Farol não terminou no emulador")
find("Verificar agora",panel)
report("A consulta automática ao GitHub terminou no painel Família e a opção de verificação manual apareceu.")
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
shell("am","force-stop",package)

