"""Affianca le foto: python prove/tavola.py uscita.jpg a.png b.png …"""
import sys
from PIL import Image
im=[Image.open(f).convert('RGB') for f in sys.argv[2:]]
im=[i.resize((560,int(i.height*560/i.width))) for i in im]
o=Image.new('RGB',(570*len(im)-10,max(i.height for i in im)),(120,)*3)
for k,i in enumerate(im): o.paste(i,(570*k,0))
o.save(sys.argv[1],quality=88)
