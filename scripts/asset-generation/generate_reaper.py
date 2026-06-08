"""Generate Little Reaper pet: looks like death, acts like a baby. Peak 反差萌."""
import math, os, random
from PIL import Image, ImageDraw

SIZE = 120
STAGES = {
    "baby":  {"robe": (40, 40, 50), "skin": (255, 210, 200), "cheek": (255, 150, 160), "eye": (255, 80, 120), "scythe": (180, 180, 180), "scale": 0.50},
    "child": {"robe": (35, 35, 45), "skin": (250, 200, 190), "cheek": (250, 140, 150), "eye": (240, 70, 110), "scythe": (170, 170, 170), "scale": 0.60},
    "teen":  {"robe": (30, 30, 40), "skin": (245, 195, 185), "cheek": (245, 130, 140), "eye": (230, 60, 100), "scythe": (160, 160, 160), "scale": 0.70},
    "adult": {"robe": (25, 25, 35), "skin": (240, 190, 180), "cheek": (240, 120, 130), "eye": (220, 50, 90), "scythe": (150, 150, 150), "scale": 0.80},
}

def hood(d, cx, cy, r, robe_c):
    d.ellipse([cx-int(r*1.15), cy-int(r*1.1), cx+int(r*1.15), cy+int(r*0.3)], fill=robe_c)
    pts = [(cx-int(r*0.7), cy+int(r*0.2)), (cx, cy-int(r*1.3)), (cx+int(r*0.7), cy+int(r*0.2))]
    d.polygon(pts, fill=robe_c)

def robe_body(d, cx, cy, r, robe_c):
    d.polygon([(cx-int(r*0.8), cy), (cx-int(r*1.0), cy+int(r*1.5)),
               (cx+int(r*1.0), cy+int(r*1.5)), (cx+int(r*0.8), cy)], fill=robe_c)

def face(d, cx, cy, r, skin_c, cheek_c):
    fr = int(r * 0.6)
    d.ellipse([cx-fr, cy-fr+2, cx+fr, cy+fr+2], fill=skin_c)
    cr = int(r*0.15)
    d.ellipse([cx-fr+2, cy+2, cx-fr+2+cr*2, cy+2+cr*2], fill=cheek_c)
    d.ellipse([cx+fr-2-cr*2, cy+2, cx+fr-2, cy+2+cr*2], fill=cheek_c)

def heart_eyes(d, cx, cy, r, eye_c, state="normal"):
    ed = int(r*0.22)
    ey = cy - int(r*0.05)
    if state == "heart":
        for x in [cx-ed, cx+ed]:
            d.text((x-5, ey-5), "♥", fill=eye_c)
    elif state == "closed":
        for x in [cx-ed, cx+ed]:
            d.arc([x-5, ey-2, x+5, ey+4], 0, 180, fill=(60,60,60), width=2)
    elif state == "wide":
        for x in [cx-ed, cx+ed]:
            d.ellipse([x-5, ey-5, x+5, ey+5], fill=(60,60,60))
            d.ellipse([x-2, ey-6, x+2, ey-2], fill=(255,255,255))
    elif state == "dead":
        for x in [cx-ed, cx+ed]:
            d.line([x-4,ey-4,x+4,ey+4], fill=(60,60,60), width=2)
            d.line([x-4,ey+4,x+4,ey-4], fill=(60,60,60), width=2)
    elif state == "cry":
        for x in [cx-ed, cx+ed]:
            d.ellipse([x-4, ey-4, x+4, ey+4], fill=(60,60,60))
            d.ellipse([x+4, ey+2, x+8, ey+10], fill=(100,180,255))
    else:
        for x in [cx-ed, cx+ed]:
            d.text((x-5, ey-5), "♥", fill=eye_c)

