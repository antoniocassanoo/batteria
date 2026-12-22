"""I pulsanti del README: python prove/pulsanti.py [percorso di Chrome]. Escono a doppia risoluzione, su fondo trasparente."""
import pathlib, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
CHROME = sys.argv[1] if len(sys.argv) > 1 else r'C:\Program Files\Google\Chrome\Application\chrome.exe'
G = pathlib.Path(__file__).resolve().parent.parent / 'grafica'
def fai(n):
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as d:
        f = pathlib.Path(d) / 'a.png'
        subprocess.run([CHROME, '--headless=new', f'--user-data-dir={d}/p', '--hide-scrollbars', '--force-device-scale-factor=2', '--default-background-color=00000000',
                        '--virtual-time-budget=5000', '--window-size=600,64', f'--screenshot={f}', (G / 'pulsanti.html').as_uri() + '#' + n], capture_output=True, timeout=50)
        im = Image.open(f).convert('RGBA')
    im = im.crop(im.getbbox())
    im.save(G / 'pulsanti' / f'{n}.png', optimize=True)
    return n, im.size
with ThreadPoolExecutor(3) as e:
    for r in e.map(fai, [f'{l}-{k}' for l in ('en', 'it') for k in ('scarica', 'aggiorna', 'completi', 'versioni')]): print(*r)
