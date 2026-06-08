"""Generate Labubu-style gremlin pet: ugly-cute, chaotic, anti-cute aesthetic."""
import math, os, random
from PIL import Image, ImageDraw

SIZE = 120

STAGES = {
    "baby": {
        "body": (180, 210, 160),  "outline": (80, 90, 70),
        "horn": (200, 180, 100),  "belly": (210, 230, 190),
        "eye_w": (255, 255, 240), "pupil": (20, 20, 20),
        "mouth": (180, 60, 70),   "tongue": (220, 100, 110),
        "tooth": (240, 240, 220), "cheek": (220, 160, 160),
        "scale": 0.50
    },
    "child": {
        "body": (160, 195, 145),  "outline": (70, 80, 60),
        "horn": (190, 170, 90),   "belly": (195, 215, 175),
        "eye_w": (255, 255, 235), "pupil": (15, 15, 15),
        "mouth": (170, 50, 60),   "tongue": (210, 90, 100),
        "tooth": (235, 235, 215), "cheek": (210, 150, 150),
        "scale": 0.60
    },
    "teen": {
        "body": (140, 175, 130),  "outline": (60, 70, 50),
        "horn": (180, 160, 80),   "belly": (180, 200, 160),
        "eye_w": (250, 250, 230), "pupil": (10, 10, 10),
        "mouth": (160, 40, 50),   "tongue": (200, 80, 90),
        "tooth": (230, 230, 210), "cheek": (200, 140, 140),
        "scale": 0.70
    },
    "adult": {
        "body": (120, 155, 115),  "outline": (50, 60, 40),
        "horn": (170, 150, 70),   "belly": (165, 185, 145),
        "eye_w": (245, 245, 225), "pupil": (5, 5, 5),
        "mouth": (150, 30, 40),   "tongue": (190, 70, 80),
        "tooth": (225, 225, 205), "cheek": (190, 130, 130),
        "scale": 0.80
    },
}

def blob_body(d, cx, cy, r, color, outline, squash=1.0, lean=0):
    """Irregular potato-shaped body, not a perfect circle."""
    rx = int(r * 1.1)
    ry = int(r * squash)
    pts = []
    for i in range(36):
        a = math.radians(i * 10)
        wobble = 1.0 + 0.08 * math.sin(a * 3) + 0.05 * math.cos(a * 5)
        x = cx + lean + int(rx * wobble * math.cos(a))
        y = cy + int(ry * wobble * math.sin(a))
        pts.append((x, y))
    d.polygon(pts, fill=color, outline=outline)

def belly_patch(d, cx, cy, r, color):
    br = int(r * 0.55)
    d.ellipse([cx - br, cy - int(br * 0.3), cx + br, cy + int(br * 0.8)], fill=color)

def horns(d, cx, cy, r, color, outline, wiggle=0):
    for side in [-1, 1]:
        hx = cx + side * int(r * 0.35) + wiggle * side
        hy = cy - r + 2
        pts = [(hx - 4, hy), (hx + side * 2, hy - 14), (hx + 6, hy)]
        d.polygon(pts, fill=color, outline=outline)

