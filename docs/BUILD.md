# Build and release (draft)
    
Independent public package IDs: `org.lumalan.phone`, `org.lumalan.tv` (both candidate 0.1.0-dev). Requires JDK 17, Android SDK platform 35, Android Gradle Plugin 8.8.2 and Gradle 8.10.2. Reference: [Android AGP 8.8 release notes](https://developer.android.com/build/releases/agp-8-8-0-release-notes). No developer-specific paths or signing material. Build-time dependency downloads are distinct from the runtime LAN-only requirement.

An official Gradle wrapper is not yet present; after verifying the official Gradle distribution and checksum, the intended standard commands are:

```sh
gradle wrapper --gradle-version 8.10.2
./gradlew :phone:assembleDebug :tv:assembleDebug
```

The independently verified public release will need a new project-authorized offline signer, not the private app signer. Publish both APKs with IDs, version codes/names, certificate SHA-256, APK SHA-256 and tested-device compatibility. Never commit keystores, credentials, private APKs, local.properties, or private history.

V6b completed Android API 35 resource/Java compile (6/6 steps; TV24 and phone26 sources including generated R), 89 host and 59 static checks on the frozen source. V6b is not packaged or device-tested. Real Android receiver lifecycle and accessibility remain pending. Earlier V4 completed offline DEX/alignment and all 37 internal QA build/sign verification steps. A public/release key has not been generated. Both earlier V4 QA APKs were installed and opened on a clean Android 14 phone emulator (25/25 native screenshot-run steps), with no receiver service start or pairing. The preceding build additionally rejected missing/invalid pairing address in phone UI. Physical-TV, real pair/transfer/egress tests remain pending. No public binary release.

