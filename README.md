<p align="center"><img src="docs/images/prototype-logo.png" width="116" alt="LumaLAN TV logo"></p>

# LumaLAN TV

**Your phone. Your TV. Your local network.**

A local-network TV remote project aiming for comprehensive TV control from your phone: navigation, media, Live View, removable storage and wallpaper. The current LumaLAN source preview implements secure local file/video/photo transfer, verified Downloads, built-in player controls and Android media volume. Broader controls are planned, not yet included. No account, cloud storage, Internet relay, or root access in the current preview.

[العربية](README.ar.md) · [Türkçe](README.tr.md) · [Installation](docs/INSTALL-THREE-LANGUAGES.md) · [Security](docs/SECURITY.md) · [Build](docs/BUILD.md)

## Phone remote and physical TV — original private prototype

**Real owner-approved screenshots of the original private TV Remote prototype.** The first row shows the phone remote beside the physical TV home screen; the lower row shows media and additional remote tools. These are design references, not screenshots of the current LumaLAN public source preview. Power/restart, SmartTube/VLC, system navigation, wallpaper, remote typing, Live View and memory cleanup shown here are not implemented in the public source preview. Third-party app marks identify the apps on the prototype TV and imply no affiliation.

<table>
<tr>
<td align="center"><strong>Phone — main remote and navigation</strong></td>
<td align="center"><strong>Physical TV — original prototype home</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/prototype-navigation.png" width="270" alt="Phone — main remote and navigation"><br>Navigation, power and app shortcuts in the private prototype.</td>
<td align="center"><img src="docs/images/screenshots/prototype-physical-tv.png" width="540" alt="Physical TV — original prototype home"><br>Real physical TV home screen; private location redacted.</td>
</tr>
</table>

<table>
<tr>
<td align="center"><strong>Phone — media and text controls</strong></td>
<td align="center"><strong>Phone — transfer tools and wallpaper</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/prototype-media.png" width="270" alt="Phone — media and text controls"><br>Volume, playback, remote text and link controls in the prototype.</td>
<td align="center"><img src="docs/images/screenshots/prototype-tools.png" width="270" alt="Phone — transfer tools and wallpaper"><br>Live View, video/files/photos and wallpaper options in the prototype.</td>
</tr>
</table>


![LumaLAN local-network architecture](docs/images/architecture.svg)

> **Development preview — MIT source.** V6b adds an owner-bound, serialized receiver lifecycle, localized status and manual stop retry; it passed 89 host, 59 static and both Android resource/Java compile checks. It retains the V5 transfer-result feedback fix. The earlier V4 builds passed internal QA build verification and provided the two real initial screens below, captured on a clean Android 14 emulator. V6b receiver-only internal ephemeral QA was subsequently built and verified (19/19 steps), but no V6b device test completed and no V6b phone QA or public APK exists. V7b improves the portable Java 17 setup: all nine resolver tests and 89 Java/59 static assertions ran on Windows with JDK 21 targeting Java 17. The native results passed; an external PowerShell verification wrapper failed afterward, and independent raw verification confirmed all results. Linux execution remains untested. Actual Android service lifecycle, D-pad and TalkBack behavior remain unverified. Actual physical TV pairing, file transfer, network-egress validation and device compatibility remain pending. Public APK downloads and a stable release signer are not available yet.

## Features and current boundaries

| Feature | What the candidate does | Verification status |
|---|---|---|
| Receiver lifecycle | Serialized start/stop, owner-specific shutdown, meaningful localized status and explicit Stop retry | Host/source verified; actual Android service behavior pending |
| Pairing | Physical TV fingerprint and eight-digit one-time code; scoped grants; individual revocation | Host/source verified; actual pairing pending |
| Files | Save selected local files to TV Downloads, preserve safe original filename, collision-safe naming | Host/source verified; actual transfer pending |
| Show | Save supported photos/videos, verify length and SHA-256 with destination readback, then open the built-in viewer if the receiver screen is visible | Host/source verified; real playback pending |
| File integrity | Direct owned pending Downloads write, independent readback, publish only after authenticated verification | Host tests; Android storage/device verification pending |
| Controls | Media volume, play/pause and ±10 seconds for the built-in LumaLAN viewer | Host/source verification; actual device behavior pending |
| Widget | Five quick controls available when a supported pairing exists | Candidate source; host/device behavior subject to Android restrictions |
| Languages | English, Arabic and Turkish; RTL and accessibility labels | Resource/source compile verified; actual multilingual and TalkBack QA pending |
| Local-only networking | Same private Wi-Fi/Ethernet, exact pinned TLS, no DNS/cloud/telemetry/VPN/cellular fallback | Source checks passed; isolated network-egress observation pending |

