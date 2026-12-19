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

## Local CIN execution tools (MCP)

The canonical CIN-Core workspace also declares a typed MCP server in its root `harness.json`. It connects to the existing CIN Control Deck API at `http://127.0.0.1:6969/runtime/control-deck/cin/mcp`; no extra listener or public endpoint is started.

The MCP Authorization header uses `{secret:CIN_CONTROL_DECK_TOKEN}`. AndroidHarness resolves that exact binding from the encrypted CIN-Core provider key already saved in its provider connection controls. The workspace file contains only the placeholder, never the token. Keep the CIN-Core provider credential configured, open the canonical CIN-Core checkout as the workspace, and explicitly approve the workspace MCP server when AndroidHarness prompts. The CIN-Core provider itself remains text-only; use a tool-capable provider such as the configured ChatGPT provider when you want the agent to call MCP tools.

The MCP route authenticates with the Control Deck token and dispatches only three bounded tools: bridge health, allowlisted Termux package verify/install, and fixed pytest commands for CIN-Core, MXC-STARFIELD, and Eve. Device operations still pass through CIN's Termux-owned QFR bridge and its existing device authorization, S99/4A, and durable-receipt checks. AndroidHarness never reads CIN's Termux-private live-execution token.
