"""Executar somente no emulador descartável do CI, sem contas ou dados reais."""
import os, re, secrets, subprocess, time, xml.etree.ElementTree as XML

def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=24).decode("utf8","replace")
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
touch(find("Encerrar neste celular"))
time.sleep(2)
if "isForeground=true" in shell("dumpsys","activity","services",package):
    raise RuntimeError("Falha ao encerrar")
report("Sessão encerrada no aparelho. O serviço parou.")
shell("am","force-stop",package)