def reaper_mouth(d, cx, cy, r, style="smile"):
    my = cy + int(r*0.18)
    w = int(r*0.15)
    if style == "smile":
        d.arc([cx-w, my-3, cx+w, my+w], 0, 180, fill=(60,60,60), width=2)
    elif style == "open":
        d.ellipse([cx-w//2, my, cx+w//2, my+w], fill=(60,60,60))
    elif style == "sad":
        d.arc([cx-w, my+2, cx+w, my+w+4], 180, 360, fill=(60,60,60), width=2)
    elif style == "flat":
        d.line([cx-w, my+2, cx+w, my+2], fill=(60,60,60), width=2)
    elif style == "o":
        d.ellipse([cx-3, my, cx+3, my+6], fill=(60,60,60))

def scythe(d, cx, cy, r, sc_c, swing=0):
    sx = cx + int(r*0.8)
    sy = cy - int(r*0.5)
    d.line([sx, sy+int(r*0.8), sx, sy-int(r*0.6)+swing], fill=(100,80,60), width=2)
    d.arc([sx-10, sy-int(r*0.6)+swing-8, sx+8, sy-int(r*0.6)+swing+8], 180, 300, fill=sc_c, width=2)

def flower(d, cx, cy, r, fi):
    fx, fy = cx, cy - int(r*1.2) - fi*2
    for a in range(5):
        angle = math.radians(a*72 + fi*15)
        px = fx + int(math.cos(angle)*6)
        py = fy + int(math.sin(angle)*6)
        d.ellipse([px-3, py-3, px+3, py+3], fill=(255, 200, 100))
    d.ellipse([fx-2, fy-2, fx+2, fy+2], fill=(255, 100, 150))

def make(cfg, anim, fi, nf):
    img = Image.new("RGBA", (SIZE, SIZE), (0,0,0,0))
    d = ImageDraw.Draw(img)
    r = int(SIZE * cfg["scale"] * 0.38)
    cx, cy = SIZE//2, SIZE//2 + 8
    t = fi / max(nf-1, 1)
    rc, sk, ch, ec, sc = cfg["robe"], cfg["skin"], cfg["cheek"], cfg["eye"], cfg["scythe"]

    if anim == "idle":
        b = int(math.sin(t*math.pi*2)*3)
        scythe(d, cx, cy+b, r, sc)
        robe_body(d, cx, cy+b, r, rc)
        hood(d, cx, cy+b, r, rc)
        face(d, cx, cy+b, r, sk, ch)
        heart_eyes(d, cx, cy+b, r, ec)
        reaper_mouth(d, cx, cy+b, r, "smile")
    elif anim == "idle_blink":
        b = int(math.sin(t*math.pi*2)*2)
        scythe(d, cx, cy+b, r, sc)
        robe_body(d, cx, cy+b, r, rc); hood(d, cx, cy+b, r, rc); face(d, cx, cy+b, r, sk, ch)
        heart_eyes(d, cx, cy+b, r, ec, "closed" if fi==3 else "heart")
        reaper_mouth(d, cx, cy+b, r, "smile")
    elif anim == "walk":
        h = int(abs(math.sin(t*math.pi*2))*5); lean = int(math.sin(t*math.pi*2)*3)
        scythe(d, cx+lean, cy-h, r, sc, lean*2)
        robe_body(d, cx+lean, cy-h, r, rc); hood(d, cx+lean, cy-h, r, rc); face(d, cx+lean, cy-h, r, sk, ch)
        heart_eyes(d, cx+lean, cy-h, r, ec)
        reaper_mouth(d, cx+lean, cy-h, r, "smile")
    elif anim == "sleep":
        scythe(d, cx+int(r*0.5), cy+5, r, sc)
        robe_body(d, cx, cy+5, r, rc); hood(d, cx, cy+5, r, rc); face(d, cx, cy+5, r, sk, ch)
        heart_eyes(d, cx, cy+5, r, ec, "closed")
        reaper_mouth(d, cx, cy+5, r, "flat")
        x = cx+int(r*0.5); y = cy-int(r*0.3)-fi*3
        for i in range(min(fi+1,3)): d.text((x+i*6,y+i*10),"z",fill=(150,150,200))
    elif anim == "happy":
        b = int(abs(math.sin(t*math.pi*4))*7)
        robe_body(d, cx, cy-b, r, rc); hood(d, cx, cy-b, r, rc); face(d, cx, cy-b, r, sk, ch)
        heart_eyes(d, cx, cy-b, r, ec, "heart")
        reaper_mouth(d, cx, cy-b, r, "open")
        flower(d, cx, cy-b, r, fi)
    elif anim == "sad":
        robe_body(d, cx, cy+4, r, rc); hood(d, cx, cy+4, r, rc); face(d, cx, cy+4, r, sk, ch)
        heart_eyes(d, cx, cy+4, r, ec, "cry")
        reaper_mouth(d, cx, cy+4, r, "sad")
        scythe(d, cx-int(r*0.3), cy+4, r, sc)
    elif anim == "angry":
        s = int(math.sin(t*math.pi*6)*3)
        scythe(d, cx+s, cy, r, sc, s*3)
        robe_body(d, cx+s, cy, r, rc); hood(d, cx+s, cy, r, rc); face(d, cx+s, cy, r, sk, (255,100,100))
        heart_eyes(d, cx+s, cy, r, ec, "wide")
        reaper_mouth(d, cx+s, cy, r, "o")
        if fi%3==0: d.text((cx+s+int(r*0.6), cy-int(r*0.3)), "💢", fill=(255,50,50))
    elif anim == "surprised":
        sc2 = 1.0+0.06*abs(math.sin(t*math.pi*2)); sr = int(r*sc2)
        robe_body(d, cx, cy-3, sr, rc); hood(d, cx, cy-3, sr, rc); face(d, cx, cy-3, sr, sk, ch)
        heart_eyes(d, cx, cy-3, sr, ec, "wide")
        reaper_mouth(d, cx, cy-3, sr, "o")
        d.text((cx+sr, cy-sr-5), "!", fill=(255,80,80))
    elif anim == "love":
        b = int(math.sin(t*math.pi*2)*3)
        robe_body(d, cx, cy+b, r, rc); hood(d, cx, cy+b, r, rc); face(d, cx, cy+b, r, sk, (255,160,170))
        heart_eyes(d, cx, cy+b, r, ec, "heart")
        reaper_mouth(d, cx, cy+b, r, "smile")
        for i in range(min(fi+1,3)):
            d.text((cx+random.randint(-r,r), cy+b-r-8+i*8), "♥", fill=(255,80,120))
    elif anim in ("eat", "eat_chomp"):
        ch2 = fi%4
        robe_body(d, cx, cy, r, rc); hood(d, cx, cy, r, rc); face(d, cx, cy, r, sk, ch)
        heart_eyes(d, cx, cy, r, ec, "closed" if ch2>=2 else "heart")
        reaper_mouth(d, cx, cy, r, "open" if ch2<2 else "smile")
        fw = max(int(r*0.12),3); fx = cx+int(r*0.4); fy = cy+int(r*0.1)
        d.ellipse([fx-fw,fy-fw,fx+fw,fy+fw], fill=(255,200,100))
    elif anim == "dance":
        ox = int(math.sin(t*math.pi*4)*6); oy = int(abs(math.cos(t*math.pi*4))*4)
        robe_body(d, cx+ox, cy-oy, r, rc); hood(d, cx+ox, cy-oy, r, rc); face(d, cx+ox, cy-oy, r, sk, ch)
        heart_eyes(d, cx+ox, cy-oy, r, ec, "closed")
        reaper_mouth(d, cx+ox, cy-oy, r, "open")
        d.text((cx+ox+r, cy-oy-r), "♪", fill=(200,150,255))
    else:
        b = int(math.sin(t*math.pi*2)*2)
        scythe(d, cx, cy+b, r, sc)
        robe_body(d, cx, cy+b, r, rc); hood(d, cx, cy+b, r, rc); face(d, cx, cy+b, r, sk, ch)
        heart_eyes(d, cx, cy+b, r, ec)
        reaper_mouth(d, cx, cy+b, r, "smile")
    return img

ALL = [
    "idle","idle_blink","sit","walk","sleep",
    "happy","sad","angry","surprised","shy","excited","love","think","smug",
    "shake_dizzy","pet_head","poke_react","eat","play_ball","stretch",
    "wave","hug","refuse","umbrella","sunglasses","dance","night_glow",
    "exercise","charge_eat","low_battery","evolve","sneeze","trip","dream","talk","meditate"
]

def gen():
    base = "F:/pet/app/src/main/assets/animations/skin_reaper"
    nf=8; dur=180
    for sn, sc in STAGES.items():
        d2 = os.path.join(base, sn)
        os.makedirs(d2, exist_ok=True)
        for anim in ALL:
            frames = [make(sc, anim, i, nf) for i in range(nf)]
            rgba = []
            for f in frames:
                bg = Image.new("RGBA",(SIZE,SIZE),(255,255,255,0))
                bg.paste(f,(0,0),f)
                rgba.append(bg)
            out = os.path.join(d2, f"{anim}.gif")
            rgba[0].save(out, save_all=True, append_images=rgba[1:], duration=dur, loop=0, disposal=2, transparency=0)
        print(f"  reaper/{sn}: {len(ALL)}")

if __name__ == "__main__":
    gen()
    print("Done! Little Reaper generated.")
