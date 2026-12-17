#!/usr/bin/env python3
"""يقرأ شجرة واجهة الأندرويد ويلاقي عنصر بالكلام اللي فيه."""
import re, subprocess, sys
import xml.etree.ElementTree as ET

def raw():
    subprocess.run(['adb','shell','uiautomator','dump','/sdcard/ui.xml'], capture_output=True)
    return subprocess.run(['adb','shell','cat','/sdcard/ui.xml'], capture_output=True, text=True).stdout

def nodes(xml):
    i = xml.find('<?xml')
    if i < 0: return []
    try:
        root = ET.fromstring(xml[i:].strip())
    except Exception:
        return []
    out = []
    for n in root.iter('node'):
        m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds',''))
        if not m: continue
        x1,y1,x2,y2 = map(int, m.groups())
        out.append({'text': n.get('text',''), 'desc': n.get('content-desc',''),
                    'cls': n.get('class',''), 'x': (x1+x2)//2, 'y': (y1+y2)//2,
                    'w': x2-x1, 'h': y2-y1})
    return out

cmd = sys.argv[1] if len(sys.argv) > 1 else 'list'
xml = raw()
ns = nodes(xml)
if cmd == 'list':
    for n in ns:
        if n['text'] or n['desc']:
            print(f"{n['text']!r}|{n['desc']!r}|{n['cls'].split('.')[-1]}|{n['x']},{n['y']}|{n['w']}x{n['h']}")
elif cmd == 'find':
    needle = sys.argv[2].lower()
    for n in ns:
        if needle in n['text'].lower() or needle in n['desc'].lower():
            print(n['x'], n['y']); break
    else:
        sys.exit(1)
elif cmd == 'all':
    for n in ns:
        print(f"{n['cls'].split('.')[-1]}|{n['x']},{n['y']}|{n['w']}x{n['h']}|{n['text'][:24]!r}|{n['desc'][:24]!r}")
elif cmd == 'cards':
    # كروت معاينة الويدجت: عناصر كبيرة، مرتّبة من فوق لتحت
    big = [n for n in ns if 'Image' in n['cls'] and n['w'] >= 140 and n['h'] >= 100]
    big.sort(key=lambda n: n['y'])
    for i, n in enumerate(big):
        print(i, n['x'], n['y'], f"{n['w']}x{n['h']}", n['cls'].split('.')[-1])
elif cmd == 'save':
    open(sys.argv[2], 'w').write(xml)
