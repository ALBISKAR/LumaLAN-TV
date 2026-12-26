# Actual screenshots — development preview

Captured 2026-12-26 from the latest fixed-port V4 internal QA Android applications (0.1.0-dev, versionCode 1) on an isolated clean Android 14 (API 34) generic phone emulator. The receiver view was rendered landscape on this emulator, **not on a physical Android TV**. Airplane mode was enabled before installation; Wi-Fi and data were disabled. Both exact QA app packages installed and their Main activities opened. No receiver service start, pairing, transfer or real network-egress test occurred.

| Image | App | Resolution | Capture SHA-256 |
|---|---|---:|---|
| [phone-v4-api34.png](phone-v4-api34.png) | org.lumalan.phone, unpaired initial screen | 1080×1920 | 803134782662EE5A26572CDE4019176320309D616894ACAA53B053E573A16CB7 |
| [receiver-v4-api34.png](receiver-v4-api34.png) | org.lumalan.tv, initial receiver stopped, landscape phone emulator | 1920×1080 | 05ACDC3744D283D2EB3F2ABD557B2B49C3FAF23950BA72B776B20B7631D2B55E |

Both PNGs are original raw emulator screenshots, not mockups. Visual review found no personal account, private address, device ID, approval code or user media. PNG chunk review found only standard image/color/pixel chunks (IHDR, sRGB, sBIT, IDAT, IEND), no textual or private metadata; bytes were copied unchanged. Generic emulator status bar remains visible. Screenshots show initial setup, not a paired or functional TV connection.

Host/source/build verification and limited emulator installation are development evidence; physical TV compatibility, pairing, verified transfers, LAN-only egress and stable release remain pending.
