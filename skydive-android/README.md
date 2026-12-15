# Skydive Android — prototype 0.1.0

Independent Android screen-understanding and accessibility-agent prototype. This is not an OpenAI product and does not use proprietary OpenAI Skydive code.

## Capabilities
- Android 8.0+ (API 26+) native app.
- User-authorized MediaProjection screen capture.
- Accessibility actions: tap, swipe, type, Back, Home, launch installed app by package name.
- OpenAI-compatible vision Chat Completions endpoint; user supplies endpoint, model and API key.
- 15-step execution cap, pause/resume and stop-on-ask_user.
- API key is not persisted by this app.

## Privacy and limitations
Screenshots are transmitted to the model endpoint entered by the user. Do not use on banking, password, one-time-code, private-message or other sensitive screens. Accessibility and screen-capture access must be explicitly granted by the device owner and can be revoked. Xiaomi MIUI/HyperOS may require allowing background/autostart and removing battery restrictions.

The safety prompt asks the model to stop for payments, messages, deletion, publishing, installations and permission changes. This is a prototype policy, not a security boundary; supervise all actions. The app has not yet been device-tested and is not production-ready.

## Build
JDK 17, Gradle 8.9, Android SDK platform 35 and Build Tools 35.0.0:
`gradle assembleDebug`

GitHub Actions workflow: `.github/workflows/build-skydive.yml`. It uploads `SkydiveAndroid-debug-apk` after a successful build.
