# Test and release checklist (draft)

1. Exact source manifest and secret/asset/license checks; dependency provenance, no private files/history. Verify production endpoint inventory against allowed routes and runtime egress restrictions.
2. Host tests: numeric LAN/prefix allowlist; public IP/DNS/proxy/redirect/VPN/cellular rejection; scoped pairing expiration/identity/grant/revoke/replay; malformed headers/body limits; unauthorized/wrong-purpose/wrong-device no mutation; cancel/timeout/lost ACK; per-file idempotence/collision/zero-byte/truncated/mismatch; direct one-write, fsync, independent SHA readback and no duplicate; explicit save-only vs save-show; supported/unsupported control and actual honest receipts.
3. Full Android compile, instrumented permission checks and real clean Android TV/phone matrix. Test at minimum/API baseline and current Android versions. Verify install, first pairing, manual re-pair after DHCP changes, receiver restart and stored grants after reboot, revoke, source selection, actual file hash and playback after commit; no active third-party app interruption. Run no test on personal media.
4. Network evidence: controlled LAN-only synthetic network captures/counters or emulator network monitor without user traffic; confirm no DNS/external destinations/cloud telemetry/resource loads. Negative wrong-network tests.
5. Accessibility and visuals: Arabic RTL and English/Turkish LTR, TalkBack labels, visible keyboard focus, screen sizes, offline/unsupported actions. Actual images captured on isolated clean synthetic devices with no user data, not illustrative screenshots of a private device.
6. Signed APK artifact package/version/signer/alignment/checksums and exact signed payload. Real supported OS/device list. Review before release. Host tests alone do not certify actual TV behavior.

## Portable host checks

With Python 3 and JDK 17 available on PATH, run from this repository:

    python checks/run_host_checks.py

The runner builds pure Java fixtures in an OS temporary directory, checks exact 70 host and 48 static assertion IDs, then cleans its own output. It does not contact Android, a device or the network. V5 passed all 70 host and 48 static checks in the frozen source, including the new transfer-result feedback state; both Android API 35 resource/Java compiles passed (6/6 steps). The separate sanitized V5 stage also passed the same 70 host and 48 static assertions through three direct native invocations, with exact source pins preserved. The portable orchestration script was source-reviewed, but its V5 end-to-end invocation was not verified: an external test wrapper failed before producing assertion output. No orchestration pass is claimed. Earlier V4 passed 37 offline internal QA build/sign verification steps. The V4 clean Android 14 emulator screenshot run installed exact phone and receiver APKs, opened native activities, captured real portrait/landscape initial UI, and verified receiver service was stopped (25/25 native steps). Earlier emulator phone UI QA additionally rejected missing/invalid address. Neither run verifies real-TV pairing or transfer. V5 is not packaged or device-tested. No real network-egress test yet. This command does not repeat Android compile or build signing; each sanitized source stage must independently verify the exact source assertions before publication. Executing the portable orchestration script is a separate verification.

[Real-device matrix](REAL-DEVICE-TESTING.md) (pending).