**Not implemented:** third-party player/system-wide navigation, system power control, closing other apps, remote shell, automatic permission grants, iOS or cloud providers. This is not a LocalSend protocol implementation and is not advertised as compatible with LocalSend.

## Compatibility and network setup

| Requirement | Phone | TV |
|---|---|---|
| Platform | Android 8+ (API 26+) | Android TV 10+ (API 29+) |
| Target SDK | API 35 | API 35 |
| Package | org.lumalan.phone | org.lumalan.tv |
| Network | Same private IPv4 Wi-Fi/Ethernet LAN | Same private IPv4 Wi-Fi/Ethernet LAN |
| Pairing | Manual numeric address, displayed TV ID and code | Start receiver; physical permission consent |
| Root / ADB | Not required for normal installation | Not required for normal installation |
| Actual compatibility | V4: clean Android 14 emulator installed/opened; unpaired UI verified | V4: receiver app installed/opened in landscape on a phone emulator; physical TV and OEM matrix pending |

Minimum versions are build configuration limits, not verified support for every device.

| Local TCP port | Purpose |
|---|---|
| **18080** | Read-only signed identity proof. No approval code, bearer or file payload. |
| **18443** | Certificate-pinned TLS for pairing, scoped commands and transfers. |

Use matching phone and TV builds. Ports are local-only, not exposed to the Internet. If occupied, the receiver fails closed rather than stopping another app. No legacy-port fallback or port forwarding.

## Quick start

1. When an official release is available, download both APKs from the project's release page and verify published SHA-256 and signing-certificate digest. **No public APK is available yet.**
2. Install the TV app using a trusted local APK installer; temporarily approve install-from-this-source only if necessary. Open LumaLAN TV and select **Start local receiver**.
3. Install the phone app. Connect both devices to the same private Wi-Fi or Ethernet network. Do not use VPN/cellular fallback.
4. On TV, select required scopes (Files, Save/show media, or volume and built-in playback controls), then open one-time pairing.
5. Enter the displayed numeric TV IPv4 address, 16-character TV ID and eight-digit approval code on the phone. Confirm physically. You can revoke one or all grants on the TV.
6. Use Files to save only, or Show to save and view supported media. Wait for a verified receipt; 100% bytes alone does not mean the file is published.
7. Restart the receiver manually after TV reboot. A changed TV address needs a new physical pairing. Keep the receiver setup screen visible for automatic display after transfer.

[Full three-language installation guide](docs/INSTALL-THREE-LANGUAGES.md)

## Privacy and security

| Data/action | Handling |
|---|---|
| Accounts and cloud | Not required; no account, telemetry or remote relay designed into runtime. |
| Pairing | TV opens consent; phone verifies displayed identity, signed endpoint binding and certificate pin before sensitive operations. |
| Permissions | Only explicitly scoped transfer/control grants. TV stores grant hashes; phone encrypts credentials with Android Keystore. |
| Files | Local system providers for explicitly selected URIs; unknown/cloud sources rejected. Verified bytes saved on selected TV only. |
| Network | Private numeric same-LAN endpoint, no external DNS/URL, proxy, redirect or VPN/cellular fallback. |
| Cleanup | Cancels/failures affect only owned pending files; published files retained even if playback fails. |
| Public claims | Runtime no-egress design is source-audited; actual isolated network capture remains a release gate. |

[Detailed security design and disclosure](docs/SECURITY.md) · [Architecture](docs/ARCHITECTURE.md)

