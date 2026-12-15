# Stability review notes

- Screen capture uses a dedicated background thread.
- The virtual display is rendered at a maximum 1280-pixel long edge.
- Frame capture is limited to approximately 1 FPS.
- JPEG frames are retained as immutable byte arrays, avoiding bitmap ownership races.
- AI requests have finite connect/read timeouts and can be disconnected by Stop.
- The Stop control closes both the agent and the screen-capture foreground service.
- Tasks are capped at 12 model decisions.
- Static review is not a substitute for successful CI and Xiaomi/HyperOS device testing.

CI now pins the runner's Android SDK path explicitly to avoid setup-action PATH detection issues.

CI setup now requests only platform-tools from setup-android; obsolete legacy tools package is excluded.
