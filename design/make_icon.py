import math
from PIL import Image, ImageDraw, ImageFilter
S=2048
def star(c,r,rot=0):
    pts=[]
    for k in range(16):
        a=math.radians(k*22.5+rot-90); rr=r if k%2==0 else r*0.80
        pts.append((c+rr*math.cos(a),c+rr*math.sin(a)))
    return pts
def fg():
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im); c=S/2
    gold=(244,200,80,255); dark=(10,70,58,255)
    # rub el hizb: two squares
    for rot in (0,45):
        pts=[(c+560*math.cos(math.radians(rot+90*k-45)*1)*1.0, c+560*math.sin(math.radians(rot+90*k-45))) for k in range(4)]
        d.polygon(pts,fill=gold)
    # inner dark disc
    d.ellipse([c-400,c-400,c+400,c+400],fill=dark)
    d.ellipse([c-400,c-400,c+400,c+400],outline=(255,226,140,255),width=14)
    # crescent
    cr=Image.new('L',(S,S),0); cd=ImageDraw.Draw(cr)
    cd.ellipse([c-280,c-280,c+280,c+280],fill=255)
    cd.ellipse([c-170,c-330,c+390,c+230],fill=0)
    gold2=Image.new('RGBA',(S,S),(255,214,100,255))
    im.paste(gold2,(0,0),cr)
    # small star
    sd=ImageDraw.Draw(im); sx,sy=c+215,c-35
    pts=[]
    for k in range(10):
        a=math.radians(k*36-90); rr=78 if k%2==0 else 32
        pts.append((sx+rr*math.cos(a),sy+rr*math.sin(a)))
    sd.polygon(pts,fill=(255,226,140,255))
    return im
def bg():
    im=Image.new('RGBA',(S,S)); px=im.load()
    for y in range(S):
        for x in range(S):
            t=min(1,math.hypot(x-S*0.35,y-S*0.3)/(S*0.95))
            px[x,y]=(int(14+(5-14)*t*0+ (12-18)*t+18-0),int(112-62*t),int(88-42*t),255)
    return im
from PIL import ImageFont
F0=fg()
def compose(scale_all=1.0):
    C=Image.new('RGBA',(S,S),(0,0,0,0))
    e=F0.resize((int(S*0.69),)*2,Image.LANCZOS)
    C.alpha_composite(e,((S-e.width)//2,int(S*0.405-e.height/2)))
    font=ImageFont.truetype('ArefRuqaa-Bold.ttf',420,layout_engine=ImageFont.Layout.RAQM)
    d=ImageDraw.Draw(C)
    txt='ترتيلي'
    bb=d.textbbox((0,0),txt,font=font,direction='rtl',language='ar')
    w=bb[2]-bb[0]; h=bb[3]-bb[1]
    k=min(1.0,(S*0.60)/w)
    if k<1.0:
        font=ImageFont.truetype('ArefRuqaa-Bold.ttf',int(420*k),layout_engine=ImageFont.Layout.RAQM)
        bb=d.textbbox((0,0),txt,font=font,direction='rtl',language='ar'); w=bb[2]-bb[0]; h=bb[3]-bb[1]
    d.text((S/2-w/2-bb[0],S*0.70-h/2-bb[1]),txt,font=font,fill=(255,226,140,255),direction='rtl',language='ar')
    if scale_all!=1.0:
        z=C.resize((int(S*scale_all),)*2,Image.LANCZOS); o=(z.width-S)//2; C=z.crop((o,o,o+S,o+S))
    return C
F=compose(1.0); B=bg()
adapt=F
adapt.resize((432,432),Image.LANCZOS).save('fg.png')
leg=B.copy(); leg.alpha_composite(compose(1.12))
m=Image.new('L',(S,S),0); ImageDraw.Draw(m).rounded_rectangle([0,0,S,S],radius=int(S*0.22),fill=255)
sq=Image.new('RGBA',(S,S),(0,0,0,0)); sq.paste(leg,(0,0),m)
mr=Image.new('L',(S,S),0); ImageDraw.Draw(mr).ellipse([0,0,S,S],fill=255)
rd=Image.new('RGBA',(S,S),(0,0,0,0)); rd.paste(leg,(0,0),mr)
import os
R='/tmp/tarteeli/app/src/main/res/'
for d,sz in (('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)):
    sq.resize((sz,sz),Image.LANCZOS).save(f'{R}mipmap-{d}/ic_launcher.png')
    rd.resize((sz,sz),Image.LANCZOS).save(f'{R}mipmap-{d}/ic_launcher_round.png')
adapt.resize((432,432),Image.LANCZOS).save(R+'drawable-nodpi/ic_launcher_foreground.png')
# preview: adaptive circle mask + squircle
pv=Image.new('RGBA',(1100,560),(245,245,245,255))
a=B.copy(); a.alpha_composite(adapt)
a=a.resize((480,480),Image.LANCZOS)
cm=Image.new('L',(480,480),0); ImageDraw.Draw(cm).ellipse([0,0,480,480],fill=255)
pv.paste(a,(40,40),cm)
l=sq.resize((480,480),Image.LANCZOS); pv.paste(l,(580,40),l)
pv.convert('RGB').save('preview.png')
