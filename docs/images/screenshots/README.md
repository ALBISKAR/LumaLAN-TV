# Actual screenshots — development preview

Captured 2026-12-26 from the latest fixed-port V4 internal QA Android applications (0.1.0-dev, versionCode 1) on an isolated clean Android 14 (API 34) generic phone emulator. The receiver view was rendered landscape on this emulator, **not on a physical Android TV**. Airplane mode was enabled before installation; Wi-Fi and data were disabled. Both exact QA app packages installed and their Main activities opened. No receiver service start, pairing, transfer or real network-egress test occurred.

| Image | App | Resolution | Capture SHA-256 |
|---|---|---:|---|
| [phone-v4-api34.png](phone-v4-api34.png) | org.lumalan.phone, unpaired initial screen | 1080×1920 | 803134782662EE5A26572CDE4019176320309D616894ACAA53B053E573A16CB7 |
| [receiver-v4-api34.png](receiver-v4-api34.png) | org.lumalan.tv, initial receiver stopped, landscape phone emulator | 1920×1080 | 05ACDC3744D283D2EB3F2ABD557B2B49C3FAF23950BA72B776B20B7631D2B55E |

Both PNGs are original raw emulator screenshots, not mockups. Visual review found no personal account, private address, device ID, approval code or user media. PNG chunk review found only standard image/color/pixel chunks (IHDR, sRGB, sBIT, IDAT, IEND), no textual or private metadata; bytes were copied unchanged. Generic emulator status bar remains visible. Screenshots show initial setup, not a paired or functional TV connection.

Host/source/build verification and limited emulator installation are development evidence; physical TV compatibility, pairing, verified transfers, LAN-only egress and stable release remain pending.

## Original private prototype reference gallery

The following images are actual owner-provided phone screenshots from the original private TV Remote project. They are not current LumaLAN TV app screenshots; they include additional system and third-party remote-control features not present in the public source preview. Only top system status and bottom navigation bars were cropped; app controls are unchanged. The additional physical TV image below is separately owner-approved; it is from the private prototype, not a public LumaLAN device test.

| Image | Output resolution | SHA-256 |
|---|---:|---|
| [prototype-navigation.png](prototype-navigation.png) | 1080×2177 | 08C3C7A84AD53898114CDF457D6220EDF69D0DB33518BCF926FCEF7B6890ECEE |
| [prototype-media.png](prototype-media.png) | 1080×2177 | EDC2C377BE20B8BC2D91B18B8B7366402E3904B963C52CF8F4D0205E107683FA |
| [prototype-tools.png](prototype-tools.png) | 1080×2177 | 3A3421276C31A3205197D7FEAEEFD6F98BAEF4FD05D7F419BF6E81359C4DF1A8 |
| [prototype-physical-tv.png](prototype-physical-tv.png) | 1280×720 | AB76D8135B069B75A92F2DA77BE9AC8414AB51DD58063D5D86CC96EB135A6EB3 |

The physical TV screenshot is the owner-approved redacted image; the raw capture is excluded. It shows the private prototype home screen, not a paired public LumaLAN preview or verified feature. Visible third-party marks identify installed apps, without affiliation. Owner asked to keep the repository private pending review.
