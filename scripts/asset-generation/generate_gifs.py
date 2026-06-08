"""Generate cute pixel-art pet GIF animations for all growth stages."""
import math
import os
from PIL import Image, ImageDraw

SIZE = 120
ANIMATIONS = ["idle", "walk", "sleep", "happy", "sad", "angry", "surprised", "eat", "talk"]
STAGES = {
    "baby":  {"color": (255, 182, 213), "eye_color": (60, 60, 60), "body_scale": 0.55, "cheek": (255, 140, 180)},
    "child": {"color": (255, 160, 200), "eye_color": (50, 50, 50), "body_scale": 0.65, "cheek": (255, 120, 170)},
    "teen":  {"color": (240, 140, 190), "eye_color": (40, 40, 40), "body_scale": 0.75, "cheek": (240, 110, 160)},
    "adult": {"color": (220, 120, 180), "eye_color": (30, 30, 30), "body_scale": 0.85, "cheek": (220, 100, 150)},
}

def draw_body(draw, cx, cy, r, color, squash=1.0):
    rx = r
    ry = int(r * squash)
    draw.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=color)

def draw_eyes(draw, cx, cy, r, eye_color, state="open", offset_x=0, offset_y=0):
    eye_dist = int(r * 0.35)
    eye_r = max(int(r * 0.12), 2)
    lx = cx - eye_dist + offset_x
    rx = cx + eye_dist + offset_x
    ey = cy - int(r * 0.15) + offset_y
    if state == "closed":
        draw.line([lx - eye_r, ey, lx + eye_r, ey], fill=eye_color, width=2)
        draw.line([rx - eye_r, ey, rx + eye_r, ey], fill=eye_color, width=2)
    elif state == "wide":
        draw.ellipse([lx - eye_r - 1, ey - eye_r - 1, lx + eye_r + 1, ey + eye_r + 1], fill=eye_color)
        draw.ellipse([rx - eye_r - 1, ey - eye_r - 1, rx + eye_r + 1, ey + eye_r + 1], fill=eye_color)
        # highlight
        hl = max(eye_r // 2, 1)
        draw.ellipse([lx - hl + 1, ey - hl, lx + 1, ey], fill=(255, 255, 255))
        draw.ellipse([rx - hl + 1, ey - hl, rx + 1, ey], fill=(255, 255, 255))
    else:
        draw.ellipse([lx - eye_r, ey - eye_r, lx + eye_r, ey + eye_r], fill=eye_color)
        draw.ellipse([rx - eye_r, ey - eye_r, rx + eye_r, ey + eye_r], fill=eye_color)
        hl = max(eye_r // 2, 1)
        draw.ellipse([lx - hl + 1, ey - hl, lx + 1, ey], fill=(255, 255, 255))
        draw.ellipse([rx - hl + 1, ey - hl, rx + 1, ey], fill=(255, 255, 255))

def draw_cheeks(draw, cx, cy, r, cheek_color):
    cheek_r = max(int(r * 0.13), 2)
    dist = int(r * 0.55)
    cy_cheek = cy + int(r * 0.1)
    draw.ellipse([cx - dist - cheek_r, cy_cheek - cheek_r, cx - dist + cheek_r, cy_cheek + cheek_r], fill=cheek_color)
    draw.ellipse([cx + dist - cheek_r, cy_cheek - cheek_r, cx + dist + cheek_r, cy_cheek + cheek_r], fill=cheek_color)

def draw_mouth(draw, cx, cy, r, style="smile"):
    my = cy + int(r * 0.2)
    w = int(r * 0.2)
    if style == "smile":
        draw.arc([cx - w, my - w // 2, cx + w, my + w], 0, 180, fill=(200, 80, 120), width=2)
    elif style == "open":
        draw.ellipse([cx - w // 2, my - w // 3, cx + w // 2, my + w // 2], fill=(200, 80, 120))
    elif style == "sad":
        draw.arc([cx - w, my, cx + w, my + w], 180, 360, fill=(200, 80, 120), width=2)
    elif style == "flat":
        draw.line([cx - w // 2, my, cx + w // 2, my], fill=(200, 80, 120), width=2)
    elif style == "zigzag":
        draw.line([cx - w, my, cx - w // 3, my - 3, cx + w // 3, my + 3, cx + w, my], fill=(200, 80, 120), width=2)
    elif style == "o":
        or_ = max(w // 3, 2)
        draw.ellipse([cx - or_, my - or_, cx + or_, my + or_], fill=(200, 80, 120))

def draw_zzz(draw, cx, cy, r, frame):
    x = cx + int(r * 0.5)
    y = cy - int(r * 0.5) - frame * 3
    for i in range(min(frame + 1, 3)):
        sz = 4 + i * 2
        tx = x + i * 6
        ty = y + i * 10
        draw.text((tx, ty), "z", fill=(150, 150, 220))

def draw_feet(draw, cx, cy, r, color, offset=0):
    foot_w = max(int(r * 0.2), 3)
    foot_h = max(int(r * 0.1), 2)
    fy = cy + r - foot_h // 2
    draw.ellipse([cx - int(r * 0.3) - foot_w // 2 + offset, fy, cx - int(r * 0.3) + foot_w // 2 + offset, fy + foot_h], fill=color)
    draw.ellipse([cx + int(r * 0.3) - foot_w // 2 - offset, fy, cx + int(r * 0.3) + foot_w // 2 - offset, fy + foot_h], fill=color)

def make_frame(stage_cfg, anim, frame_idx, n_frames):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    color = stage_cfg["color"]
    eye_color = stage_cfg["eye_color"]
    cheek = stage_cfg["cheek"]
    r = int(SIZE * stage_cfg["body_scale"] * 0.45)

    cx = SIZE // 2
    cy = SIZE // 2 + 5
    t = frame_idx / max(n_frames - 1, 1)

    bounce = 0
    squash = 1.0
    offset_x = 0
    eye_state = "open"
    mouth = "smile"

    darker = tuple(max(c - 30, 0) for c in color)

    if anim == "idle":
        bounce = int(math.sin(t * math.pi * 2) * 3)
        draw_feet(draw, cx, cy + bounce, r, darker)
        draw_body(draw, cx, cy + bounce, r, color)
        draw_cheeks(draw, cx, cy + bounce, r, cheek)
        draw_eyes(draw, cx, cy + bounce, r, eye_color)
        draw_mouth(draw, cx, cy + bounce, r, "smile")

    elif anim == "walk":
        hop = int(abs(math.sin(t * math.pi * 2)) * 5)
        lean = int(math.sin(t * math.pi * 2) * 3)
        foot_off = int(math.sin(t * math.pi * 2) * 4)
        draw_feet(draw, cx + lean, cy - hop, r, darker, foot_off)
        draw_body(draw, cx + lean, cy - hop, r, color)
        draw_cheeks(draw, cx + lean, cy - hop, r, cheek)
        draw_eyes(draw, cx + lean, cy - hop, r, eye_color)
        draw_mouth(draw, cx + lean, cy - hop, r, "smile")

    elif anim == "sleep":
        draw_feet(draw, cx, cy + 3, r, darker)
        draw_body(draw, cx, cy + 3, r, color, squash=0.9)
        draw_cheeks(draw, cx, cy + 3, r, cheek)
        draw_eyes(draw, cx, cy + 3, r, eye_color, state="closed")
        draw_mouth(draw, cx, cy + 3, r, "flat")
        draw_zzz(draw, cx, cy, r, frame_idx % 4)

    elif anim == "happy":
        bounce = int(abs(math.sin(t * math.pi * 4)) * 6)
        draw_feet(draw, cx, cy - bounce, r, darker)
        draw_body(draw, cx, cy - bounce, r, color)
        draw_cheeks(draw, cx, cy - bounce, r, cheek)
        draw_eyes(draw, cx, cy - bounce, r, eye_color, state="wide" if frame_idx % 2 == 0 else "open")
        draw_mouth(draw, cx, cy - bounce, r, "open")
        # sparkles
        if frame_idx % 2 == 0:
            for sx, sy in [(-r, -r + 5), (r - 5, -r + 10)]:
                draw.line([cx + sx, cy - bounce + sy - 3, cx + sx, cy - bounce + sy + 3], fill=(255, 230, 100), width=1)
                draw.line([cx + sx - 3, cy - bounce + sy, cx + sx + 3, cy - bounce + sy], fill=(255, 230, 100), width=1)

    elif anim == "sad":
        droop = int(math.sin(t * math.pi * 2) * 2) + 3
        draw_feet(draw, cx, cy + droop, r, darker)
        draw_body(draw, cx, cy + droop, r, color, squash=0.95)
        draw_cheeks(draw, cx, cy + droop, r, cheek)
        draw_eyes(draw, cx, cy + droop, r, eye_color)
        draw_mouth(draw, cx, cy + droop, r, "sad")
        # tear
        if frame_idx % 3 != 0:
            tear_y = cy + droop - int(r * 0.05) + (frame_idx % 4) * 3
            draw.ellipse([cx - int(r * 0.35) - 2, tear_y, cx - int(r * 0.35) + 2, tear_y + 4], fill=(100, 180, 255))

    elif anim == "angry":
        shake = int(math.sin(t * math.pi * 8) * 2)
        draw_feet(draw, cx + shake, cy, r, darker)
        draw_body(draw, cx + shake, cy, r, color)
        # angry blush
        angry_cheek = (255, 100, 100)
        draw_cheeks(draw, cx + shake, cy, r, angry_cheek)
        draw_eyes(draw, cx + shake, cy, r, eye_color)
        # angry eyebrows
        ed = int(r * 0.35)
        ey_brow = cy - int(r * 0.3)
        draw.line([cx + shake - ed - 4, ey_brow - 3, cx + shake - ed + 6, ey_brow + 2], fill=eye_color, width=2)
        draw.line([cx + shake + ed + 4, ey_brow - 3, cx + shake + ed - 6, ey_brow + 2], fill=eye_color, width=2)
        draw_mouth(draw, cx + shake, cy, r, "zigzag")
        # steam
        if frame_idx % 2 == 0:
            draw.text((cx + shake + r - 5, cy - r), "~", fill=(200, 100, 100))

    elif anim == "surprised":
        scale = 1.0 + 0.05 * abs(math.sin(t * math.pi * 2))
        sr = int(r * scale)
        draw_feet(draw, cx, cy - 3, sr, darker)
        draw_body(draw, cx, cy - 3, sr, color)
        draw_cheeks(draw, cx, cy - 3, sr, cheek)
        draw_eyes(draw, cx, cy - 3, sr, eye_color, state="wide")
        draw_mouth(draw, cx, cy - 3, sr, "o")
        # exclamation
        draw.text((cx + sr - 2, cy - sr - 5), "!", fill=(255, 100, 100))

    elif anim == "eat":
        chomp = frame_idx % 4
        squash = 0.95 if chomp < 2 else 1.05
        draw_feet(draw, cx, cy, r, darker)
        draw_body(draw, cx, cy, r, color, squash=squash)
        draw_cheeks(draw, cx, cy, r, cheek)
        draw_eyes(draw, cx, cy, r, eye_color, state="closed" if chomp >= 2 else "open")
        draw_mouth(draw, cx, cy, r, "open" if chomp < 2 else "smile")
        # food
        fw = max(int(r * 0.15), 3)
        fx = cx + int(r * 0.5)
        fy = cy + int(r * 0.15) - (3 if chomp < 2 else 0)
        draw.ellipse([fx - fw, fy - fw, fx + fw, fy + fw], fill=(255, 200, 100))

    elif anim == "talk":
        bounce = int(math.sin(t * math.pi * 3) * 2)
        draw_feet(draw, cx, cy + bounce, r, darker)
        draw_body(draw, cx, cy + bounce, r, color)
        draw_cheeks(draw, cx, cy + bounce, r, cheek)
        draw_eyes(draw, cx, cy + bounce, r, eye_color)
        mouth_state = "open" if frame_idx % 3 != 0 else "smile"
        draw_mouth(draw, cx, cy + bounce, r, mouth_state)
        # speech marks
        if frame_idx % 2 == 0:
            draw.text((cx + r - 2, cy + bounce - r - 2), "...", fill=(180, 180, 180))

    return img

def generate_all():
    base = "F:/pet/app/src/main/assets/animations"
    n_frames = 6
    duration = 200  # ms per frame

    for stage_name, stage_cfg in STAGES.items():
        stage_dir = os.path.join(base, stage_name)
        os.makedirs(stage_dir, exist_ok=True)

        for anim in ANIMATIONS:
            frames = [make_frame(stage_cfg, anim, i, n_frames) for i in range(n_frames)]
            out_path = os.path.join(stage_dir, f"{anim}.gif")

            # Convert RGBA to RGBA palette for GIF
            rgba_frames = []
            for f in frames:
                # Create white background
                bg = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
                bg.paste(f, (0, 0), f)
                rgba_frames.append(bg)

            rgba_frames[0].save(
                out_path,
                save_all=True,
                append_images=rgba_frames[1:],
                duration=duration,
                loop=0,
                disposal=2,
                transparency=0
            )
            print(f"  {stage_name}/{anim}.gif")

if __name__ == "__main__":
    generate_all()
    print("Done!")
