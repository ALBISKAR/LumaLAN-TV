# Test and release checklist (draft)

1. Exact source manifest and secret/asset/license checks; dependency provenance, no private files/history. Verify production endpoint inventory against allowed routes and runtime egress restrictions.
2. Host tests: numeric LAN/prefix allowlist; public IP/DNS/proxy/redirect/VPN/cellular rejection; scoped pairing expiration/identity/grant/revoke/replay; malformed headers/body limits; unauthorized/wrong-purpose/wrong-device no mutation; cancel/timeout/lost ACK; per-file idempotence/collision/zero-byte/truncated/mismatch; direct one-write, fsync, independent SHA readback and no duplicate; explicit save-only vs save-show; supported/unsupported control and actual honest receipts.
3. Full Android compile, instrumented permission checks and real clean Android TV/phone matrix. Test at minimum/API baseline and current Android versions. Verify install, first pairing, manual re-pair after DHCP changes, receiver restart and stored grants after reboot, revoke, source selection, actual file hash and playback after commit; no active third-party app interruption. Run no test on personal media.
4. Network evidence: controlled LAN-only synthetic network captures/counters or emulator network monitor without user traffic; confirm no DNS/external destinations/cloud telemetry/resource loads. Negative wrong-network tests.
5. Accessibility and visuals: Arabic RTL and English/Turkish LTR, TalkBack labels, visible keyboard focus, screen sizes, offline/unsupported actions. Actual images captured on isolated clean synthetic devices with no user data, not illustrative screenshots of a private device.
6. Signed APK artifact package/version/signer/alignment/checksums and exact signed payload. Real supported OS/device list. Review before release. Host tests alone do not certify actual TV behavior.

## Portable host checks

Install Python 3 and a local JDK 17 or newer. JAVA_HOME, if set, must point to one valid JDK containing both java and javac; invalid or empty JAVA_HOME fails rather than silently selecting another installation. If JAVA_HOME is not set, put javac on PATH; the runner resolves its canonical sibling java and checks both versions match and are at least 17. It compiles against Java 17 APIs with --release 17, and removes inherited JVM option injection/classpath variables from its own child environment only. The nine independent resolver tests use temporary fake paths and do not launch JDK tools. PATH batch files and noncanonical java/javac targets are rejected.

Windows PowerShell:

```powershell
py -3 -B checks\test_jdk_resolver.py
py -3 -B checks\run_host_checks.py
```

Linux:

```sh
python3 -B checks/test_jdk_resolver.py
python3 -B checks/run_host_checks.py
```

Resolver results are separate from the existing 89 Java and 59 static assertions. V7b was executed on Windows: nine deterministic resolver tests passed. The portable Python orchestrator selected matched JDK 21 and compiled with Java 17 target; native exit 0 and exact 89 Java + 59 static assertions in the raw output were independently verified. The outer PowerShell verification wrapper failed afterward on a reserved variable name; its failure is retained, not counted as a pass. Kernel-owned job had zero remaining processes and the independently inspected empty temporary directory was cleared. No Linux execution or device/network test is claimed.

The runner builds pure Java fixtures in an OS temporary directory, checks exact 89 host and 59 static assertion IDs, then cleans its own output. It does not contact Android, a device or the network. V5 passed all 70 host and 48 static checks in the frozen source, including the new transfer-result feedback state; both Android API 35 resource/Java compiles passed (6/6 steps). The separate sanitized V5 stage also passed the same 70 host and 48 static assertions through three direct native invocations, with exact source pins preserved. The portable orchestration script was source-reviewed, but its V5 end-to-end invocation was not verified: an external test wrapper failed before producing assertion output. No orchestration pass is claimed. Earlier V4 passed 37 offline internal QA build/sign verification steps. The V4 clean Android 14 emulator screenshot run installed exact phone and receiver APKs, opened native activities, captured real portrait/landscape initial UI, and verified receiver service was stopped (25/25 native steps). Earlier emulator phone UI QA additionally rejected missing/invalid address. Neither run verifies real-TV pairing or transfer. V5 is not packaged or device-tested. No real network-egress test yet. This command does not repeat Android compile or build signing; each sanitized source stage must independently verify the exact source assertions before publication. Executing the portable orchestration script is a separate verification.

[Real-device matrix](REAL-DEVICE-TESTING.md) (pending).


V6b adds serialized receiver owner/generation lifecycle and stable localized status. Direct frozen-source tests V01–V19 and S40–S50 passed alongside all earlier assertions (89 host and 59 static total), and both API35 resource/Java compiles passed (6/6 native steps). Final sanitized stage retains exact executable and test bytes; only documentation differs. The portable orchestrator has not been executed end-to-end for V6b. The foreground notification is deliberately neutral until local status is opened. V6b receiver-only ephemeral QA was built/verified (19/19); single-guest run stopped before boot/offline proof or APK install, so no actual device validation. Earlier V5/V4 results remain separate. Real Android service lifecycle, LAN binding, screen reader behavior and egress remain unverified.
