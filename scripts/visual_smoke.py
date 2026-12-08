"""Capture real UI on a disposable Android emulator. No fixture data injected into app."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.ebarbozadev.retime.dev"
ACTIVITY = PACKAGE + "/com.ebarbozadev.retime.MainActivity"
APK = Path("androidApp/build/outputs/apk/debug/androidApp-debug.apk")
OUT = Path("artifacts/visual")
OUT.mkdir(parents=True, exist_ok=True)

def adb(*args, binary=False, check=True):
    return subprocess.run(["adb", *args], check=check, stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, text=not binary, timeout=50).stdout

def tree():
    adb("shell", "uiautomator", "dump", "/sdcard/retime-ui.xml")
    return ET.fromstring(adb("exec-out", "cat", "/sdcard/retime-ui.xml"))

def center(node):
    x1,y1,x2,y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
    return (x1+x2)//2, (y1+y2)//2

def find(text):
    nodes = [n for n in tree().iter("node") if n.attrib.get("text") == text
             or n.attrib.get("content-desc") == text]
    return nodes

def wait_for(text, attempts=5):
    for _ in range(attempts):
        try:
            nodes = find(text)
            if nodes:
                return max(nodes,key=lambda n: center(n)[1])
        except (ET.ParseError, subprocess.SubprocessError):
            pass
        time.sleep(1)
    raise AssertionError("Not visible: " + text)

def tap(text):
    x,y=center(wait_for(text))
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(.8)

def capture(name, marker):
    wait_for(marker)
    png=adb("exec-out","screencap","-p",binary=True)
    assert png.startswith(b"\x89PNG\r\n\x1a\n"), "Not a PNG"
    (OUT/(name+".png")).write_bytes(png)
    print("CAPTURED",name,flush=True)

def scroll_to(text, attempts=9):
    for _ in range(attempts):
        try:
            if find(text):
                return
        except (ET.ParseError,subprocess.SubprocessError):
            pass
        adb("shell","input","swipe","540","1820","540","580","450")
        time.sleep(.45)
    raise AssertionError("Not visible after scroll: "+text)

def back():
    adb("shell","input","keyevent","4")
    time.sleep(.7)

assert APK.is_file(), "Debug APK missing"
adb("shell","wm","size","1080x2340")
adb("shell","wm","density","420")
adb("shell","settings","put","system","font_scale","1.0")
adb("shell","cmd","uimode","night","no")
adb("shell","input","keyevent","82")
adb("install","-r",str(APK))
# A disposable CI emulator only. Do not copy these test commands to the production app.
adb("shell","appops","set",PACKAGE,"GET_USAGE_STATS","allow")
adb("shell","am","start","-W","-a","android.settings.SETTINGS")
time.sleep(3)
adb("shell","am","start","-W","-n",ACTIVITY)
time.sleep(4)
capture("00-onboarding","Etapa 1 de 9")
tap("Continuar")
wait_for("Etapa 2 de 9")
adb("shell","am","force-stop",PACKAGE)
adb("shell","am","start","-W","-n",ACTIVITY)
wait_for("Etapa 2 de 9")
tap("Pular configuração")
capture("01-hoje","Hoje")
tap("Apps")
capture("02-aplicativos","Aplicativos")
tap("Controle")
capture("03-controle","Seu tempo, suas regras.")
tap("Criar uma regra")
capture("10-regra-assistente","Nova regra · 1/4")
back()
scroll_to("Todos os perfis")
tap("Todos os perfis")
tap("+ Novo perfil")
capture("04-modal-perfil","Perfil de utilização")
back()
tap("Análises")
capture("05-analises","Análises")
tap("Produtividade")
scroll_to("+ Nova meta")
tap("+ Nova meta")
capture("06-modal-meta","Meta pessoal")
back()
tap("Ajustes")
capture("07-ajustes","Ajustes")
scroll_to("Personalizar painel")
tap("Personalizar painel")
capture("08-personalizacao","Gráfico por horário")
tap("‹ Voltar")
scroll_to("Dados e privacidade")
tap("Dados e privacidade")
capture("09-privacidade","Exportar histórico CSV")
tap("‹ Voltar")
scroll_to("Categorias")
tap("Categorias")
capture("11-categorias","Criar categoria personalizada")
print("Visual smoke: onboarding persistence, navigation, rule/profile/meta editors and categories checked.",flush=True)
