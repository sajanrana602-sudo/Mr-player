# In-app GitHub updater

Repo bound: https://github.com/sajanrana602-sudo/Mr-player
(OWNER/REPO constants in `app/src/main/java/com/sajanrana/mrplayer/updates/UpdateManager.kt`)

Flow:
- On entering Settings, `UpdateCard` calls GitHub `/releases/latest`.
- If the release tag is newer than `BuildConfig.VERSION_CODE` (currently 10001),
  a card appears at the very bottom of Settings with **Update Now** and
  **Update Later**.
- The first `.apk` asset in the release is downloaded to `filesDir/updates/`
  and installed through the existing FileProvider authority
  (`${applicationId}.fileprovider`).
- "Update Later" stores the tag in SharedPreferences; the card stays hidden for
  that tag until a newer release appears.
- Network/parse failures render nothing — app remains fully usable offline.

Release tag format expected: `v1.0.2` / `1.0.2` → code 10002 (major*10000 +
minor*100 + patch). Bump `versionCode` in app/build.gradle.kts when publishing.
Required permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) and FileProvider
`files-path` rule are already in the manifest / diag_file_paths.xml.
