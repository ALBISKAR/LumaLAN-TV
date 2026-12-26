# Security and privacy design (draft)

- Local network only. Bind sockets to selected Wi-Fi/Ethernet LAN; require exact same-prefix numeric IPv4 endpoint, with no DNS, redirect, proxy, VPN/cellular fallback or external web access. Reject ambiguous/unavailable address or network evidence.
- No account, analytics, ad SDK, cloud storage, external media thumbnails, server telemetry, generic URL fetching or remote shell. No hidden APIs, ADB, root or automatic permissions.
- TV explicitly opens a short pairing window and displays identity fingerprint plus one-time code. Discovery is untrusted. Authenticate the TLS certificate/identity before sending sensitive data. Separate persistent scopes, hash tokens on TV, seal credentials on phone, revoke individual devices. No bearer in URLs/logs.
- Secure action allowlists and bounded request headers/bodies/deadlines; reject malformed, unauthorized, cross-purpose, stale, replayed or wrong-device requests.
- User-selected URI only. Save bytes exactly once into owned pending Downloads, verify digest and length independently before publication, avoid overwrite and collision, keep published files on playback failure. Clean only exact owned pending item on canceled/failed transfer; never clean unrelated content. No logs of source contents, filenames, personal paths or credentials.
- Android permissions are minimal, documented and explicit. No notification access or global media-session enumeration is requested; the receiver controls only its own viewer and normal Android volume. If safe authorization or capability is unavailable, fail closed.
- Secret signing material is not part of the repository; private app's signer and history are never used for public release.

Report suspected vulnerabilities privately through the verified project security contact once it is configured. Do not post credentials or private media. Security claims apply to the final tested public build only, not this draft.

Use fixed TCP 18080 for local public identity proof only, TCP 18443 for pinned TLS. Signed binding includes exact TLS port; no legacy-port fallback, public exposure or port forwarding.
