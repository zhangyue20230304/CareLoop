"""Extract parts from Live2D atlas textures to create Live2D-Lite models.
These are approximate region cuts from the atlas — not pixel-perfect,
but good enough for our 120dp overlay rendering."""
import os, json
from PIL import Image

MODELS_BASE = "F:/pet/app/src/main/assets/models"

def extract_pio():
    """Pio: cute girl character from Potion Maker"""
    src = "F:/pet/app/src/main/assets/live2d_models/Pio/textures/default-costume.png"
    out = os.path.join(MODELS_BASE, "pio")
    os.makedirs(out, exist_ok=True)
    img = Image.open(src)

    # Approximate regions from the atlas (manually identified)
    parts = {
        "body.png":     img.crop((200, 400, 700, 900)),
        "head.png":     img.crop((150, 50, 650, 420)),
        "eye_left.png": img.crop((250, 150, 380, 260)),
        "eye_right.png":img.crop((420, 150, 550, 260)),
        "mouth.png":    img.crop((350, 280, 450, 340)),
        "hair.png":     img.crop((100, 0, 700, 200)),
    }
    for name, part in parts.items():
        part.save(os.path.join(out, name))
        print(f"  pio/{name}: {part.size}")

    model = {
        "name": "Pio",
        "canvasSize": [256, 256],
        "parts": [
            {"id":"body","image":"body.png","anchor":[128,190],"zIndex":0,
             "bindings":[{"param":"breath","property":"scale_y","range":[0.98,1.02]}]},
            {"id":"head","image":"head.png","anchor":[128,100],"parent":"body","zIndex":1,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-10,10]},
                 {"param":"head_z","property":"translate_x","range":[-6,6]},
                 {"param":"breath","property":"translate_y","range":[-1,1]}
             ]},
            {"id":"hair","image":"hair.png","anchor":[128,60],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-5,5]},
                 {"param":"breath","property":"translate_y","range":[-2,2]}
             ]},
            {"id":"eye_left","image":"eye_left.png","anchor":[105,88],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_l","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.7,1.0]}
             ]},
            {"id":"eye_right","image":"eye_right.png","anchor":[150,88],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_r","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.7,1.0]}
             ]},
            {"id":"mouth","image":"mouth.png","anchor":[128,108],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"smile","property":"scale_x","range":[0.8,1.3]},
                 {"param":"smile","property":"scale_y","range":[0.6,1.2]}
             ]}
        ],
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
    print("  pio/model.json written")


def extract_bilibili22():
    """Bilibili Live 22: cute mascot character"""
    src = "F:/pet/app/src/main/assets/live2d_models/22/texture_00/closet-default-v2.png"
    out = os.path.join(MODELS_BASE, "bilibili22")
    os.makedirs(out, exist_ok=True)
    img = Image.open(src)
    print(f"  22 texture size: {img.size}")

    parts = {
        "body.png":     img.crop((200, 500, 800, 1000)),
        "head.png":     img.crop((100, 50, 700, 500)),
        "eye_left.png": img.crop((200, 180, 380, 320)),
        "eye_right.png":img.crop((450, 180, 630, 320)),
        "mouth.png":    img.crop((330, 340, 480, 420)),
        "accessory.png":img.crop((50, 0, 300, 150)),
    }
    for name, part in parts.items():
        part.save(os.path.join(out, name))
        print(f"  bilibili22/{name}: {part.size}")

    model = {
        "name": "Bilibili 22",
        "canvasSize": [256, 256],
        "parts": [
            {"id":"body","image":"body.png","anchor":[128,195],"zIndex":0,
             "bindings":[{"param":"breath","property":"scale_y","range":[0.97,1.03]}]},
            {"id":"head","image":"head.png","anchor":[128,100],"parent":"body","zIndex":1,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-12,12]},
                 {"param":"head_z","property":"translate_x","range":[-7,7]},
                 {"param":"breath","property":"translate_y","range":[-1.5,1.5]}
             ]},
            {"id":"accessory","image":"accessory.png","anchor":[100,40],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-8,8]},
                 {"param":"breath","property":"translate_y","range":[-2,2]}
             ]},
            {"id":"eye_left","image":"eye_left.png","anchor":[108,85],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_l","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.6,1.0]}
             ]},
            {"id":"eye_right","image":"eye_right.png","anchor":[152,85],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_r","property":"scale_y","range":[0.1,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.6,1.0]}
             ]},
            {"id":"mouth","image":"mouth.png","anchor":[128,110],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"smile","property":"scale_x","range":[0.7,1.3]},
                 {"param":"smile","property":"scale_y","range":[0.5,1.3]}
             ]}
        ],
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
    print("  bilibili22/model.json written")


def extract_shizuku():
    """Shizuku: classic Live2D demo character"""
    src = "F:/pet/app/src/main/assets/live2d_models/shizuku-48/textures.512/00.png"
    out = os.path.join(MODELS_BASE, "shizuku")
    os.makedirs(out, exist_ok=True)
    img = Image.open(src)
    print(f"  shizuku texture size: {img.size}")

    parts = {
        "body.png":     img.crop((100, 250, 400, 512)),
        "head.png":     img.crop((50, 0, 400, 280)),
        "eye_left.png": img.crop((100, 80, 220, 170)),
        "eye_right.png":img.crop((240, 80, 360, 170)),
        "mouth.png":    img.crop((180, 180, 280, 240)),
        "hair.png":     img.crop((0, 0, 450, 150)),
    }
    for name, part in parts.items():
        part.save(os.path.join(out, name))
        print(f"  shizuku/{name}: {part.size}")

    model = {
        "name": "Shizuku",
        "canvasSize": [256, 256],
        "parts": [
            {"id":"body","image":"body.png","anchor":[128,200],"zIndex":0,
             "bindings":[{"param":"breath","property":"scale_y","range":[0.97,1.03]}]},
            {"id":"head","image":"head.png","anchor":[128,95],"parent":"body","zIndex":1,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-10,10]},
                 {"param":"head_z","property":"translate_x","range":[-5,5]},
                 {"param":"breath","property":"translate_y","range":[-1,1]}
             ]},
            {"id":"hair","image":"hair.png","anchor":[128,50],"parent":"head","zIndex":3,
             "bindings":[
                 {"param":"head_y","property":"rotate","range":[-5,5]},
                 {"param":"breath","property":"translate_y","range":[-2,2]}
             ]},
            {"id":"eye_left","image":"eye_left.png","anchor":[108,85],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_l","property":"scale_y","range":[0.15,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.7,1.0]}
             ]},
            {"id":"eye_right","image":"eye_right.png","anchor":[148,85],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"eye_r","property":"scale_y","range":[0.15,1.0]},
                 {"param":"smile","property":"scale_y","range":[0.7,1.0]}
             ]},
            {"id":"mouth","image":"mouth.png","anchor":[128,108],"parent":"head","zIndex":2,
             "bindings":[
                 {"param":"smile","property":"scale_x","range":[0.8,1.3]},
                 {"param":"smile","property":"scale_y","range":[0.5,1.2]}
             ]}
        ],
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
    print("  shizuku/model.json written")


if __name__ == "__main__":
    extract_pio()
    extract_bilibili22()
    extract_shizuku()
    print("\nDone! 3 Live2D-Lite models extracted.")
