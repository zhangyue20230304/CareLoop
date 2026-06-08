"""Generate expanded animation library for all layers."""
import math, os, random
from PIL import Image, ImageDraw, ImageFont

SIZE = 120
STAGES = {
    "baby":  {"color": (255, 182, 213), "eye": (60, 60, 60), "scale": 0.55, "cheek": (255, 140, 180)},
    "child": {"color": (255, 160, 200), "eye": (50, 50, 50), "scale": 0.65, "cheek": (255, 120, 170)},
    "teen":  {"color": (240, 140, 190), "eye": (40, 40, 40), "scale": 0.75, "cheek": (240, 110, 160)},
    "adult": {"color": (220, 120, 180), "eye": (30, 30, 30), "scale": 0.85, "cheek": (220, 100, 150)},
}

def body(d, cx, cy, r, c, sq=1.0):
    d.ellipse([cx-r, cy-int(r*sq), cx+r, cy+int(r*sq)], fill=c)

def eyes(d, cx, cy, r, ec, state="open", ox=0, oy=0):
    ed = int(r*0.35); er = max(int(r*0.12),2)
    lx,rx,ey = cx-ed+ox, cx+ed+ox, cy-int(r*0.15)+oy
    if state=="closed":
        d.line([lx-er,ey,lx+er,ey],fill=ec,width=2)
        d.line([rx-er,ey,rx+er,ey],fill=ec,width=2)
    elif state=="heart":
        for x in [lx,rx]:
            d.text((x-4,ey-4),"♥",fill=(255,80,120))
    elif state=="spiral":
        for x in [lx,rx]:
            d.text((x-4,ey-4),"@",fill=ec)
    elif state=="star":
        for x in [lx,rx]:
            d.text((x-3,ey-4),"★",fill=(255,200,50))
    else:
        for x in [lx,rx]:
            d.ellipse([x-er,ey-er,x+er,ey+er],fill=ec)
            hl=max(er//2,1)
            d.ellipse([x-hl+1,ey-hl,x+1,ey],fill=(255,255,255))

def cheeks(d,cx,cy,r,cc):
    cr=max(int(r*0.13),2); dist=int(r*0.55); cy2=cy+int(r*0.1)
    d.ellipse([cx-dist-cr,cy2-cr,cx-dist+cr,cy2+cr],fill=cc)
    d.ellipse([cx+dist-cr,cy2-cr,cx+dist+cr,cy2+cr],fill=cc)

def mouth(d,cx,cy,r,style="smile"):
    my=cy+int(r*0.2); w=int(r*0.2)
    if style=="smile": d.arc([cx-w,my-w//2,cx+w,my+w],0,180,fill=(200,80,120),width=2)
    elif style=="open": d.ellipse([cx-w//2,my-w//3,cx+w//2,my+w//2],fill=(200,80,120))
    elif style=="sad": d.arc([cx-w,my,cx+w,my+w],180,360,fill=(200,80,120),width=2)
    elif style=="flat": d.line([cx-w//2,my,cx+w//2,my],fill=(200,80,120),width=2)
    elif style=="o": or_=max(w//3,2); d.ellipse([cx-or_,my-or_,cx+or_,my+or_],fill=(200,80,120))
    elif style=="smug": d.arc([cx-w,my-w//2,cx+w,my+w//2],0,180,fill=(200,80,120),width=2); d.text((cx+w,my-5),"✧",fill=(255,200,50))
    elif style=="wave": d.arc([cx-w,my-2,cx+w,my+w],10,170,fill=(200,80,120),width=2)

def feet(d,cx,cy,r,c,off=0):
    fw=max(int(r*0.2),3); fh=max(int(r*0.1),2); fy=cy+r-fh//2
    d.ellipse([cx-int(r*0.3)-fw//2+off,fy,cx-int(r*0.3)+fw//2+off,fy+fh],fill=c)
    d.ellipse([cx+int(r*0.3)-fw//2-off,fy,cx+int(r*0.3)+fw//2-off,fy+fh],fill=c)

def particle_star(d,x,y,sz=3):
    d.line([x,y-sz,x,y+sz],fill=(255,230,100),width=1)
    d.line([x-sz,y,x+sz,y],fill=(255,230,100),width=1)

def particle_heart(d,x,y):
    d.text((x,y),"♥",fill=(255,100,150))

def make(cfg, anim, fi, nf):
    img = Image.new("RGBA",(SIZE,SIZE),(0,0,0,0))
    d = ImageDraw.Draw(img)
    c,ec,ch = cfg["color"],cfg["eye"],cfg["cheek"]
    r = int(SIZE*cfg["scale"]*0.45)
    cx,cy = SIZE//2, SIZE//2+5
    t = fi/max(nf-1,1)
    dk = tuple(max(v-30,0) for v in c)

    if anim=="idle":
        b=int(math.sin(t*math.pi*2)*3)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c); cheeks(d,cx,cy+b,r,ch); eyes(d,cx,cy+b,r,ec); mouth(d,cx,cy+b,r)
    elif anim=="idle_blink":
        b=int(math.sin(t*math.pi*2)*2)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c); cheeks(d,cx,cy+b,r,ch)
        eyes(d,cx,cy+b,r,ec,"closed" if fi==3 else "open"); mouth(d,cx,cy+b,r)
    elif anim=="sit":
        feet(d,cx,cy+5,r,dk); body(d,cx,cy+5,r,c,sq=0.85); cheeks(d,cx,cy+5,r,ch); eyes(d,cx,cy+5,r,ec); mouth(d,cx,cy+5,r)
    elif anim=="walk":
        h=int(abs(math.sin(t*math.pi*2))*5); l=int(math.sin(t*math.pi*2)*3)
        feet(d,cx+l,cy-h,r,dk,int(math.sin(t*math.pi*2)*4)); body(d,cx+l,cy-h,r,c); cheeks(d,cx+l,cy-h,r,ch); eyes(d,cx+l,cy-h,r,ec); mouth(d,cx+l,cy-h,r)
    elif anim=="sleep":
        feet(d,cx,cy+3,r,dk); body(d,cx,cy+3,r,c,sq=0.9); cheeks(d,cx,cy+3,r,ch); eyes(d,cx,cy+3,r,ec,"closed"); mouth(d,cx,cy+3,r,"flat")
        x=cx+int(r*0.5); y=cy-int(r*0.5)-fi*3
        for i in range(min(fi+1,3)):
            d.text((x+i*6,y+i*10),"z",fill=(150,150,220))
    elif anim=="happy":
        b=int(abs(math.sin(t*math.pi*4))*6)
        feet(d,cx,cy-b,r,dk); body(d,cx,cy-b,r,c); cheeks(d,cx,cy-b,r,ch); eyes(d,cx,cy-b,r,ec,"star" if fi%2==0 else "open"); mouth(d,cx,cy-b,r,"open")
        if fi%2==0:
            particle_star(d,cx-r,cy-b-r+5); particle_star(d,cx+r-5,cy-b-r+10)
    elif anim=="sad":
        dr=int(math.sin(t*math.pi*2)*2)+3
        feet(d,cx,cy+dr,r,dk); body(d,cx,cy+dr,r,c,sq=0.95); cheeks(d,cx,cy+dr,r,ch); eyes(d,cx,cy+dr,r,ec); mouth(d,cx,cy+dr,r,"sad")
        if fi%3!=0:
            ty=cy+dr-int(r*0.05)+(fi%4)*3
            d.ellipse([cx-int(r*0.35)-2,ty,cx-int(r*0.35)+2,ty+4],fill=(100,180,255))
    elif anim=="angry":
        s=int(math.sin(t*math.pi*8)*2)
        feet(d,cx+s,cy,r,dk); body(d,cx+s,cy,r,c); cheeks(d,cx+s,cy,r,(255,100,100)); eyes(d,cx+s,cy,r,ec)
        ed=int(r*0.35); eb=cy-int(r*0.3)
        d.line([cx+s-ed-4,eb-3,cx+s-ed+6,eb+2],fill=ec,width=2)
        d.line([cx+s+ed+4,eb-3,cx+s+ed-6,eb+2],fill=ec,width=2)
        mouth(d,cx+s,cy,r,"flat")
        if fi%2==0: d.text((cx+s+r-5,cy-r),"~",fill=(200,100,100))
    elif anim=="surprised":
        sc=1.0+0.05*abs(math.sin(t*math.pi*2)); sr=int(r*sc)
        feet(d,cx,cy-3,sr,dk); body(d,cx,cy-3,sr,c); cheeks(d,cx,cy-3,sr,ch); eyes(d,cx,cy-3,sr,ec,"open"); mouth(d,cx,cy-3,sr,"o")
        d.text((cx+sr-2,cy-sr-5),"!",fill=(255,100,100))
    elif anim=="shy":
        feet(d,cx,cy+2,r,dk); body(d,cx,cy+2,r,c,sq=0.92)
        cheeks(d,cx,cy+2,r,(255,120,150)); eyes(d,cx,cy+2,r,ec,"closed"); mouth(d,cx,cy+2,r,"wave")
        # hands covering face
        hw=int(r*0.3)
        d.ellipse([cx-hw-5,cy+2-5,cx-hw+5,cy+2+5],fill=c)
        d.ellipse([cx+hw-5,cy+2-5,cx+hw+5,cy+2+5],fill=c)
    elif anim=="love":
        b=int(math.sin(t*math.pi*2)*3)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c); cheeks(d,cx,cy+b,r,ch); eyes(d,cx,cy+b,r,ec,"heart"); mouth(d,cx,cy+b,r,"smile")
        for i in range(min(fi+1,3)):
            particle_heart(d,cx-r+i*20+random.randint(-3,3),cy+b-r-5+i*8)
    elif anim=="think":
        feet(d,cx+3,cy,r,dk); body(d,cx+3,cy,r,c); cheeks(d,cx+3,cy,r,ch); eyes(d,cx+3,cy,r,ec); mouth(d,cx+3,cy,r,"flat")
        d.text((cx+r-2,cy-r-8),"?",fill=(100,150,255))
        if fi%2==0: d.text((cx+r+5,cy-r-5),".",fill=(100,150,255))
    elif anim=="smug":
        feet(d,cx,cy,r,dk); body(d,cx,cy,r,c); cheeks(d,cx,cy,r,ch); eyes(d,cx,cy,r,ec,"closed"); mouth(d,cx,cy,r,"smug")
        if fi%2==0: particle_star(d,cx+r,cy-r+5,4)
    elif anim=="excited":
        angle=t*math.pi*4; ox=int(math.cos(angle)*5); oy=int(math.sin(angle)*3)-3
        feet(d,cx+ox,cy+oy,r,dk); body(d,cx+ox,cy+oy,r,c); cheeks(d,cx+ox,cy+oy,r,ch); eyes(d,cx+ox,cy+oy,r,ec,"star"); mouth(d,cx+ox,cy+oy,r,"open")
        for i in range(3): particle_star(d,cx+ox+random.randint(-r,r),cy+oy-r+random.randint(-5,5))
    elif anim=="shake_dizzy":
        ox=int(math.sin(t*math.pi*6)*8)
        feet(d,cx+ox,cy,r,dk); body(d,cx+ox,cy,r,c); cheeks(d,cx+ox,cy,r,ch); eyes(d,cx+ox,cy,r,ec,"spiral"); mouth(d,cx+ox,cy,r,"wave")
        for i in range(3):
            a=t*math.pi*2+i*2.09; sx=cx+ox+int(math.cos(a)*(r+5)); sy=cy-int(r*0.3)+int(math.sin(a)*5)
            particle_star(d,sx,sy,2)
    elif anim=="pet_head":
        feet(d,cx,cy+2,r,dk); body(d,cx,cy+2,r,c); cheeks(d,cx,cy+2,r,(255,130,170)); eyes(d,cx,cy+2,r,ec,"closed"); mouth(d,cx,cy+2,r,"smile")
        # hand on top
        d.ellipse([cx-8,cy+2-r-8,cx+8,cy+2-r+4],fill=(255,220,200))
    elif anim=="poke_react":
        jmp=-8 if fi<3 else 0
        feet(d,cx,cy+jmp,r,dk); body(d,cx,cy+jmp,r,c,sq=0.9 if fi<3 else 1.05); cheeks(d,cx,cy+jmp,r,ch); eyes(d,cx,cy+jmp,r,ec); mouth(d,cx,cy+jmp,r,"o" if fi<3 else "angry" if fi<3 else "flat")
        if fi<3: d.text((cx+r,cy+jmp-r),"!",fill=(255,100,100))
    elif anim=="wave":
        b=int(math.sin(t*math.pi*2)*2)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c); cheeks(d,cx,cy+b,r,ch); eyes(d,cx,cy+b,r,ec); mouth(d,cx,cy+b,r,"open")
        # waving hand
        ha=math.sin(t*math.pi*4)*30
        hx=cx+int(r*0.6); hy=cy+b-int(r*0.5)+int(math.sin(t*math.pi*4)*5)
        d.ellipse([hx-5,hy-5,hx+5,hy+5],fill=c)
    elif anim=="hug":
        feet(d,cx,cy,r,dk); body(d,cx,cy,r,c,sq=1.1); cheeks(d,cx,cy,r,(255,130,170)); eyes(d,cx,cy,r,ec,"heart"); mouth(d,cx,cy,r,"smile")
        # arms reaching out
        aw=int(r*0.7)
        d.ellipse([cx-aw-8,cy-3,cx-aw+2,cy+7],fill=c)
        d.ellipse([cx+aw-2,cy-3,cx+aw+8,cy+7],fill=c)
        for i in range(2): particle_heart(d,cx+random.randint(-r,r),cy-r+random.randint(-5,5))
    elif anim=="refuse":
        ox=int(math.sin(t*math.pi*6)*6)
        feet(d,cx,cy,r,dk); body(d,cx+ox,cy,r,c); cheeks(d,cx+ox,cy,r,ch); eyes(d,cx+ox,cy,r,ec,"closed"); mouth(d,cx+ox,cy,r,"flat")
        d.text((cx+ox+r,cy-r),"✕",fill=(200,80,80))
    elif anim in ("eat","eat_chomp"):
        ch2=fi%4; sq2=0.95 if ch2<2 else 1.05
        feet(d,cx,cy,r,dk); body(d,cx,cy,r,c,sq=sq2); cheeks(d,cx,cy,r,ch); eyes(d,cx,cy,r,ec,"closed" if ch2>=2 else "open"); mouth(d,cx,cy,r,"open" if ch2<2 else "smile")
        fw=max(int(r*0.15),3); fx=cx+int(r*0.5); fy=cy+int(r*0.15)-(3 if ch2<2 else 0)
        d.ellipse([fx-fw,fy-fw,fx+fw,fy+fw],fill=(255,200,100))
    elif anim=="play_ball":
        bx=cx+int(math.sin(t*math.pi*2)*15); by=cy+int(r*0.7)+int(abs(math.cos(t*math.pi*2))*10)
        d.ellipse([bx-6,by-6,bx+6,by+6],fill=(100,200,255))
        lean=int(math.sin(t*math.pi*2)*4)
        feet(d,cx+lean,cy,r,dk); body(d,cx+lean,cy,r,c); cheeks(d,cx+lean,cy,r,ch); eyes(d,cx+lean,cy,r,ec); mouth(d,cx+lean,cy,r,"open")
    elif anim=="stretch":
        sc=1.0+0.1*math.sin(t*math.pi); sr=int(r*sc)
        feet(d,cx,cy+3,sr,dk); body(d,cx,cy+3,sr,c,sq=0.8+0.2*math.sin(t*math.pi)); cheeks(d,cx,cy+3,sr,ch)
        eyes(d,cx,cy+3,sr,ec,"closed" if t>0.3 else "open"); mouth(d,cx,cy+3,sr,"open" if t>0.3 else "smile")
    elif anim=="dance":
        ox=int(math.sin(t*math.pi*4)*8); oy=int(abs(math.cos(t*math.pi*4))*5)
        feet(d,cx+ox,cy-oy,r,dk,int(math.sin(t*math.pi*4)*4)); body(d,cx+ox,cy-oy,r,c); cheeks(d,cx+ox,cy-oy,r,ch); eyes(d,cx+ox,cy-oy,r,ec,"closed"); mouth(d,cx+ox,cy-oy,r,"open")
        d.text((cx+ox+r,cy-oy-r),"♪",fill=(150,100,255))
    elif anim=="sunglasses":
        feet(d,cx,cy,r,dk); body(d,cx,cy,r,c); cheeks(d,cx,cy,r,ch); mouth(d,cx,cy,r,"smug")
        ed=int(r*0.35); ey=cy-int(r*0.15)
        d.rectangle([cx-ed-5,ey-4,cx-ed+7,ey+4],fill=(40,40,40))
        d.rectangle([cx+ed-7,ey-4,cx+ed+5,ey+4],fill=(40,40,40))
        d.line([cx-ed+7,ey,cx+ed-7,ey],fill=(40,40,40),width=2)
    elif anim=="umbrella":
        feet(d,cx,cy+3,r,dk); body(d,cx,cy+3,r,c); cheeks(d,cx,cy+3,r,ch); eyes(d,cx,cy+3,r,ec); mouth(d,cx,cy+3,r,"smile")
        # umbrella
        d.line([cx+int(r*0.3),cy+3-r,cx+int(r*0.3),cy+3-r-15],fill=(100,100,100),width=2)
        d.pieslice([cx+int(r*0.3)-15,cy+3-r-25,cx+int(r*0.3)+15,cy+3-r-5],180,360,fill=(255,100,150))
    elif anim=="night_glow":
        # glow aura
        gr=r+8+int(math.sin(t*math.pi*2)*3)
        d.ellipse([cx-gr,cy-gr,cx+gr,cy+gr],fill=(255,255,200,40))
        feet(d,cx,cy,r,dk); body(d,cx,cy,r,c); cheeks(d,cx,cy,r,ch); eyes(d,cx,cy,r,ec); mouth(d,cx,cy,r,"smile")
    elif anim=="exercise":
        # jumping jacks
        spread=int(math.sin(t*math.pi*4)*10)
        feet(d,cx,cy-abs(spread)//2,r,dk,spread)
        body(d,cx,cy-abs(spread)//2,r,c); cheeks(d,cx,cy-abs(spread)//2,r,ch)
        eyes(d,cx,cy-abs(spread)//2,r,ec,"closed"); mouth(d,cx,cy-abs(spread)//2,r,"open")
    elif anim=="charge_eat":
        # lightning bolt eating
        b=int(math.sin(t*math.pi*3)*2)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c,sq=1.05 if fi%2==0 else 0.95); cheeks(d,cx,cy+b,r,ch)
        eyes(d,cx,cy+b,r,ec,"closed"); mouth(d,cx,cy+b,r,"smile")
        d.text((cx+int(r*0.5),cy+b-5),"⚡",fill=(255,220,50))
    elif anim=="low_battery":
        feet(d,cx,cy+8,r,dk); body(d,cx,cy+8,r,c,sq=0.7)
        cheeks(d,cx,cy+8,r,(200,180,180)); eyes(d,cx,cy+8,r,ec,"closed"); mouth(d,cx,cy+8,r,"wave")
    elif anim=="evolve":
        sc=0.5+t*0.7; sr=int(r*sc)
        if fi<3:
            d.ellipse([cx-sr,cy-sr,cx+sr,cy+sr],fill=(255,255,200,int(200*t)))
        else:
            feet(d,cx,cy,sr,dk); body(d,cx,cy,sr,c); cheeks(d,cx,cy,sr,ch); eyes(d,cx,cy,sr,ec,"star"); mouth(d,cx,cy,sr,"open")
            for i in range(5): particle_star(d,cx+random.randint(-sr-10,sr+10),cy+random.randint(-sr-10,sr+10),4)
    elif anim=="sneeze":
        if fi<3:
            feet(d,cx,cy,r,dk); body(d,cx,cy,r,c); cheeks(d,cx,cy,r,(255,150,180)); eyes(d,cx,cy,r,ec,"closed"); mouth(d,cx,cy,r,"o")
        else:
            feet(d,cx,cy-3,r,dk); body(d,cx,cy-3,r,c,sq=1.1); cheeks(d,cx,cy-3,r,(255,130,170)); eyes(d,cx,cy-3,r,ec,"closed"); mouth(d,cx,cy-3,r,"open")
            d.text((cx+r,cy-3),"💨",fill=(200,200,200))
    elif anim=="trip":
        if fi<3:
            lean=fi*5
            feet(d,cx+lean,cy+fi*2,r,dk); body(d,cx+lean,cy+fi*2,r,c); cheeks(d,cx+lean,cy+fi*2,r,ch); eyes(d,cx+lean,cy+fi*2,r,ec,"open"); mouth(d,cx+lean,cy+fi*2,r,"o")
        else:
            feet(d,cx+10,cy+8,r,dk); body(d,cx+10,cy+8,r,c,sq=0.7); cheeks(d,cx+10,cy+8,r,ch); eyes(d,cx+10,cy+8,r,ec,"spiral"); mouth(d,cx+10,cy+8,r,"wave")
            d.text((cx+r+5,cy),"!",fill=(255,100,100))
    elif anim=="dream":
        feet(d,cx,cy+3,r,dk); body(d,cx,cy+3,r,c,sq=0.9); eyes(d,cx,cy+3,r,ec,"closed"); mouth(d,cx,cy+3,r,"smile")
        # dream bubble
        bx,by=cx+int(r*0.6),cy-int(r*0.8)-fi*2
        d.ellipse([bx-12,by-10,bx+12,by+10],fill=(255,255,255,180),outline=(200,200,200))
        d.text((bx-4,by-5),"☆",fill=(255,200,100))
    elif anim=="talk":
        b=int(math.sin(t*math.pi*3)*2)
        feet(d,cx,cy+b,r,dk); body(d,cx,cy+b,r,c); cheeks(d,cx,cy+b,r,ch); eyes(d,cx,cy+b,r,ec)
        mouth(d,cx,cy+b,r,"open" if fi%3!=0 else "smile")
        if fi%2==0: d.text((cx+r-2,cy+b-r-2),"...",fill=(180,180,180))
    elif anim=="meditate":
        feet(d,cx,cy+5,r,dk); body(d,cx,cy+5,r,c,sq=0.85); eyes(d,cx,cy+5,r,ec,"closed"); mouth(d,cx,cy+5,r,"smile")
        gr=r+5+int(math.sin(t*math.pi*2)*3)
        d.ellipse([cx-gr,cy+5-gr,cx+gr,cy+5+gr],outline=(200,200,255,100),width=1)
    else:
        body(d,cx,cy,r,c); eyes(d,cx,cy,r,ec); mouth(d,cx,cy,r)

    return img

ALL_ANIMS = [
    "idle","idle_blink","sit","walk","sleep",
    "happy","sad","angry","surprised","shy","excited","love","think","smug",
    "shake_dizzy","pet_head","poke_react","eat","play_ball","stretch","wave","hug","refuse",
    "umbrella","sunglasses","dance","night_glow","exercise","charge_eat","low_battery",
    "evolve","sneeze","trip","dream","talk","meditate"
]

def generate():
    base = "F:/pet/app/src/main/assets/animations"
    nf=8; dur=180
    for sn,sc in STAGES.items():
        d2 = os.path.join(base,sn)
        os.makedirs(d2,exist_ok=True)
        for anim in ALL_ANIMS:
            frames=[make(sc,anim,i,nf) for i in range(nf)]
            rgba=[Image.new("RGBA",(SIZE,SIZE),(255,255,255,0)).copy() for _ in frames]
            for i,f in enumerate(frames):
                rgba[i].paste(f,(0,0),f)
            out=os.path.join(d2,f"{anim}.gif")
            rgba[0].save(out,save_all=True,append_images=rgba[1:],duration=dur,loop=0,disposal=2,transparency=0)
        print(f"  {sn}: {len(ALL_ANIMS)} animations")

if __name__=="__main__":
    generate()
    print("Done!")
