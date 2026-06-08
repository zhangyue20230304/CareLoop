# Photo Pet Generated Sprite Iteration Plan

## Goal

Turn a real person photo into a familiar, pet-like mobile companion without
client-side limb rigging.

The product direction is:

```text
person photo
  -> identity-preserving chibi pet avatar
  -> complete-body action sprite sheets
  -> GIF/WebP action pack
  -> existing PetAnimation selection
  -> overlay playback plus lightweight effects
```

The key decision is that major motion is generated as complete frames. The app
does not split and independently drive arms, legs, eyes, and mouth from the
original photo, because that creates unstable joints, floating parts, broken
occlusion, and identity drift.

## Non-Goals

- Do not build free-form four-limb Live2D rigging from a single user photo.
- Do not ask the client to solve complex body pose, joint deformation, or
  occlusion.
- Do not generate every possible animation before the first release.
- Do not use photorealistic faces pasted onto tiny bodies.
- Do not require storage-wide gallery permission for normal image selection.

## Product Principle

The user should feel:

```text
"This is a cute pet version of someone I know."
```

The output should preserve familiar identity cues but intentionally abstract the
person into a toy-like pet form.

Identity cues to preserve:

- hairstyle and hair color
- face silhouette
- glasses
- signature accessories
- typical outfit color
- age impression
- expression temperament

Identity cues to avoid over-preserving:

- realistic skin texture
- exact facial photo details
- high-detail teeth, eyes, or wrinkles
- background, lighting, camera lens distortion

## Architecture

### Home Library Categories

The home pet library is organized into three product-facing categories:

```text
Hand Drawn
  Built-in illustrated characters such as Xiao Fen, Xiao E, and Xiao Si.
  These are packaged as curated GIF skins.

Live2D
  Runtime-driven 2D character models, mainly anime-style characters.
  The app currently has Pio and can later import more official models.

Electronic Friend
  User-created companions converted from real person photos.
  These use generated complete-frame sprite assets, not free-form limb rigging.
```

### Skin Types

The app should support these skin categories:

```text
asset_gif
  Built-in GIF skin under app/src/main/assets/animations/...

live2d_web
  Existing web Live2D demo skin, currently live2d:pio.

generated_sprite
  User-generated complete-frame sprite skin stored under filesDir/custom_skins.
```

### Generated Sprite Directory Contract

Generated skins live outside packaged assets:

```text
filesDir/custom_skins/{skinId}/
  skin.json
  master.png
  preview.png
  animations/
    idle.gif or idle.png
    sleep.gif
    walk.gif
    happy.gif
    sad.gif
    angry.gif
    eat.gif
    wave.gif
```

Minimal manifest:

```json
{
  "id": "photo_pet_001",
  "type": "generated_sprite",
  "name": "Photo Pet",
  "createdAt": 1780000000000,
  "canvasSize": 256,
  "fps": 8,
  "previewFile": "preview.png",
  "masterFile": "master.png",
  "animations": {
    "idle": { "file": "animations/idle.gif", "loop": true },
    "happy": { "file": "animations/happy.gif", "loop": false },
    "wave": { "file": "animations/wave.gif", "loop": false }
  }
}
```

The selected skin preference uses:

```text
generated:{skinId}
```

### Animation Fallback Rule

For `generated_sprite` skins:

```text
requested PetAnimation
  -> matching manifest animation
  -> idle animation
  -> master.png
  -> pet_placeholder
```

This guarantees that incomplete generated packs are usable from day one.

## Generation Pipeline

### Stage A: Identity Master

Input:

- user photo
- optional crop chosen by user
- optional name/relationship label

Output:

- `master.png`: one full-body chibi pet avatar
- `preview.png`: small skin picker preview

Prompt template:

