"""Builds the app icon and TV banner from docs/brand/app-icon-source.png.
Run from the repository root: python3 docs/brand/make_icons.py (needs Pillow and numpy)."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
R='app/src/main/res'
SRC=Image.open('docs/brand/app-icon-source.png').convert('RGB')   # 1254 px, black background
CX,CY=627.5,597.5          # centre of the rounded square
SQ=905                     # rounded square width incl. rim (175..1080)
def logo(px):
    """the logo scaled so the rounded square is px wide, as an RGB image of the full source"""
    s=px/SQ; return SRC.resize((round(1254*s),round(1254*s)),Image.LANCZOS),s
def place(canvas,px,cx,cy):
    im,s=logo(px); canvas.paste(im,(round(cx-CX*s),round(cy-CY*s))); return canvas
# 1) adaptive foreground 432 px (108 dp @4x); square 232 px wide stays inside the 66 dp safe circle
fg=place(Image.new('RGB',(432,432),(0,0,0)),232,216,216); fg.save(f'{R}/drawable/ic_logo_fg.png',optimize=True)
# 2) legacy mipmaps (API 24/25): square fills the icon, round version with a circular mask
big=place(Image.new('RGB',(1024,1024),(0,0,0)),860,512,512)
mask=Image.new('L',(4096,4096),0); ImageDraw.Draw(mask).ellipse((0,0,4095,4095),fill=255)
for d,n in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    sq=big.resize((n,n),Image.LANCZOS); sq.save(f'{R}/mipmap-{d}/ic_launcher.webp',lossless=True)
    rb=place(Image.new('RGB',(1024,1024),(0,0,0)),700,512,512).resize((n,n),Image.LANCZOS).convert('RGBA')
    rb.putalpha(mask.resize((n,n),Image.LANCZOS)); rb.save(f'{R}/mipmap-{d}/ic_launcher_round.webp',lossless=True)
# 3) TV banner 640x360 (320x180 dp @2x)
W,H=640,360
ban=Image.new('RGB',(W,H),(0,0,0))
# faint colour wash so the banner is not flat black
g=np.zeros((H,W,3)); xx=np.linspace(0,1,W)[None,:,None]; yy=np.linspace(0,1,H)[:,None,None]
wash=np.array([20,200,255])*np.exp(-((xx-0.2)**2/0.08+(yy-0.5)**2/0.25))*0.10+np.array([160,40,255])*np.exp(-((xx-1.0)**2/0.15+(yy-1)**2/0.3))*0.08
ban=Image.fromarray(np.clip(wash,0,255).astype('uint8'))
lg,s=logo(236); lgm=Image.fromarray((np.asarray(lg).max(2)>0).astype('uint8')*255)
# paste logo with "lighten" so its black background blends into the wash
lx,ly=round(150-CX*s),round(180-CY*s)
reg=np.asarray(ban.crop((lx,ly,lx+lg.width,ly+lg.height))).astype(int)
mixed=np.maximum(reg,np.asarray(lg).astype(int)[:reg.shape[0],:reg.shape[1]])
ban.paste(Image.fromarray(mixed.astype('uint8')),(lx,ly))
# "IPVIO" in Orbitron Black (weight 900) with a 2 px stroke, centred on the logo
f=ImageFont.truetype('docs/brand/fonts/Orbitron-VariableFont_wght.ttf',74); f.set_variation_by_axes([900])
d=ImageDraw.Draw(ban); track=4
w=sum(d.textlength(c,font=f) for c in 'IPVIO')+track*4
x=296+(316-w)/2
bb=d.textbbox((0,0),'IPVIO',font=f); y=180-(bb[1]+bb[3])/2
for c in 'IPVIO':
    d.text((x,y),c,font=f,fill=(255,255,255),stroke_width=2,stroke_fill=(255,255,255)); x+=d.textlength(c,font=f)+track
ban.save(f'{R}/drawable/banner.png',optimize=True)

# 4) in-app mark (BrandMark, res/drawable/ic_brand_mark.png): 256 px RGBA, the rounded square opaque,
#    the glow around it kept as soft transparency so it sits on any dark screen
a=np.asarray(SRC).astype(float)
Hh,Ww,_=a.shape
yy,xx=np.mgrid[0:Hh,0:Ww].astype(float)
x0,x1,y0,y1,rr=172.0,1083.0,159.0,1037.0,210.0
cx,cy,hx,hy=(x0+x1)/2,(y0+y1)/2,(x1-x0)/2,(y1-y0)/2
qx=np.abs(xx-cx)-(hx-rr); qy=np.abs(yy-cy)-(hy-rr)
sd=np.sqrt(np.maximum(qx,0)**2+np.maximum(qy,0)**2)+np.minimum(np.maximum(qx,qy),0)-rr
m=np.clip(0.5-sd,0,1)[...,None]                     # 1 inside the square, anti-aliased edge
ga=(a.max(2)/255.0)[...,None]                        # glow outside: brightness as opacity
glow=np.where(ga>0,a/np.maximum(ga,1e-6),0)
alpha=m+(1-m)*ga
rgb=np.where(m>=1,a,(a*m+glow*ga*(1-m))/np.maximum(alpha,1e-6))
rgba=np.dstack([np.clip(rgb,0,255),np.clip(alpha*255,0,255)]).astype('uint8')
half=497
crop=Image.fromarray(rgba,'RGBA').crop((round(cx-half),round(cy-half),round(cx+half),round(cy+half)))
crop.resize((256,256),Image.LANCZOS).save(f'{R}/drawable/ic_brand_mark.png',optimize=True)
