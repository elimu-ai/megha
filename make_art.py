# Paints the space background and app icon. astronaut.png is cut out from the supplied illustration.
import numpy as np, random
from PIL import Image, ImageDraw, ImageFilter
random.seed(7); rng=np.random.default_rng(7)
W,H=720,1560
bg=Image.new('RGB',(W,H),(54,30,72)); d=ImageDraw.Draw(bg)
def blobs(img,n,colors,alpha,r0,r1):
    l=Image.new('RGBA',img.size);ld=ImageDraw.Draw(l)
    for _ in range(n):
        x,y,r=random.randrange(W),random.randrange(H),random.randint(r0,r1)
        ld.ellipse((x-r,y-r,x+r,y+r),fill=random.choice(colors)+(alpha,))
    img.paste(Image.alpha_composite(img.convert('RGBA'),l.filter(ImageFilter.GaussianBlur(30))).convert('RGB'))
blobs(bg,40,[(40,20,58),(78,38,92),(46,28,80)],120,60,200)
def planet(cx,cy,r,base,marks,style,ring=None):
    s=2*r;p=Image.new('RGBA',(s,s),base+(255,));pd=ImageDraw.Draw(p)
    for i in range(9):
        c=marks[i%len(marks)]+(235,)
        if style=='stripes': y=i*s//9;pd.line([(0,y+s//8),(s,y-s//8)],fill=c,width=s//18)
        elif style=='swirl': x,y=random.randrange(s),random.randrange(s);pd.ellipse((x-r*.7,y-r*.18,x+r*.7,y+r*.18),fill=c)
        else: x,y,q=random.randrange(s),random.randrange(s),random.randint(r//9,r//4);pd.ellipse((x-q,y-q,x+q,y+q),fill=c)
    m=Image.new('L',(s,s));ImageDraw.Draw(m).ellipse((0,0,s-1,s-1),fill=255)
    def half(a,b):
        ImageDraw.Draw(bg).arc((cx-r*1.6,cy-r*.45,cx+r*1.6,cy+r*.45),a,b,fill=ring,width=max(6,r//6))
    if ring: half(180,360)
    bg.paste(p,(cx-r,cy-r),m)
    if ring: half(0,180)
planet(300,-40,230,(104,52,128),[(52,128,134),(142,62,150)],'swirl')
planet(735,150,130,(168,62,96),[(226,112,70),(120,48,112)],'stripes')
planet(-40,610,95,(112,140,150),[(70,170,170),(170,110,160)],'swirl')
planet(105,1250,85,(42,138,122),[(232,98,58),(60,100,110)],'spots',ring=(190,176,214))
planet(668,1140,42,(160,170,160),[(214,92,66)],'spots')
d=ImageDraw.Draw(bg)
d.ellipse((150,1425,900,1900),fill=(150,138,160))
for x,y,a,b in [(300,1465,46,14),(470,1500,70,22),(620,1455,30,10),(230,1530,28,10),(640,1540,44,15)]:
    d.ellipse((x-a,y-b,x+a,y+b),fill=(98,84,112))
for _ in range(230):
    x,y,r=random.randrange(W),random.randrange(1400),random.choice([1,1,1,2,2,3])
    d.ellipse((x-r,y-r,x+r,y+r),fill=(226,218,240))
a=np.array(bg).astype(float)
grain=rng.normal(0,9,(H,W))
coarse=np.array(Image.fromarray((rng.random((H//6,W//6))*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(float)-128
a+=(grain+coarse*.12)[...,None]
Image.fromarray(a.clip(0,255).astype(np.uint8)).save('app/src/main/res/drawable-nodpi/bg.jpg',quality=82)
icon=bg.crop((0,500,500,1000)).resize((192,192))
ast=Image.open('app/src/main/res/drawable-nodpi/astronaut.png');ast.thumbnail((180,180))
icon=icon.convert('RGBA');icon.alpha_composite(ast,((192-ast.width)//2,(192-ast.height)//2))
m=Image.new('L',(192,192));ImageDraw.Draw(m).rounded_rectangle((0,0,191,191),44,fill=255);icon.putalpha(m)
icon.save('app/src/main/res/drawable-nodpi/icon.png')
