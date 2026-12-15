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
- Volcengine Ark / Doubao vision Chat Completions integration by default; configurable endpoint, model ID and API key. Ark base URL defaults to `https://ark.cn-beijing.volces.com/api/v3`, with model ID `doubao-seed-2-1-pro-260915`.
- API key is held in memory only and excluded from Android view-state saving.

## Privacy and safety
Screenshots are transmitted to the model endpoint entered by the user. Do not use on banking, password, one-time-code, private-message or other sensitive screens. Accessibility and screen-capture access require explicit device-owner authorization and can be revoked.

The safety prompt asks the model to stop for payments, messages, deletion, publishing, installations and permission changes, but a model prompt is not a security boundary. Supervise all actions.

## Doubao setup

1. Create/enable a visual-understanding model or inference endpoint in Volcengine Ark and create an Ark API Key.
2. Keep the default base URL `https://ark.cn-beijing.volces.com/api/v3` for the Beijing region, or use your Ark region's base URL.
3. Set the model field to the exact model ID / endpoint ID enabled in your Ark account. The bundled default is `doubao-seed-2-1-pro-260915`; account availability and billing apply.
4. Paste the API Key only into the app at runtime. It is held in memory and cleared when the app process exits.

The integration uses Ark's Chat Completions-compatible `/chat/completions` path and sends the current screenshot as a base64 data URL. Ark documents image understanding through Chat API and base64 image input. See [Ark image understanding](https://console.volcengine.com/ark/region:cn-beijing/docs/image-understanding) and [Ark quick start](https://docs.volcengine.com/docs/ark/product-overview?lang=zh).

## Build
Requires JDK 17, Gradle 8.9+ and Android SDK platform 35 / Build Tools 35.0.0:
`gradle --no-daemon assembleDebug`

GitHub Actions workflow: `.github/workflows/build-skydive.yml`. A successful build uploads `SkydiveAndroid-debug-apk`.

## Validation status
Static lifecycle/performance review has been performed. A successful CI build and Xiaomi/HyperOS device tests are still required before treating this as production-ready.
