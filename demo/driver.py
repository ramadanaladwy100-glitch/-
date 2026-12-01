import subprocess, re, time, sys, xml.etree.ElementTree as ET
def adb(*a): return subprocess.run(['adb']+list(a),capture_output=True,text=True).stdout
def dump():
    adb('shell','uiautomator','dump','/sdcard/ui.xml')
    return adb('shell','cat','/sdcard/ui.xml')
def nodes():
    try: root=ET.fromstring(dump())
    except Exception: return []
    out=[]
    for n in root.iter('node'):
        m=re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]',n.get('bounds',''))
        if m: out.append((n.get('text',''),n.get('content-desc',''),tuple(map(int,m.groups()))))
    return out
def find(txt):
    for t,d,b in nodes():
        if txt in t or txt in d: return b
def tap(txt, tries=1):
    for _ in range(tries):
        b=find(txt)
        if b:
            adb('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2)); print('tap',txt,flush=True); time.sleep(1.5); return True
        time.sleep(1)
    print('MISSING',txt,flush=True); return False
size=re.search(r'(\d+)x(\d+)',adb('shell','wm','size')); W,H=int(size[1]),int(size[2])
def swipe_up(): adb('shell','input','swipe',str(W//2),str(int(H*.75)),str(W//2),str(int(H*.30)),'500'); time.sleep(1)
def scroll_to(txt,n=12):
    for _ in range(n):
        if find(txt): return True
        swipe_up()
    return False
def shot(name): adb('shell','screencap','-p',f'/sdcard/{name}.png'); adb('pull',f'/sdcard/{name}.png','shots/')
import os; os.makedirs('shots',exist_ok=True)
# dismiss first-run dialogs
for t in ['While using','Allow','السماح','أثناء استخدام','موافق','حسناً','لاحقاً','Skip','تخطي']:
    if find(t): tap(t)
if find('اسمك إيه'):
    tap('اسمك'); time.sleep(1); adb('shell','input','text','Ramadan'); time.sleep(1)
    adb('shell','input','keyevent','KEYCODE_BACK'); time.sleep(1)
    tap('ابدأ',3); time.sleep(3)
for t in ['While using','Allow','السماح','أثناء استخدام','موافق','حسناً','لاحقاً','Skip','تخطي']:
    if find(t): tap(t)
time.sleep(2); shot('s0_home')
tap('الأذان',3); time.sleep(2); shot('s1_adhan')
ok=scroll_to('خيارات التذكير') or scroll_to('إخفاء الخيارات')
print('salawat card found',ok,flush=True)
if find('خيارات التذكير'): tap('خيارات التذكير')
time.sleep(1); shot('s2_salawat_opts')
for _ in range(3): swipe_up()
shot('s3_salawat_list')
tap('2 - اللهم صل وسلم'); time.sleep(1)
for _ in range(3): swipe_up()
shot('s4_salawat_list2')
tap('5 - اللهم صل على'); time.sleep(1)
for _ in range(2): swipe_up()
shot('s5_salawat_list3')
adb('shell','input','keyevent','KEYCODE_BACK'); time.sleep(1)
tap('المزيد',3); time.sleep(2); shot('s6_more')
if scroll_to('المساعد',4): tap('المساعد'); time.sleep(3); tap('فضل الصبر',3); time.sleep(3); shot('s7_assistant')
tap('الرئيسية',2); time.sleep(3); shot('s8_home')
print('done',flush=True)
