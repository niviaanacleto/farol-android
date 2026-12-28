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
def find(label, index=0):
    for attempt in range(5):
        time.sleep(1)
        try:
            shell("uiautomator","dump","/sdcard/farol.xml")
            tree=XML.fromstring(adb("exec-out","cat","/sdcard/farol.xml").strip())
        except (XML.ParseError,subprocess.SubprocessError):
            continue
        found=[]
        for item in tree.iter("node"):
            a=item.attrib
            if label=="input":
                if not a.get("class","").endswith("EditText"): continue
            elif label not in (a.get("text","")+" "+a.get("content-desc","")): continue
            x1,y1,x2,y2=map(int,re.findall(r"\d+",a["bounds"]))
            if x2>x1 and y2>y1: found.append(((x1+x2)//2,(y1+y2)//2))
        if len(found)>index:return found[index]
    raise RuntimeError("Controle não encontrado: "+label)
def click(label,index=0):
    shell("input","tap",*find(label,index))
package="br.familia.farol"
shell("wm","size","1080x2560")
shell("wm","density","240")
shell("settings","put","secure","show_ime_with_hard_keyboard","0")
for perm in ("ACCESS_COARSE_LOCATION","ACCESS_FINE_LOCATION"):
    shell("pm","grant",package,"android.permission."+perm)
shell("am","start","-W","-n",package+"/.MainActivity")
find("PIN")
report("Android 11 abriu a tela de criação do PIN.")
pin=str(secrets.randbelow(900000)+100000)
for idx in (0,1):
    click("input",idx)
    shell("input","text",pin)
    if "mInputShown=true" in shell("dumpsys","input_method"):shell("input","keyevent","4")
click("Salvar PIN")
click("Farol SOS")
find("Compartilhar por 1 hora")
report("O PIN de teste abriu o painel e o módulo Farol SOS.")
click("Compartilhar por 1 hora")
time.sleep(4)
services=shell("dumpsys","activity","services",package)
if "SafetyService" not in services or "isForeground=true" not in services:
    raise RuntimeError("O serviço do SOS não ficou ativo em primeiro plano")
if not shell("pidof",package).strip():raise RuntimeError("Processo encerrado")
report("Sessão iniciada em primeiro plano com permissão de localização no emulador.")
shell("am","force-stop",package)