```text
Use case: identity-preserve
Asset type: mobile digital pet avatar master image
Primary request:
Use the provided photo as identity reference only.
Create a cute chibi digital pet avatar based on this person.
Full body, front-facing 3/4 view, large head, small rounded body, mobile pet
sprite style.

Preserve recognizable traits:
hairstyle, face shape, glasses if present, outfit color, distinctive
accessories, warm familiar expression.

Constraints:
Do not make it photorealistic.
Do not change hairstyle, outfit color, age impression, or key accessories.
No extra limbs, no extra fingers, no duplicated face, no background objects.
Centered full-body character, fixed canvas, clean silhouette.
Flat chroma-key background for later transparent extraction.
```

The user should confirm the master before animation generation.

### Stage B: Core Action Pack

Each action should be generated as a complete-body sprite sheet. Do not ask the
model to move isolated limbs.

Prompt template:

```text
Use case: identity-preserve
Asset type: 8-frame mobile pet sprite sheet
Primary request:
Using the attached avatar as the exact character reference, create an 8-frame
sprite sheet for the action: {ACTION_NAME}.

Character constraints:
Same character in every frame.
Same hairstyle, outfit, colors, body proportions, and facial identity.
Each frame is a complete full-body pose, centered in its cell.
Consistent feet baseline, consistent character size, no camera movement.

Failure constraints:
No separated limbs.
No floating body parts.
No extra arms or legs.
No duplicated face.
No major outfit changes.
No text, watermark, shadows, or background objects.

Output:
Clean mobile game sprite, chroma-key background, evenly spaced 8 cells.
```

### Stage C: Post-Processing

Post-processing is mandatory before importing into the app:

1. split sprite sheet into frames
2. remove chroma-key background
3. normalize canvas to 256x256 or 120x120
4. align feet baseline or body center
5. reject broken frames
6. export GIF/WebP
7. write `skin.json`

Quality checks:

- same person/pet identity across all frames
- no limb count errors
- no floating parts
- no frame-to-frame scale drift
- no background leftovers
- no clipped hair, hands, or feet
- readable at 120dp overlay size

## Animation Asset Taxonomy

The generated action pack should use a controlled animation vocabulary. Early
packs should be small, but the taxonomy should be broad enough for future
growth.

### Emotion Animations

Emotion clips are used when the agent state changes:

```text
happy, sad, angry, surprised, shy, love, think, smug, excited, sleepy
```

Guideline:

- generate complete-body frames
- preserve face, hairstyle, outfit, and silhouette
- use local effect overlays for hearts, tears, sweat, and surprise marks when
  possible

### Locomotion and Drag Animations

Movement clips are used when the user drags the pet. The first version can use
one generic walk cycle, but the target design should support eight directions:

```text
walk_left
walk_right
walk_up
walk_down
walk_up_left
walk_up_right
walk_down_left
walk_down_right
```

Guideline:

- each direction is still a complete-body frame sequence
- no client-side independent leg control
- diagonal clips can be derived from left/right clips in V1 and replaced by
  generated directional clips later

### Interaction Animations

Interaction clips are triggered by direct user action:

```text
poke_react, pet_head, hug, wave, eat, play_ball, stretch, refuse, talk
```

### Environment Animations

Environment clips are sensor or system driven:

```text
low_battery, charge_eat, night_glow, sunglasses, umbrella, dance, exercise
```

### Rare Animations

Rare clips are delight moments and should be generated after the core pack:

```text
evolve, dream, sneeze, trip, birthday, secret_dance
```

### First Generated Pack

The first imagegen action pack should be:

```text
idle, sleep, walk_right, walk_left, happy, sad, angry, eat, wave
```

Fallback:

```text
walk_up/down/diagonal -> walk_right or walk_left plus runtime mirroring/offset
missing emotion/action -> idle
```

## Iteration Plan

### V0: Similarity Validation

Goal:

Validate that image generation can produce a familiar pet avatar.

Scope:

- manually test 3 to 5 real photos
- generate 3 master candidates per photo
- collect subjective similarity feedback
- finalize the master prompt template

Exit criteria:

- users can identify the person from the pet avatar without reading the name
- generated avatar is cute enough to live as a desktop pet
- prompt failures are categorized

