# Agent instructions for LumaLAN TV — public edition draft

This document is for contributors and coding assistants. It gives engineering constraints, not authorization to access devices or publish changes.

- Work only in the independent public project checkout. Never copy private source history, signed private APKs, signing keys/passwords, user addresses, saved pairings, app data, real media filenames, device IDs or screenshots.
- Runtime traffic must remain on the explicitly selected connected Wi-Fi/Ethernet LAN and exact numeric peer endpoint. No DNS hostname targets, Internet APIs, telemetry, accounts, proxies, redirects, cloud storage, external resources, arbitrary URL fetches or fallback to cellular/VPN. Do not accept untrusted discovered identity as authorization.
- Keep local TV-initiated pairing, physical fingerprint/code verification, pinned TLS and per-purpose authorization; no credentials over plaintext HTTP; exact route/method/body limits; no replay, generic shell, root, ADB, hidden APIs, permission grants or launcher replacement.
- File transfer: use the single authenticated upload engine, exact selected URI, bounded streaming, digest/length checks, durable pending Downloads publication, independent read-back, collision safety, canceled owned pending only; no second full file write, duplicate uploads, unrelated deletion or 100%-equals-success claim.
- Display only explicit supported image/video after verified publication. No unsolicited playback, content metadata logging, or screen capture.
- Implement standard public Android APIs. Exclude essential/system/foreground/media/transfer applications; unsupported capability must fail closed.
- Use English, Arabic, Turkish resources, RTL/LTR layouts, accessible controls and TalkBack labels. Never infer that Android TV OEMs or Android versions work without real verification.
- Freeze source and exact assertions before runtime. Keep old failure evidence. Build/test under the team's resource and device-authorization boundaries; no actual device activity without authorization. Host tests are not device tests. Internal transfer child results must return to Main without inferring success from RESULT_OK, remain independently visible, announce accessibly, block duplicate launch and never let stale timers hide a new result.
- The project source and original assets use the MIT License (LICENSE, Copyright (c) 2026 ALBISKAR). Preserve the notice, respect third-party licenses separately, and never presume rights to redistribute unrelated software.
- Never commit a signing key, password, SDK installation, generated APK, local path/IP, debugging dumps or user files. Public release signing material is independent and kept outside the repository.
- Do not publish, push or create a release until the exact sanitized source/asset/license/test/release manifest has been approved. Report actual evidence and known limitations.
