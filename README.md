# AGG AI Bridge

An Android companion app for inspecting and editing Lua scripts used in a locally authorized AGG workflow.

## Current MVP
- Lua editor and local syntax sanity checks (balanced brackets/quotes and common error hints).
- Natural-language change request panel with a safe, preview-first edit workflow.
- Save/export Lua text through Android's Storage Access Framework.
- Screen-capture entry point is planned; this build does not silently capture the screen or control other apps.

## Important limitations
- This is a companion app, not a modified AGG APK. No private AGG integration API has been assumed.
- The current build does not execute Lua, write game memory, automate gameplay, bypass protections, or control other apps.
- AI model connectivity is not enabled in this first scaffold. The current analyzer is local and rule-based; a model provider and credentials must be configured explicitly in a later version.
- Keep the original AGG app installed separately.

## Build
Push to `main` or run the **Android APK** workflow manually. The debug APK is uploaded as a workflow artifact.
