"""Generate clean separated-part Live2D-Lite models for 3 characters.
Each part is independently drawn (not atlas-cropped), guaranteeing correct rendering."""
import json, math, os
from PIL import Image, ImageDraw

MODELS_BASE = "F:/pet/app/src/main/assets/models"

def draw_pio():
    """Pio: cute chibi girl with pink hair ribbon"""
    out = os.path.join(MODELS_BASE, "pio"); os.makedirs(out, exist_ok=True)

    # Body (dress)
    img = Image.new("RGBA",(100,120),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.polygon([(20,0),(0,120),(100,120),(80,0)], fill=(140,180,230))  # blue dress
    d.polygon([(25,5),(8,115),(92,115),(75,5)], fill=(160,200,245))
    img.save(f"{out}/body.png")

    # Head (round face)
    img = Image.new("RGBA",(90,90),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.ellipse([5,5,85,85], fill=(255,225,210), outline=(220,180,160))
    # cheeks
    d.ellipse([10,50,28,65], fill=(255,180,180))
    d.ellipse([62,50,80,65], fill=(255,180,180))
    img.save(f"{out}/head.png")

    # Hair
    img = Image.new("RGBA",(110,70),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.ellipse([5,10,105,65], fill=(100,70,50))
    d.ellipse([10,15,100,60], fill=(120,85,60))
    # ribbon
    d.polygon([(70,5),(85,0),(80,15)], fill=(255,100,130))
    d.polygon([(80,0),(95,5),(80,15)], fill=(255,80,110))
    img.save(f"{out}/hair.png")

    # Eyes
    for side, name in [("left","eye_left"),("right","eye_right")]:
        img = Image.new("RGBA",(24,20),(0,0,0,0)); d=ImageDraw.Draw(img)
        d.ellipse([2,2,22,18], fill=(255,255,255), outline=(80,80,80))
        d.ellipse([7,5,19,16], fill=(80,140,80))  # green iris
        d.ellipse([10,7,16,13], fill=(30,30,30))   # pupil
        d.ellipse([12,6,15,9], fill=(255,255,255))  # highlight
        img.save(f"{out}/{name}.png")

    # Mouth
    img = Image.new("RGBA",(20,12),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.arc([2,2,18,10], 0, 180, fill=(200,100,100), width=2)
    img.save(f"{out}/mouth.png")

    write_model_json(out, "Pio")
    print("  pio: done")

def draw_bilibili22():
    """Bilibili 22: mascot with cat ears and blue theme"""
    out = os.path.join(MODELS_BASE, "bilibili22"); os.makedirs(out, exist_ok=True)

    # Body
    img = Image.new("RGBA",(90,110),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.rounded_rectangle([5,0,85,110], radius=15, fill=(100,180,255))
    d.rounded_rectangle([15,10,75,100], radius=10, fill=(130,200,255))
    img.save(f"{out}/body.png")

    # Head
    img = Image.new("RGBA",(80,80),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.ellipse([4,8,76,76], fill=(255,230,215), outline=(200,170,150))
    d.ellipse([8,48,22,60], fill=(255,180,180))
    d.ellipse([58,48,72,60], fill=(255,180,180))
    img.save(f"{out}/head.png")

    # Cat ears (accessory)
    img = Image.new("RGBA",(80,40),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.polygon([(5,40),(20,2),(35,40)], fill=(100,180,255))
    d.polygon([(10,38),(20,8),(30,38)], fill=(255,200,210))
    d.polygon([(45,40),(60,2),(75,40)], fill=(100,180,255))
    d.polygon([(50,38),(60,8),(70,38)], fill=(255,200,210))
    img.save(f"{out}/accessory.png")

    # Eyes
    for name in ["eye_left","eye_right"]:
        img = Image.new("RGBA",(22,20),(0,0,0,0)); d=ImageDraw.Draw(img)
        d.ellipse([1,1,21,19], fill=(255,255,255), outline=(60,60,60))
        d.ellipse([5,4,18,16], fill=(60,130,220))
        d.ellipse([8,6,15,13], fill=(30,30,30))
        d.ellipse([10,5,13,8], fill=(255,255,255))
        img.save(f"{out}/{name}.png")

    # Mouth
    img = Image.new("RGBA",(16,10),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.arc([1,1,15,9], 0, 180, fill=(200,100,110), width=2)
    img.save(f"{out}/mouth.png")

    write_model_json(out, "Bilibili 22", has_hair=False, has_accessory=True)
    print("  bilibili22: done")

def draw_shizuku():
    """Shizuku: classic dark-hair school girl"""
    out = os.path.join(MODELS_BASE, "shizuku"); os.makedirs(out, exist_ok=True)

    # Body (school uniform)
    img = Image.new("RGBA",(90,120),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.polygon([(20,0),(5,120),(85,120),(70,0)], fill=(60,60,80))
    d.polygon([(30,0),(35,40),(55,40),(60,0)], fill=(255,255,255)) # collar
    d.polygon([(38,40),(45,55),(52,40)], fill=(200,50,60)) # ribbon
    img.save(f"{out}/body.png")

    # Head
    img = Image.new("RGBA",(80,80),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.ellipse([5,8,75,75], fill=(255,225,210), outline=(210,180,160))
    d.ellipse([8,48,20,58], fill=(255,180,180))
    d.ellipse([60,48,72,58], fill=(255,180,180))
    img.save(f"{out}/head.png")

    # Hair
    img = Image.new("RGBA",(100,60),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.ellipse([5,8,95,55], fill=(40,35,50))
    d.ellipse([10,12,90,50], fill=(55,45,65))
    # bangs
    d.chord([15,20,45,50], 200, 340, fill=(40,35,50))
    d.chord([40,20,70,50], 200, 340, fill=(40,35,50))
    img.save(f"{out}/hair.png")

    # Eyes
    for name in ["eye_left","eye_right"]:
        img = Image.new("RGBA",(22,22),(0,0,0,0)); d=ImageDraw.Draw(img)
        d.ellipse([1,3,21,21], fill=(255,255,255), outline=(60,50,70))
        d.ellipse([4,5,18,19], fill=(130,80,160))  # purple iris
        d.ellipse([7,7,15,15], fill=(30,20,40))
        d.ellipse([9,6,13,10], fill=(255,255,255))
        img.save(f"{out}/{name}.png")

    # Mouth
    img = Image.new("RGBA",(16,10),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.arc([1,1,15,9], 0, 180, fill=(190,100,110), width=2)
    img.save(f"{out}/mouth.png")

    write_model_json(out, "Shizuku")
    print("  shizuku: done")

def write_model_json(out, name, has_hair=True, has_accessory=False):
    parts = [
        {"id":"body","image":"body.png","anchor":[128,190],"zIndex":0,
         "bindings":[{"param":"breath","property":"scale_y","range":[0.97,1.03]}]},
        {"id":"head","image":"head.png","anchor":[128,95],"parent":"body","zIndex":1,
         "bindings":[
             {"param":"head_y","property":"rotate","range":[-12,12]},
             {"param":"head_z","property":"translate_x","range":[-6,6]},
             {"param":"breath","property":"translate_y","range":[-1.5,1.5]}
         ]},
    ]
    if has_hair:
        parts.append({"id":"hair","image":"hair.png","anchor":[128,55],"parent":"head","zIndex":3,
         "bindings":[
             {"param":"head_y","property":"rotate","range":[-6,6]},
             {"param":"breath","property":"translate_y","range":[-2,2]}
         ]})
    if has_accessory:
        parts.append({"id":"accessory","image":"accessory.png","anchor":[128,48],"parent":"head","zIndex":3,
         "bindings":[
             {"param":"head_y","property":"rotate","range":[-8,8]},
             {"param":"breath","property":"translate_y","range":[-2,2]}
         ]})
    parts.extend([
        {"id":"eye_left","image":"eye_left.png","anchor":[110,88],"parent":"head","zIndex":2,
         "bindings":[
             {"param":"eye_l","property":"scale_y","range":[0.15,1.0]},
             {"param":"smile","property":"scale_y","range":[0.6,1.0]}
         ]},
        {"id":"eye_right","image":"eye_right.png","anchor":[148,88],"parent":"head","zIndex":2,
         "bindings":[
             {"param":"eye_r","property":"scale_y","range":[0.15,1.0]},
             {"param":"smile","property":"scale_y","range":[0.6,1.0]}
         ]},
        {"id":"mouth","image":"mouth.png","anchor":[128,108],"parent":"head","zIndex":2,
         "bindings":[
             {"param":"smile","property":"scale_x","range":[0.8,1.4]},
             {"param":"smile","property":"scale_y","range":[0.5,1.3]}
         ]},
    ])
    model = {
        "name": name,
        "canvasSize": [256, 256],
        "parts": parts,
        "parameters": {
            "breath":{"default":0,"min":-1,"max":1},
            "smile":{"default":0,"min":0,"max":1},
            "head_y":{"default":0,"min":-1,"max":1},
            "head_z":{"default":0,"min":-1,"max":1},
            "eye_l":{"default":1,"min":0,"max":1},
            "eye_r":{"default":1,"min":0,"max":1},
            "emotion":{"default":0.5,"min":0,"max":1},
            "energy":{"default":1,"min":0,"max":1}
        }
    }
    with open(os.path.join(out, "model.json"), "w") as f:
        json.dump(model, f, indent=2)

if __name__ == "__main__":
    draw_pio()
    draw_bilibili22()
    draw_shizuku()
    print("Done! All 3 models regenerated with clean parts.")
