# ClipOne AI

One-tap AI clip maker. Paste a video or live link (or upload your own file), pick duration, frame, layout and caption template, tap Make Clips, and get edited vertical clips with captions, hook titles and safe-zone framing.

This repo is the full project from the VIP app plan: the Android app (Kotlin + Jetpack Compose) and the Python render worker (FastAPI + FFmpeg + Whisper).

## Rights rule

The app only processes videos the user owns or has permission to clip. Third-party links require an in-app rights confirmation, and the worker refuses anything protected: no DRM, paywall, private video, or platform protection is ever bypassed.

## Build the Android app

1. Open the repo root in Android Studio (Koala or newer).
2. Set the worker address in `app/src/main/java/com/clipone/app/data/api/ApiClient.kt` (`WorkerConfig.BASE_URL`), e.g. `http://10.0.2.2:8000` for the emulator, or your server URL.
3. For a signed release APK, put your keystore at `keystore/release.keystore` and export:

   ```bash
   export CLIPONE_KEYSTORE=keystore/release.keystore
   export CLIPONE_KEYSTORE_PASS=yourpass
   export CLIPONE_KEY_ALIAS=clipone
   ./gradlew assembleRelease
   ```

   The output lands in `app/build/outputs/apk/release/` (arm64 + universal when ABI splits are enabled).

4. Debug build: `./gradlew assembleDebug`.

Requirements: JDK 17, Android SDK 35, min SDK 26.

The Gradle wrapper jar and scripts are not checked in here. On first open, Android Studio offers to create the wrapper for Gradle 8.7 (see `gradle/wrapper/gradle-wrapper.properties`), or run `gradle wrapper --gradle-version 8.7` once with a local Gradle install.

## Run the render worker

```bash
cd backend
pip install -r requirements.txt
export CLIPONE_WORK=/data/clipone
export CLIPONE_PUBLIC_BASE=http://your-host:8000
uvicorn main:app --host 0.0.0.0 --port 8000
```

Or Docker:

```bash
docker build -t clipone-worker backend
docker run -p 8000:8000 -v clipone-data:/data/clipone clipone-worker
```

Endpoints: `POST /uploads`, `POST /jobs`, `GET /jobs/{id}`, `GET /jobs/{id}/clips`, `GET /files/{name}`, `POST /jobs/{id}/cancel`.

## Templates

Caption and layout templates are data-driven from a GitHub-hosted `templates.json` (URL constant in `TemplateRepository`). The app fetches it on launch, caches it, and falls back to the bundled copy in `app/src/main/assets/templates_default.json` when offline. Fonts are open-license (OFL) only: Inter, Poppins, Montserrat, Bebas Neue.

## Settings: key-only

Settings holds one AI Keys section: paste a key, tap Test. The provider is auto-detected from the key format (Gemini `AIza…`, xAI `xai-…`, OpenRouter `sk-or-…`), validated with a tiny test request, and the best free/fast model is chosen internally. Keys stay on-device in encrypted storage and are never uploaded or logged.

## Acceptance tests

See section 11 of the plan. Test matrix: 30s + Shorts + Facecam Top + Hormozi Bold on a permitted link produces at least 3 captioned 9:16 clips; all four duration chips land within ±2s; captions highlight in sync and stay inside platform safe zones; key test shows Connected without asking for a base URL or model; live mode marks a clip at a loud spike; failures show honest errors with retry; no fake or demo clips anywhere.

## Repo layout

```
app/          Android app (Kotlin, Compose, Room, Media3, Retrofit)
backend/      FastAPI worker: metadata, transcription, scoring, FFmpeg render
templates/    templates.json starter pack (bundled copy in app assets)
```
