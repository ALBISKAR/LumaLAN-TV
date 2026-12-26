# Build and release (draft)
    
Independent public package IDs: `org.lumalan.phone`, `org.lumalan.tv` (both candidate 0.1.0-dev). Requires JDK 17, Android SDK platform 35, Android Gradle Plugin 8.8.2 and Gradle 8.10.2. Reference: [Android AGP 8.8 release notes](https://developer.android.com/build/releases/agp-8-8-0-release-notes). No developer-specific paths or signing material. Build-time dependency downloads are distinct from the runtime LAN-only requirement.

An official Gradle wrapper is not yet present. Install a verified Gradle 8.10.2 distribution, set JAVA_HOME to a local JDK 17 and ANDROID_HOME to a local Android SDK with platform 35. Independently obtain and verify the official Gradle 8.10.2 binary distribution SHA-256; set GRADLE_DIST_SHA256 to that verified value before generating a wrapper. This project does not supply an invented checksum or a prebuilt wrapper. These are intended contributor setup commands, not an executed V7 Gradle build.

Windows PowerShell (in this project directory, after setting the environment variables above):

```powershell
gradle --version
gradle wrapper --gradle-version 8.10.2 --distribution-type bin --gradle-distribution-sha256-sum "$env:GRADLE_DIST_SHA256"
.\gradlew.bat :phone:assembleDebug :tv:assembleDebug
```

Linux shell (same prerequisites):

```sh
gradle --version
gradle wrapper --gradle-version 8.10.2 --distribution-type bin --gradle-distribution-sha256-sum "$GRADLE_DIST_SHA256"
./gradlew :phone:assembleDebug :tv:assembleDebug
```

The wrapper may download the verified Gradle distribution and build dependencies; this is distinct from application runtime. Do not add personal SDK paths, generated APKs or signing material to the repository.

The independently verified public release will need a new project-authorized offline signer, not the private app signer. Publish both APKs with IDs, version codes/names, certificate SHA-256, APK SHA-256 and tested-device compatibility. Never commit keystores, credentials, private APKs, local.properties, or private history.

V6b completed Android API 35 resource/Java compile (6/6 steps; TV24 and phone26 sources including generated R), 89 host and 59 static checks on the frozen source. V6b receiver-only internal ephemeral QA was subsequently built and verified (19/19 native steps, temporary signer removed); no V6b phone QA package or stable/public APK. The single generic receiver emulator attempt stopped before boot completion, offline proof or installation. Real Android receiver lifecycle and accessibility remain pending. V7b changes only the portable host runner and documentation, not Android runtime code. Windows execution used matched JDK 21 and Java 17 compilation target, with nine resolver checks and native 89/59 results independently verified; the outer verification wrapper failed afterward and is not recorded as successful. No Linux execution or V7b Gradle build was performed. Earlier V4 completed offline DEX/alignment and all 37 internal QA build/sign verification steps. A public/release key has not been generated. Both earlier V4 QA APKs were installed and opened on a clean Android 14 phone emulator (25/25 native screenshot-run steps), with no receiver service start or pairing. The preceding build additionally rejected missing/invalid pairing address in phone UI. Physical-TV, real pair/transfer/egress tests remain pending. No public binary release.

