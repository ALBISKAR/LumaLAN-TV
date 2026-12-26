# Architecture and data flow

Proposed independent modules:
- **phone**: native/local packaged UI, account-free manual numeric LAN endpoint setup, physical identity verification, Android share target and file picker, stored scoped credentials sealed by Android Keystore, secure upload engine, quick-control widget.
- **tv**: user-opened visible setup screen, local interface-bound discovery and TLS receiver, scoped grant store and revoke UI, bounded transfer queue, single-write pending Downloads destination, verified media viewer, standard Android volume and own verified viewer controls.
- **protocol-core**: deterministic address/route, capability, request ID/session/digest and transfer-state policies with host tests.

No third-party cloud dependencies or outbound web resources in the runtime. An unauthenticated discovery challenge is read-only and contains no bearer, file data or remote mutation. Every operation requires the correct scoped capability, exact method/path and bounded framing on pinned TLS.

Flow: local TV pairing window → phone selects local endpoint → verifies TV's displayed fingerprint and one-time code → scoped grant → explicit file selection → prepare → stream once into owned pending Downloads row → length+SHA/readback → authenticated commit/publication → receipt. For Show, when the receiver setup screen is visible, the viewer opens the exact just-published URI only after verified file commit. Files mode never starts playback.

Keep transfer progress distinct from final verification. Retries use same authenticated status/request ID, not retransmitted payload. On a lost receipt, show unknown instead of claiming save or playback. Existing published files are never deleted automatically.

Control: separate scope, finite action allowlist, no shell/ADB. Standard AudioManager and own viewer; third-party media only when existing Android user authorization and reliable session identity allow it. No generic remote key injection or power/reboot/screen-capture guarantee.

Fixed public listeners TCP 18080 (read-only signed nonce proof) and TCP 18443 (certificate-pinned TLS); shared constants bind discovery, advertised port, signed identity and actual secure requests. No fallback to other ports.