## Roadmap toward full TV control

| Planned group | Safe direction |
|---|---|
| USB / removable media | TV-selected file or folder, read-only scoped access and local playback; device support must be verified. |
| Remote navigation and app control | Explicitly approved semantic navigation and supported app/media APIs; no raw shell or unrestricted input. |
| Live View | Fresh physical capture consent, bounded local authenticated stream, no recording or protected-content bypass. |
| Wallpaper | Locally selected verified image and TV approval; system wallpaper only where supported. |

All groups are planned, subject to hardware and permission compatibility. The current preview is not a full-system remote yet.

## Earlier public-source QA screens (verification only)

| Phone | TV receiver |
|---|---|
| Select local files, pair with a TV displayed identity, choose Files or Show, use supported controls and the quick-control widget. | Start the receiver, approve one-time pairing and access scopes, save verified transfers, optionally display supported media, revoke individual phones. |

<table>
<tr>
<td align="center"><strong>Phone — unpaired initial screen</strong></td>
<td align="center"><strong>TV receiver app — landscape emulator preview</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/phone-v4-api34.png" width="270" alt="Phone — unpaired initial screen"></td>
<td align="center"><img src="docs/images/screenshots/receiver-v4-api34.png" width="540" alt="TV receiver app — landscape emulator preview"></td>
</tr>
</table>

Actual screenshots captured from the earlier V4 QA APKs on a clean Android 14 emulator. Receiver was stopped and pairing was not started. The landscape receiver preview is **not a physical Android TV** or proof of successful transfer. [Capture details](docs/images/screenshots/README.md).

## Verified development status

| Check | Latest verified result |
|---|---|
| Host behavior assertions | **89/89 passed (V6b)** |
| Static source contracts | **59/59 passed (V6b)** |
| Android API 35 resource and Java compile | Both V6b applications passed (6/6 native steps) |
| Offline internal QA build/signature verification | **37/37 native steps passed (V4)**; V6b receiver-only internal QA **19/19**; no V6b phone QA or public APK |
| Previous build on clean Android 14 phone emulator | Installed exact QA APK, opened Main, unpaired controls disabled, missing/invalid address rejected |
| V4 emulator screenshot verification | Both exact QA APKs installed and opened; actual 1080×1920 phone and 1920×1080 receiver captures; 25/25 native steps passed |
| Current real device matrix | Pending; no actual TV pairing, transfer, device egress or broad compatibility claimed |
| Public release signer / APK downloads | Not available; internal ephemeral QA signatures are not release artifacts |

### Troubleshooting

| Situation | What to check |
|---|---|
| TV cannot be found | Both devices on the same selected private IPv4 LAN; receiver manually started; correct numeric address. |
| Pairing rejected | Check the exact displayed 16-character identity and eight-digit code; reopen local approval if expired. Never bypass pin verification. |
| Receiver cannot start | Ports 18080 and 18443 may be busy; do not stop unrelated applications without authorization. |
| Transfer appears complete, no success yet | Wait for destination verification/publication; avoid resending until status is clear. |
| File saved but not displayed | Keep TV receiver screen visible; unsupported media format or display policy may prevent playback. The saved file remains. |
| Other player's controls do not work | Supported controls target only the built-in LumaLAN viewer; no full-system or external player control. |
| IP address changed | Restart receiver and perform a new physical pairing. |

## Build, contribute, and verify

- [Build instructions](docs/BUILD.md): JDK 17, Android SDK 35, AGP 8.8.2, Gradle 8.10.2. Official wrapper not included yet.
- [Testing](docs/TESTING.md): run portable host assertions with Python 3 and JDK; no Android/network access.
- [Real-device acceptance matrix](docs/REAL-DEVICE-TESTING.md): release gates and limitations.
- [Agent/contributor instructions](AGENTS.md): local-only architecture, exact file integrity and privacy constraints.
- [License and notices](docs/LICENSE-STATUS.md): project code and original assets under MIT; SDK and future third-party dependencies retain their own terms.

## License

[MIT](LICENSE) · Copyright (c) 2026 ALBISKAR.