### V1: Local Generated Sprite Skin Contract

Goal:

Make the Android app able to load generated sprite skins from `filesDir`.

Scope:

- add `generated:{skinId}` skin type
- add `custom_skins/{skinId}/skin.json` manifest reader
- support PNG and GIF animation entries
- show generated skins in the home skin selector
- make the overlay render selected generated skins
- use idle/master fallback when an action is missing

Exit criteria:

- a generated skin can be selected from the home screen
- overlay displays that skin
- missing actions do not crash or fall back to the wrong built-in character

### V2: Static Photo Draft Import

Goal:

Let the current photo/gallery buttons create a static generated-sprite draft skin.

Scope:

- save the selected image as `master.png`, `preview.png`, and `idle.png`
- write a valid `skin.json`
- select the generated skin immediately
- reload the overlay

Exit criteria:

- photo/gallery import creates a selectable custom skin
- this remains clearly labeled as a draft until image generation is connected

### V3: Imagegen Master Generation

Goal:

Replace the static draft with a generated chibi master image.

Scope:

- send the selected photo to the image generation layer
- generate 2 to 3 master candidates
- let the user choose one
- save chosen output into the generated skin directory
- preserve source photo locally only if the user opts in

Exit criteria:

- generated master looks like a pet version of the person
- user can regenerate candidates
- no full photo is required for runtime display

### V4: Minimal Action Pack

Goal:

Generate and import the first useful action set.

Actions:

```text
idle, sleep, walk, happy, sad, angry, eat, wave
```

Scope:

- generate action sprite sheets from `master.png`
- split and post-process sheets
- write GIF/WebP outputs
- update `skin.json`
- map existing `PetAnimation` to generated files

Exit criteria:

- the pet reacts to normal state changes with custom animations
- generated identity remains stable across the 8 actions
- broken action can be regenerated independently

### V5: Effects Layer

Goal:

Avoid generating expensive variants for effects that can be local.

Local effects:

- love hearts
- sad tears
- surprised mark
- low battery icon
- night glow
- shake/dizzy stars
- chat/talk bounce

Scope:

- add overlay effects above the pet drawable
- trigger effects from `PetAnimation` or state
- keep sprite action pack small

Exit criteria:

- richer expression without requiring 30+ generated animations per user

### V6: Standard Action Pack

Goal:

Expand only after V4 and V5 are stable.

Actions:

```text
idle, idle_blink, sleep, walk, sit,
happy, sad, angry, surprised, shy, love, think,
eat, wave, hug, poke_react, play_ball, stretch, refuse
```

Exit criteria:

- custom skins feel comparable to built-in GIF skins
- generation cost and latency are acceptable
- users can repair/regenerate single failed animations

## Privacy and Safety

Default behavior:

- use Android Photo Picker for gallery selection where possible
- avoid requesting broad photo library access
- store runtime pet assets, not original personal photos
- provide a delete-custom-skin path
- clearly separate "identity reference photo" from "runtime pet image"

Recommended deletion behavior:

```text
delete custom skin
  -> remove filesDir/custom_skins/{skinId}
  -> remove selected skin if it points to that id
  -> reload default skin
```

## Risk Register

| Risk | Mitigation |
| --- | --- |
| Generated pet does not resemble the person | master candidate selection, identity cue checklist, prompt tuning |
| Action frames drift identity | use chosen master as reference, complete-body sprite sheet prompts |
| Extra limbs or broken frames | quality gate, per-action regeneration |
| High generation cost | minimal action pack first, local effects layer |
| Slow first-time creation | static draft immediately, async generation upgrade |
| Privacy concerns | no runtime dependency on original photo, explicit deletion |
| App crashes on partial packs | manifest fallback to idle/master |

## Execution Log

### 2026-05-30

Started V1 and V2 foundation:

- define `generated_sprite` local skin contract
- implement manifest-based local drawable loading
- wire home skin selector and overlay playback to generated skins
- repurpose photo/gallery import into a static generated-sprite draft until
  image generation is connected
