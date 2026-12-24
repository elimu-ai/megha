import subprocess, time, re, base64, io
import xml.etree.ElementTree as ET
from PIL import Image
def adb(*a, out=False):
    r = subprocess.run(['adb', *a], capture_output=True); return r.stdout if out else r.stdout.decode(errors='ignore')
def nodes():
    adb('shell', 'uiautomator', 'dump', '/sdcard/u.xml')
    try: root = ET.fromstring(adb('shell', 'cat', '/sdcard/u.xml'))
    except Exception: return []
    res = []
    for n in root.iter('node'):
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        res.append((n.get('text'), n.get('content-desc'), (x1+x2)//2, (y1+y2)//2, n.get('enabled') == 'true'))
    return res
def find(key):
    for t, d, x, y, _ in nodes():
        if key in (t, d): return x, y
def tap(key):
    p = find(key)
    print('tap', key, p, flush=True)
    if p: adb('shell', 'input', 'tap', str(p[0]), str(p[1]))
    return p
shots = []
def shot(name):
    im = Image.open(io.BytesIO(adb('exec-out', 'screencap', '-p', out=True))).convert('RGB')
    im = im.resize((360, round(360 * im.height / im.width)))
    b = io.BytesIO(); im.save(b, 'JPEG', quality=70); shots.append((name, base64.b64encode(b.getvalue()).decode()))

C = dict(m='म', n='न', s='स', l='ल', r='र'); V = dict(aa='ा', ii='ी', uu='ू', e='े', o='ो')
def current():
    ids = re.findall(r'meghacheck\W+(\w+_\w+)', adb('logcat', '-d', '-s', 'meghacheck'))
    return ids[-1]
def choices():
    return [d for t, d, *_ in nodes() if d and d.startswith('Choice')]
def play_level(tag, mistakes):
    seen = set()
    for step in range(60):
        n = nodes(); texts = [t for t, d, *_ in n]; descs = [d for t, d, *_ in n]
        if 'Home' in descs and 'Listen again' not in descs:
            time.sleep(0.3); shot(tag + 'finished'); return True
        if 'Next' in descs:
            if '+' in texts:
                k, v = current().split('_')
                a, b = find(C[k]), find({'aa':'आ','ii':'ई','uu':'ऊ','e':'ए','o':'ओ'}[v])
                if 'tapped' not in seen:  # tap both sounds instead of dragging
                    seen.add('tapped')
                    if a: adb('shell', 'input', 'tap', *map(str, a)); time.sleep(1)
                    if b: adb('shell', 'input', 'tap', *map(str, b))
                elif a and b: adb('shell', 'input', 'swipe', *map(str, a), *map(str, b), '900')
                time.sleep(3)
            tap('Next'); time.sleep(2)
        elif 'Hear the syllable' in descs:
            k, v = current().split('_')
            if 'listen' not in seen: shot(tag + 'listen'); seen.add('listen')
            right = find(C[k] + V[v])
            if right: adb('shell', 'input', 'tap', *map(str, right))
            if 'correct' not in seen: time.sleep(0.3); shot(tag + 'correct'); seen.add('correct')
            time.sleep(4)
        elif 'Check' in descs:
            want = current(); adb('logcat', '-c')
            for i in (1, 2, 3):
                tap('Choice %d' % i); time.sleep(1.5)
                if re.findall(r'meghapick\W+(\w+_\w+)', adb('logcat', '-d', '-s', 'meghapick'))[-1:] == [want]: break
            adb('shell', 'log', '-t', 'meghacheck', want)
            if 'read' not in seen: shot(tag + 'read'); seen.add('read')
            tap('Check'); time.sleep(6)
        else: time.sleep(2)
    return False
def run(tag):
    adb('shell', 'pm', 'clear', 'ai.elimu.megha'); adb('logcat', '-c')
    adb('shell', 'am', 'start', '-n', 'ai.elimu.megha/.MainActivity'); time.sleep(10)
    tap('Wait'); shot(tag + 'home')
    tap('Level म'); time.sleep(4); shot(tag + 'blend')
    done = play_level(tag, False)
    print(tag, 'finished level:', done)
    if done:
        tap('Home'); time.sleep(3); shot(tag + 'home_after')
        print(tag, 'level 2 unlocked:', find('Level न') is not None)
        tap('Level न'); time.sleep(3)
        adb('shell', 'input', 'keyevent', 'BACK'); time.sleep(2)
        print(tag, 'back returns home:', find('Level म') is not None)
adb('logcat', '-c')
adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk')
run('')
adb('shell', 'wm', 'size', '720x1280'); adb('shell', 'wm', 'density', '320'); time.sleep(3)
run('small_')
log = adb('logcat', '-d', '-s', 'AndroidRuntime:E')
crash = adb('logcat', '-b', 'crash', '-d')
print('CRASHLOG-BEGIN'); print((log + crash)[-4000:]); print('CRASHLOG-END')
for name, data in shots: print('SHOT', name, data, flush=True)
