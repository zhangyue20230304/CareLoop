"""Generate separated part PNGs for the Little Reaper Live2D model."""
import json, os
from PIL import Image, ImageDraw

SIZE = 256
OUT = "F:/pet/app/src/main/assets/models/reaper"

def make_body():
    img = Image.new("RGBA", (120, 160), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.polygon([(20,0),(0,160),(120,160),(100,0)], fill=(35,35,45))
    d.polygon([(25,5),(5,155),(115,155),(95,5)], fill=(45,45,55))
    return img

def make_head():
    img = Image.new("RGBA", (100, 110), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.ellipse([5,20,95,100], fill=(35,35,45))
    pts = [(25,30),(50,0),(75,30)]
    d.polygon(pts, fill=(35,35,45))
    d.ellipse([20,35,80,90], fill=(255,210,200))
    cr = 8
    d.ellipse([22,65,22+cr*2,65+cr*2], fill=(255,150,160))
    d.ellipse([80-cr*2,65,80,65+cr*2], fill=(255,150,160))
    return img

def make_eye(side="left"):
    img = Image.new("RGBA", (24, 24), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.text((4,2), "♥", fill=(255,80,120))
    return img

def make_mouth():
    img = Image.new("RGBA", (30, 20), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.arc([2,2,28,18], 0, 180, fill=(80,50,60), width=2)
    return img

def make_scythe():
    img = Image.new("RGBA", (40, 80), (0,0,0,0))
    d = ImageDraw.Draw(img)
    d.line([20,80,20,10], fill=(100,80,60), width=3)
    d.arc([5,0,35,25], 180, 300, fill=(180,180,180), width=2)
    return img

def make_flower():
    img = Image.new("RGBA", (30, 30), (0,0,0,0))
    d = ImageDraw.Draw(img)
    import math
    for i in range(5):
        a = math.radians(i * 72 - 90)
        px = 15 + int(math.cos(a)*10)
        py = 15 + int(math.sin(a)*10)
        d.ellipse([px-4,py-4,px+4,py+4], fill=(255,200,100))
    d.ellipse([11,11,19,19], fill=(255,100,150))
    return img

def gen():
    os.makedirs(OUT, exist_ok=True)

    parts = {
        "body.png": make_body(),
        "head.png": make_head(),
        "eye_left.png": make_eye("left"),
        "eye_right.png": make_eye("right"),
        "mouth.png": make_mouth(),
        "scythe.png": make_scythe(),
        "flower.png": make_flower(),
    }
    for name, img in parts.items():
        img.save(os.path.join(OUT, name))
        print(f"  {name}: {img.size}")

    model = {
        "name": "little_reaper",
        "canvasSize": [256, 256],
        "parts": [
            {"id":"scythe","image":"scythe.png","anchor":[200,100],"zIndex":0,
             "bindings":[{"param":"breath","property":"rotate","range":[-2,2]}]},
            {"id":"body","image":"body.png","anchor":[128,185],"zIndex":1,
             "bindings":[
                 {"param":"breath","property":"scale_y","range":[0.97,1.03]},
                 {"param":"energy","property":"scale_y","range":[0.9,1.0]}
             ]},
            {"id":"head","image":"head.png","anchor":[128,95],"parent":"body","zIndex":2,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-12,12]},
                 {"param":"head_z","property":"translate_x","range":[-8,8]},
                 {"param":"breath","property":"translate_y","range":[-2,2]}
             ]},
            {"id":"eye_left","image":"eye_left.png","anchor":[112,85],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"eye_l","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"rotate","range":[0,-15]}
             ]},
            {"id":"eye_right","image":"eye_right.png","anchor":[148,85],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"eye_r","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"rotate","range":[0,15]}
             ]},
            {"id":"mouth","image":"mouth.png","anchor":[128,105],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"smile","property":"scale_x","range":[0.8,1.4]},
                 {"param":"smile","property":"scale_y","range":[0.5,1.3]}
             ]},
            {"id":"flower","image":"flower.png","anchor":[128,30],"parent":"head","zIndex":4,
             "bindings":[
                 {"param":"emotion","property":"opacity","range":[0.0,1.0]},
                 {"param":"breath","property":"rotate","range":[-5,5]}
             ]}
        ],
        "parameters": {
            "breath":  {"default":0.0, "min":-1, "max":1},
            "smile":   {"default":0.0, "min":0, "max":1},
            "head_y":  {"default":0.0, "min":-1, "max":1},
            "head_z":  {"default":0.0, "min":-1, "max":1},
            "eye_l":   {"default":1.0, "min":0, "max":1},
            "eye_r":   {"default":1.0, "min":0, "max":1},
            "emotion": {"default":0.5, "min":0, "max":1},
            "energy":  {"default":1.0, "min":0, "max":1}
        }
    }
    with open(os.path.join(OUT, "model.json"), "w", encoding="utf-8") as f:
        json.dump(model, f, indent=2, ensure_ascii=False)
    print("  model.json written")

if __name__ == "__main__":
    gen()
    print("Done!")
