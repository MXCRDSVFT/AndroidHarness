# CIN-Core provider connection

AndroidHarness includes a built-in **CIN-Core** provider for the existing Omega 8.3 runtime. It is a same-device text transport; it does not enroll the Android device, bind CIN identity, transfer CIN memory, or grant device execution authority.

## Requirements

- Run the canonical CIN-Core API on the same Android device, bound to loopback at `127.0.0.1:6969`.
- Configure the CIN operator token in AndroidHarness provider connection controls. The token is stored through the app's encrypted provider-key store; do not paste it into chat, workspace files, or project configuration.
- Keep the CIN backend loopback-only. This provider rejects remote hosts, HTTPS overrides, alternate ports, embedded URL credentials, and alternate paths.
- The token must be the existing CIN Control Deck operator token, configured on the CIN-Core host with `CIN_CONTROL_DECK_TOKEN` or the protected local token file.

## Runtime routes

- `GET /runtime/control-deck/cin/openai/v1/models` — authenticated model discovery.
- `POST /runtime/control-deck/cin/openai/v1/chat/completions` — authenticated text-only chat with an OpenAI-compatible SSE response, routed through the existing Omega 8.3 singleton.

The adapter accepts standard OpenAI chat message text and returns an OpenAI-compatible SSE response. Omega completes inference before the adapter emits one content chunk; this is not token-by-token generation streaming. It does not forward Harness tool schemas, execute tool calls, dispatch OpenClaw intents, accept device IDs, or expose Circuit 9. Images are not supported by this bridge yet.

## Ownership

CIN-Core remains the inference and identity owner. AndroidHarness remains an independent client application. The provider's presence is not device enrollment, trust promotion, identity transfer, or proof of a live runtime. A successful model-list or chat response is a transport receipt only; device-side execution authority remains under CIN's existing explicit authorization path.
