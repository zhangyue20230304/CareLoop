# Ark AI Integration

## Current Mobile Flow

The test APK contains an embedded Ark API key so a fresh install can call Ark
without extra phone-side setup. Runtime overrides are still stored in Android
`SharedPreferences` under `llm_config`.

Text chat now uses the Ark OpenAI-compatible endpoint:

`https://ark.cn-beijing.volces.com/api/v3/chat/completions`

Photo pet generation uses this sequence:

1. Save the source selfie into `files/custom_skins/{skinId}/source.*`.
2. Use Ark vision chat to extract a concise character prompt from the selfie.
3. Use Ark image generation to create the main chibi sprite.
4. Use Ark image generation to request a 6-frame run-right sprite sheet.
5. Slice the sheet into PNG frames and mirror it for run-left.
6. Build fallback procedural frames for idle, happy, sad, wave, and directional run.
7. Write all assets back into `custom_skins/{skinId}/skin.json`.

## Default Models And Fallback

These are editable in the AI page:

- Text: `deepseek-v4-pro-260425`
- Vision: `doubao-seed-2-0-pro-260215`
- Image: `doubao-seedream-5-0-260128`
- Video target: `doubao-seedance-2-0-260128`
- Image size: `2048x2048`

If Ark returns `ModelNotOpen`, activate those models in the Ark console or replace
the values with model IDs / endpoint IDs that are already enabled for the account.
The client now tries a short list of latest/high-end fallback models before giving
up. If all Ark models are unavailable, photo pet generation still writes a usable
local animated sprite instead of leaving the skin as a draft.

## Asset Format

Generated skins now support multi-frame PNG animations:

```json
{
  "animations": {
    "run_right": {
      "file": "animations/run_right_00.png",
      "loop": true,
      "frames": [
        "animations/run_right_00.png",
        "animations/run_right_01.png"
      ],
      "frameDurationMs": 80
    }
  }
}
```

This avoids requiring a GIF encoder on-device while keeping the existing overlay
rendering path.

Only the currently displayed animation is decoded into memory. At 256x256 and
4-6 frames per action, this is cheap enough for the overlay; if we later move to
larger video-derived sprites, we should add a small LRU cache and decode on a
background dispatcher.
