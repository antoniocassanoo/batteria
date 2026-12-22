"""Le immagini del README: python prove/schermate.py. Prende le schermate di esempio e le mette in fila, arrotondate, su fondo trasparente."""
from PIL import Image, ImageDraw
L, ARIA, R = 420, 28, 44
def scheda(f):
    im = Image.open(f).convert('RGB')
    im = im.crop((0, 50, im.width, im.height)) if '/n' in f or '/g' in f else im
    im = im.resize((L, im.height * L // im.width), Image.LANCZOS)
    m = Image.new('L', (im.width * 4, im.height * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, m.width - 1, m.height - 1), R * 4, fill=255)
    m = m.resize(im.size, Image.LANCZOS)
    o = im.convert('RGBA'); o.putalpha(m)
    b = Image.new('RGBA', (im.width * 2, im.height * 2), (0, 0, 0, 0))
    ImageDraw.Draw(b).rounded_rectangle((1, 1, b.width - 2, b.height - 2), R * 2, outline=(128, 134, 148, 150), width=4)
    o.alpha_composite(b.resize(im.size, Image.LANCZOS))
    return o
for lingua in ('en', 'it'):
    for tema in 'ng':
        v = [scheda(f'prove/foto/{lingua}/{tema}{k}.png') for k in ('0', '1', '2', '3tocco', '4')]
        h = min(i.height for i in v)
        o = Image.new('RGBA', (len(v) * L + (len(v) - 1) * ARIA, h), (0, 0, 0, 0))
        for k, i in enumerate(v): o.paste(i, (k * (L + ARIA), 0))
        o.save(f'grafica/schermate/{lingua}-{"scuro" if tema == "n" else "chiaro"}.webp', quality=90, method=6)
