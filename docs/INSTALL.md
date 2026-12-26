# Installation (draft)

The configured project package IDs are org.lumalan.tv and org.lumalan.phone. There is no public APK or stable release signer today: only internal ephemeral QA exists, and real Android TV/phone verification remains pending. These steps apply when matching approved signed APKs are available. Never install an APK received from an unrelated source.

1. Download the TV APK and phone APK from the verified project release. Compare SHA-256 with the published checksum manifest.
2. On Android TV, allow the chosen trusted local file installer to install this APK if needed; disable that installer permission afterward if desired. Open LumaLAN TV normally. Do not enable debugging, grant root, replace HOME or use ADB as part of setup.
3. Install and open the Android phone APK. Both devices must be on the same connected Wi-Fi/Ethernet LAN. Start the receiver on the TV, open pairing, enter its displayed numeric LAN address, verify the TV-displayed fingerprint and enter its one-time code.
4. Approve only the scopes you want: file save, save/show, supported media/volume control. Credentials persist per paired identity. Revoke the phone’s displayed pairing ID or all pairings locally on the TV.
5. Select files from Android's picker/share menu. Choose Files (save only) or Show (save then view supported media). Wait for verified completion; network progress at 100% is not final publication.

Proposed minimum: Android TV 10+ and Android phone 8+. Real compatible versions/OEMs will be listed after actual tests. No iOS support. Only volume and the built-in viewer’s controls are implemented; no third-party app control or background-app closing.

This preview requires manual receiver start after reboot, and a new physical pairing after a DHCP address change. The TV setup screen must be visible for automatic display. Files remain saved if display is unavailable. Android 15 may time-limit the receiver service. Cloud/unknown content providers are rejected.

Troubleshooting: same network, active TV receiver, correct device identity, enough local storage, and current compatible builds. If the identity changes, do not bypass verification. No Internet access or port forwarding is required; never expose receiver ports to the public Internet.

Matching phone and TV builds must have local TCP 18080/18443 reachable on same LAN. If occupied, receiver fails closed; never stop another app or open port forwarding.
