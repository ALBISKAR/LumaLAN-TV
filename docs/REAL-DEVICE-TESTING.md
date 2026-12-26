# Real-device acceptance matrix (pending)

Minimum candidate platform: Android phone API 26+ (Android 8), Android TV API 29+ (Android 10), target API 35. These are build configuration limits, not a tested compatibility guarantee. Test with owner-authorized clean devices or isolated emulators, no personal accounts or media. Use separate package IDs and an isolated local network. Record generic device/API and exact candidate APK checksum; do not expose identifiers, private addresses, network payloads or unrelated traffic.

| ID | Gate |
| --- | --- |
| D01 | Clean install; independent packages, exact minimum/target API, expected permissions, launcher, no root or debugging required for ordinary installation. |
| D02 | Start local TV receiver manually, physical scope consent, display numeric endpoint/identity, locally generated one-time code. |
| D03 | Correct physical pairing and individual scopes; reject wrong identity/code/expired and replayed pair, no plaintext credentials. |
| D04 | Per-phone revoke, no effect on other grants; restart with same identity/address, new physical pairing after address change. |
| D05 | Selected local file(s): text, binary, zero byte, generated image and silent generated video. Verify source/destination independent SHA-256, exact length, collision-safe original filename, one write and no duplicates. |
| D06 | Files save only; Show publishes verified Downloads file and displays exact supported URI while receiver screen is visible. First video frame, fullscreen controls and ordered navigation. |
| D07 | Cancel, incomplete body, digest mismatch, lost ACK, receiver restart; honest status, no duplicate upload/delete of published files; old UI timer never affects new send; V5 internal transfer returns truthful OK/error/cancel feedback to Main, including recreation and accessible announcement. |
| D08 | Hostile exported intent, unknown/cloud provider, unacceptable MIME: reject before payload/dispatch; explicit action only. |
| D09 | Supported volume and built-in viewer controls, one dispatch per authorized action. Unsupported third-party control returns an honest result. |
| D10 | Isolated Wi-Fi/Ethernet positive and wrong-subnet/VPN/cellular/proxy/redirect/pin negative cases. Observe app-attributed network metadata (not user content): no DNS/external traffic/telemetry. Distinguish OS background traffic. |
| D11 | Receiver started by user, service/notification/timeout and no boot auto-start; V6b duplicate/start-stop/stop-retry and late callback lifecycle, neutral notification, localized status and actual TV D-pad/TalkBack. Background display limitation remains honest, verified saved file retained. Pure-state/source tests and API35 compile pass, actual service/device gate remains pending. |
| D12 | English, Arabic and Turkish; RTL/LTR layout, TalkBack, TV D-pad, explicit accessible feedback. Capture real clean synthetic screenshots with tested version/API; diagrams are not screenshots. |
| D13 | Public app intentionally does not close or inspect arbitrary apps, grant notification access, execute shell commands or control system power. Do not claim those features. |

Each result is pass, fail, or not tested; an unsupported OEM is not a pass. No device testing or egress proof is implied by host test success.

Use a stable separately authorized release signer and reproducible release APK checksums after tests pass. Source rights and the MIT License are confirmed; actual compatibility, usable release signing, screenshots and release approvals remain separate gates.

D14: Verify both fixed listeners TCP 18080/18443, actual signed port binding/rejection of wrong ports, independent coexistence with unrelated services and fail-closed occupied-port behavior without stopping another app. Latest fixed-port host and internal QA build passed; this actual device gate remains pending.

Preliminary emulator result: both exact V4 QA APKs installed and opened on isolated Android14 phone image; native screenshot steps 25/25, receiver stopped and no pairing, portrait/landscape captured. This is partial D01 UI evidence only, not physical Android TV certification or successful pairing/transfer/egress.
