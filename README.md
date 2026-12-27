# FRAME

FRAME is a free Android camera project focused on composition guidance, with a dark minimal interface, electric-blue scanning accents and warm film-inspired styling.

## First milestone

- CameraX live camera preview
- Rule-of-thirds composition guides
- Live visual-balance indicator and framing tips
- Capture photos to the device Pictures/FRAME folder
- No account, subscription or cloud AI requirement

**About the coach:** The first milestone uses an experimental on-device brightness-weighted visual-balance heuristic. It is not a trained AI model and does not recognise people or objects. Lighting, reflections and busy scenes can affect its suggestions.

## Build

GitHub Actions builds a debug APK on pushes to `main` and when manually dispatched. Once a run succeeds, download the `FRAME-debug` artifact from that workflow run.

## Requirements

- Android 8.0 (API 26) or newer
- Camera permission