def gremlin_eyes(d, cx, cy, r, cfg, state="normal", lean=0):
    """Asymmetric eyes - left bigger than right. The signature look."""
    ew, pu = cfg["eye_w"], cfg["pupil"]
    ed = int(r * 0.3)
    lx = cx - ed + lean
    rx = cx + ed + lean
    ey = cy - int(r * 0.15)

    if state == "normal":
        # Left eye bigger
        d.ellipse([lx - 9, ey - 10, lx + 9, ey + 8], fill=ew, outline=cfg["outline"])
        d.ellipse([lx - 4, ey - 4, lx + 4, ey + 4], fill=pu)
        d.ellipse([lx - 2, ey - 6, lx + 2, ey - 2], fill=(255, 255, 255))
        # Right eye smaller
        d.ellipse([rx - 6, ey - 7, rx + 6, ey + 5], fill=ew, outline=cfg["outline"])
        d.ellipse([rx - 3, ey - 3, rx + 3, ey + 3], fill=pu)
        d.ellipse([rx - 1, ey - 5, rx + 1, ey - 2], fill=(255, 255, 255))
    elif state == "evil":
        # Squinting evil grin eyes
        d.line([lx - 8, ey + 2, lx, ey - 4, lx + 8, ey + 2], fill=pu, width=2)
        d.line([rx - 6, ey + 2, rx, ey - 3, rx + 6, ey + 2], fill=pu, width=2)
    elif state == "dead":
        for x in [lx, rx]:
            sz = 5
            d.line([x - sz, ey - sz, x + sz, ey + sz], fill=pu, width=2)
            d.line([x - sz, ey + sz, x + sz, ey - sz], fill=pu, width=2)
    elif state == "rolleye":
        d.ellipse([lx - 9, ey - 10, lx + 9, ey + 8], fill=ew, outline=cfg["outline"])
        d.ellipse([lx - 4, ey - 8, lx + 4, ey - 2], fill=pu)  # pupil up
        d.ellipse([rx - 6, ey - 7, rx + 6, ey + 5], fill=ew, outline=cfg["outline"])
        d.ellipse([rx - 3, ey - 6, rx + 1, ey - 1], fill=pu)
    elif state == "cry":
        d.ellipse([lx - 9, ey - 10, lx + 9, ey + 8], fill=ew, outline=cfg["outline"])
        d.ellipse([lx - 4, ey - 2, lx + 4, ey + 4], fill=pu)  # pupil down
        d.ellipse([rx - 6, ey - 7, rx + 6, ey + 5], fill=ew, outline=cfg["outline"])
        d.ellipse([rx - 3, ey - 1, rx + 3, ey + 3], fill=pu)
        # tears
        d.ellipse([lx + 9, ey + 2, lx + 13, ey + 10], fill=(100, 180, 255))
        d.ellipse([rx + 6, ey + 1, rx + 10, ey + 8], fill=(100, 180, 255))
    elif state == "heart":
        for x, sz in [(lx, 8), (rx, 6)]:
            d.text((x - sz // 2, ey - sz // 2), "♥", fill=(255, 50, 80))
    elif state == "star":
        for x, sz in [(lx, 9), (rx, 7)]:
            d.ellipse([x - sz, ey - sz, x + sz, ey + sz - 2], fill=ew, outline=cfg["outline"])
            d.text((x - 4, ey - 5), "★", fill=(255, 200, 50))

def jagged_mouth(d, cx, cy, r, cfg, style="grin", width_f=0.6):
    """The signature jagged-tooth grin."""
    mc, tc, tg = cfg["mouth"], cfg["tooth"], cfg["tongue"]
    mw = int(r * width_f)
    my = cy + int(r * 0.22)
    mh = int(r * 0.2)

    if style == "grin":
        # Wide grin with teeth
        d.arc([cx - mw, my - mh, cx + mw, my + mh + 5], 0, 180, fill=mc, width=2)
        d.pieslice([cx - mw, my - mh // 2, cx + mw, my + mh + 2], 0, 180, fill=mc)
        # Jagged teeth
        tw = mw * 2 // 5
        for i in range(5):
            tx = cx - mw + tw * i + tw // 2
            d.polygon([(tx - 3, my), (tx, my + 6), (tx + 3, my)], fill=tc)
    elif style == "tongue":
        d.pieslice([cx - mw, my - mh // 2, cx + mw, my + mh + 2], 0, 180, fill=mc)
        tw = mw * 2 // 5
        for i in range(5):
            tx = cx - mw + tw * i + tw // 2
            d.polygon([(tx - 3, my), (tx, my + 5), (tx + 3, my)], fill=tc)
        # tongue sticking out
        d.ellipse([cx - 5, my + mh - 2, cx + 5, my + mh + 10], fill=tg)
    elif style == "evil":
        d.pieslice([cx - mw, my - mh, cx + mw, my + mh + 8], 0, 180, fill=mc)
        for i in range(7):
            tx = cx - mw + (mw * 2 // 7) * i + mw // 7
            d.polygon([(tx - 2, my - 1), (tx, my + 5), (tx + 2, my - 1)], fill=tc)
    elif style == "sad":
        d.arc([cx - mw // 2, my, cx + mw // 2, my + mh], 180, 360, fill=mc, width=2)
    elif style == "scream":
        d.ellipse([cx - mw // 2, my - 3, cx + mw // 2, my + mh + 5], fill=mc)
        d.polygon([(cx - 4, my - 2), (cx, my + 3), (cx + 4, my - 2)], fill=tc)
        d.polygon([(cx - 4, my + mh + 1), (cx, my + mh - 4), (cx + 4, my + mh + 1)], fill=tc)
    elif style == "smug":
        d.arc([cx - mw + 5, my - mh // 2, cx + mw - 5, my + mh // 2], 0, 180, fill=mc, width=2)
        d.polygon([(cx + mw - 10, my), (cx + mw - 3, my - 4), (cx + mw - 3, my + 4)], fill=tc)
    elif style == "flat":
        d.line([cx - mw // 2, my + 2, cx + mw // 2, my + 2], fill=mc, width=2)

def stubby_limbs(d, cx, cy, r, color, outline, anim_t=0, style="stand"):
    """Tiny arms and legs."""
    # Arms
    aw = int(r * 0.15)
    if style == "flail":
        la = math.sin(anim_t * math.pi * 4) * 25
        ra = math.cos(anim_t * math.pi * 4) * 25
    elif style == "up":
        la, ra = -40, -40
    elif style == "hug":
        la, ra = -60, -60
    else:
        la, ra = 20, 20

    for side, angle in [(-1, la), (1, ra)]:
        ax = cx + side * int(r * 0.9)
        ay = cy + int(r * 0.1)
        rad = math.radians(angle * side)
        ex = ax + int(math.cos(rad) * 12 * side)
        ey = ay + int(math.sin(rad) * 12)
        d.ellipse([ex - aw, ey - aw, ex + aw, ey + aw], fill=color, outline=outline)

    # Legs
    lw = int(r * 0.18)
    fy = cy + r - 2
    spread = int(math.sin(anim_t * math.pi * 2) * 4) if style == "walk" else 0
    for side in [-1, 1]:
        fx = cx + side * int(r * 0.3) + spread * side
        d.ellipse([fx - lw, fy, fx + lw, fy + lw + 2], fill=color, outline=outline)

def make_frame(cfg, anim, fi, nf):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = int(SIZE * cfg["scale"] * 0.42)
    cx, cy = SIZE // 2, SIZE // 2 + 5
    t = fi / max(nf - 1, 1)
    oc = cfg["outline"]

    if anim == "idle":
        b = int(math.sin(t * math.pi * 2) * 3)
        stubby_limbs(d, cx, cy + b, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + b, r, cfg["body"], oc)
        belly_patch(d, cx, cy + b + 3, r, cfg["belly"])
        horns(d, cx, cy + b, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + b, r, cfg)
        jagged_mouth(d, cx, cy + b, r, cfg, "grin")

    elif anim == "idle_blink":
        b = int(math.sin(t * math.pi * 2) * 2)
        stubby_limbs(d, cx, cy + b, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + b, r, cfg["body"], oc)
        belly_patch(d, cx, cy + b + 3, r, cfg["belly"])
        horns(d, cx, cy + b, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + b, r, cfg, "evil" if fi == 3 else "normal")
        jagged_mouth(d, cx, cy + b, r, cfg, "grin")

    elif anim == "walk":
        h = int(abs(math.sin(t * math.pi * 2)) * 5)
        lean = int(math.sin(t * math.pi * 2) * 4)
        stubby_limbs(d, cx + lean, cy - h, r, cfg["body"], oc, t, "walk")
        blob_body(d, cx + lean, cy - h, r, cfg["body"], oc, lean=lean // 2)
        belly_patch(d, cx + lean, cy - h + 3, r, cfg["belly"])
        horns(d, cx + lean, cy - h, r, cfg["horn"], oc, lean // 2)
        gremlin_eyes(d, cx + lean, cy - h, r, cfg, lean=lean // 2)
        jagged_mouth(d, cx + lean, cy - h, r, cfg, "tongue")

    elif anim == "sleep":
        stubby_limbs(d, cx, cy + 5, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + 5, r, cfg["body"], oc, squash=0.85)
        belly_patch(d, cx, cy + 7, r, cfg["belly"])
        horns(d, cx, cy + 5, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + 5, r, cfg, "evil")
        jagged_mouth(d, cx, cy + 5, r, cfg, "flat")
        x = cx + int(r * 0.6); y = cy - int(r * 0.3) - fi * 3
        for i in range(min(fi + 1, 3)):
            d.text((x + i * 7, y + i * 10), "z", fill=(150, 150, 180))
        # snot bubble
        br = 3 + int(math.sin(t * math.pi * 2) * 2)
        d.ellipse([cx + int(r * 0.4), cy + 5 + int(r * 0.15), cx + int(r * 0.4) + br * 2, cy + 5 + int(r * 0.15) + br * 2],
                  fill=(200, 220, 255, 150), outline=(180, 200, 240))

    elif anim == "sit":
        stubby_limbs(d, cx, cy + 6, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + 6, r, cfg["body"], oc, squash=0.8)
        belly_patch(d, cx, cy + 8, r, cfg["belly"])
        horns(d, cx, cy + 6, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + 6, r, cfg, "rolleye")
        jagged_mouth(d, cx, cy + 6, r, cfg, "smug")

    elif anim == "happy":
        b = int(abs(math.sin(t * math.pi * 4)) * 7)
        stubby_limbs(d, cx, cy - b, r, cfg["body"], oc, t, "flail")
        blob_body(d, cx, cy - b, r, cfg["body"], oc)
        belly_patch(d, cx, cy - b + 3, r, cfg["belly"])
        horns(d, cx, cy - b, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy - b, r, cfg, "evil")
        jagged_mouth(d, cx, cy - b, r, cfg, "evil")

    elif anim == "sad":
        dr = 4
        stubby_limbs(d, cx, cy + dr, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + dr, r, cfg["body"], oc, squash=0.92)
        belly_patch(d, cx, cy + dr + 3, r, cfg["belly"])
        horns(d, cx, cy + dr, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + dr, r, cfg, "cry")
        jagged_mouth(d, cx, cy + dr, r, cfg, "sad")

    elif anim == "angry":
        s = int(math.sin(t * math.pi * 8) * 3)
        stubby_limbs(d, cx + s, cy, r, cfg["body"], oc, t, "flail")
        blob_body(d, cx + s, cy, r, cfg["body"], oc)
        belly_patch(d, cx + s, cy + 3, r, cfg["belly"])
        horns(d, cx + s, cy, r, cfg["horn"], oc, s)
        gremlin_eyes(d, cx + s, cy, r, cfg, "normal")
        jagged_mouth(d, cx + s, cy, r, cfg, "evil")
        if fi % 2 == 0:
            d.text((cx + s + r, cy - r + 5), "💢", fill=(255, 50, 50))

    elif anim == "surprised":
        sc = 1.0 + 0.08 * abs(math.sin(t * math.pi * 2))
        sr = int(r * sc)
        stubby_limbs(d, cx, cy - 3, sr, cfg["body"], oc, t, "up")
        blob_body(d, cx, cy - 3, sr, cfg["body"], oc)
        belly_patch(d, cx, cy, sr, cfg["belly"])
        horns(d, cx, cy - 3, sr, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy - 3, sr, cfg, "normal")
        jagged_mouth(d, cx, cy - 3, sr, cfg, "scream")
        d.text((cx + sr, cy - sr - 5), "!", fill=(255, 80, 80))

    elif anim == "shy":
        stubby_limbs(d, cx, cy + 2, r, cfg["body"], oc, t, "hug")
        blob_body(d, cx, cy + 2, r, cfg["body"], oc, squash=0.93)
        belly_patch(d, cx, cy + 4, r, cfg["belly"])
        horns(d, cx, cy + 2, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + 2, r, cfg, "rolleye")
        cheeks(d, cx, cy + 2, r, cfg["cheek"])
        jagged_mouth(d, cx, cy + 2, r, cfg, "flat")

    elif anim == "excited":
        a = t * math.pi * 4; ox = int(math.cos(a) * 6); oy = int(math.sin(a) * 4) - 3
        stubby_limbs(d, cx + ox, cy + oy, r, cfg["body"], oc, t, "flail")
        blob_body(d, cx + ox, cy + oy, r, cfg["body"], oc)
        belly_patch(d, cx + ox, cy + oy + 3, r, cfg["belly"])
        horns(d, cx + ox, cy + oy, r, cfg["horn"], oc, ox // 2)
        gremlin_eyes(d, cx + ox, cy + oy, r, cfg, "star")
        jagged_mouth(d, cx + ox, cy + oy, r, cfg, "evil")

    elif anim == "love":
        b = int(math.sin(t * math.pi * 2) * 3)
        stubby_limbs(d, cx, cy + b, r, cfg["body"], oc, t, "hug")
        blob_body(d, cx, cy + b, r, cfg["body"], oc)
        belly_patch(d, cx, cy + b + 3, r, cfg["belly"])
        horns(d, cx, cy + b, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + b, r, cfg, "heart")
        jagged_mouth(d, cx, cy + b, r, cfg, "tongue")
        for i in range(min(fi + 1, 3)):
            d.text((cx + random.randint(-r, r), cy + b - r - 5 + i * 8), "♥", fill=(255, 80, 120))

    elif anim == "think":
        stubby_limbs(d, cx + 3, cy, r, cfg["body"], oc, t)
        blob_body(d, cx + 3, cy, r, cfg["body"], oc, lean=3)
        belly_patch(d, cx + 3, cy + 3, r, cfg["belly"])
        horns(d, cx + 3, cy, r, cfg["horn"], oc)
        gremlin_eyes(d, cx + 3, cy, r, cfg, "rolleye")
        jagged_mouth(d, cx + 3, cy, r, cfg, "flat")
        d.text((cx + r + 2, cy - r - 5), "?", fill=(100, 150, 255))

    elif anim == "smug":
        stubby_limbs(d, cx, cy, r, cfg["body"], oc, t)
        blob_body(d, cx, cy, r, cfg["body"], oc)
        belly_patch(d, cx, cy + 3, r, cfg["belly"])
        horns(d, cx, cy, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy, r, cfg, "evil")
        jagged_mouth(d, cx, cy, r, cfg, "smug")
        if fi % 2 == 0:
            d.text((cx + r - 2, cy - r + 2), "✧", fill=(255, 220, 50))

    else:
        # Fallback: use grin idle for any undefined anim
        b = int(math.sin(t * math.pi * 2) * 2)
        stubby_limbs(d, cx, cy + b, r, cfg["body"], oc, t)
        blob_body(d, cx, cy + b, r, cfg["body"], oc)
        belly_patch(d, cx, cy + b + 3, r, cfg["belly"])
        horns(d, cx, cy + b, r, cfg["horn"], oc)
        gremlin_eyes(d, cx, cy + b, r, cfg)
        jagged_mouth(d, cx, cy + b, r, cfg, "grin" if fi % 2 == 0 else "tongue")

    return img

def cheeks(d, cx, cy, r, color):
    cr = max(int(r * 0.12), 2)
    dist = int(r * 0.5)
    cy2 = cy + int(r * 0.12)
    d.ellipse([cx - dist - cr, cy2 - cr, cx - dist + cr, cy2 + cr], fill=color)
    d.ellipse([cx + dist - cr, cy2 - cr, cx + dist + cr, cy2 + cr], fill=color)

ALL = [
    "idle", "idle_blink", "sit", "walk", "sleep",
    "happy", "sad", "angry", "surprised", "shy", "excited", "love", "think", "smug",
    "shake_dizzy", "pet_head", "poke_react", "eat", "play_ball", "stretch",
    "wave", "hug", "refuse",
    "umbrella", "sunglasses", "dance", "night_glow", "exercise",
    "charge_eat", "low_battery",
    "evolve", "sneeze", "trip", "dream", "talk", "meditate"
]

def gen():
    base = "F:/pet/app/src/main/assets/animations"
    nf = 8; dur = 180
    for sn, sc in STAGES.items():
        d2 = os.path.join(base, sn)
        os.makedirs(d2, exist_ok=True)
        for anim in ALL:
            frames = [make_frame(sc, anim, i, nf) for i in range(nf)]
            rgba = []
            for f in frames:
                bg = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
                bg.paste(f, (0, 0), f)
                rgba.append(bg)
            out = os.path.join(d2, f"{anim}.gif")
            rgba[0].save(out, save_all=True, append_images=rgba[1:],
                         duration=dur, loop=0, disposal=2, transparency=0)
        print(f"  {sn}: {len(ALL)} gremlin animations")

if __name__ == "__main__":
    gen()
    print("Done! Gremlin pet generated.")
