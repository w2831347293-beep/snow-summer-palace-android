# Skydive Android — stability review prototype

Independent Android screen-understanding and accessibility-agent prototype. This is not an OpenAI product and does not contain proprietary OpenAI Skydive code.

## Performance and lifecycle safeguards
- Screen capture runs on a dedicated background HandlerThread, not the UI thread.
- The virtual display renders at a maximum 1280-pixel long edge; no full-resolution screenshot bitmap is created and then shrunk.
- Capture is rate-limited to approximately one frame per second.
- Frames are compressed to JPEG and retained as immutable byte arrays, avoiding bitmap recycle/read races.
- AI requests have a 10-second connection timeout and 20-second read timeout; Stop disconnects the active request.
- A Stop button terminates the agent and screen-capture foreground service. Closing the activity also stops capture.
- Each task is limited to 12 model decisions. Pause/resume is available.

## Features
- Android 8.0+ (API 26+) native app.
- User-authorized MediaProjection screen capture.
- Accessibility actions: tap, swipe, type, Back, Home, launch installed app by package name.
- OpenAI-compatible vision Chat Completions endpoint; user supplies endpoint, model and API key.
- API key is held in memory only and excluded from Android view-state saving.

## Privacy and safety
Screenshots are transmitted to the model endpoint entered by the user. Do not use on banking, password, one-time-code, private-message or other sensitive screens. Accessibility and screen-capture access require explicit device-owner authorization and can be revoked.

The safety prompt asks the model to stop for payments, messages, deletion, publishing, installations and permission changes, but a model prompt is not a security boundary. Supervise all actions.

## Build
Requires JDK 17, Gradle 8.9+ and Android SDK platform 35 / Build Tools 35.0.0:
`gradle --no-daemon assembleDebug`

GitHub Actions workflow: `.github/workflows/build-skydive.yml`. A successful build uploads `SkydiveAndroid-debug-apk`.

## Validation status
Static lifecycle/performance review has been performed. A successful CI build and Xiaomi/HyperOS device tests are still required before treating this as production-ready.
