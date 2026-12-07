# Quill

Your quotes. Your thoughts. Offline.

Save quotes from books, movies and series with their source and your own reflection.

## Features
- **Save from any app**: share text to Quill, or select text and choose Quill. A line like `"Quote" — Author` is split for you.
- **Library**: search by text, author, source, note or tag. Filter by tags and favourites.
- **Quote card**: share a quote as an image in four styles (Dark, Light, Gold, Black), with preview. Works with Arabic and English text.
- **Quote of the day**: shown on Home, with an optional daily notification.
- **Random quote, sorting and themes**: dark and light themes follow your phone.
- **Backup**: export all quotes to one JSON file (importing adds new quotes and skips duplicates), or to a readable Markdown file.

## Privacy
No account, no ads and no INTERNET permission. CI fails the build if one is added. See [PRIVACY.md](PRIVACY.md).

## Download

[![Latest release](https://img.shields.io/github/v/release/Novyra-Dev/quill?label=latest%20APK&logo=android&color=3DDC84)](https://github.com/Novyra-Dev/quill/releases/latest)

- **If a release exists** (the badge above shows a version): download [`quill.apk`](https://github.com/Novyra-Dev/quill/releases/latest/download/quill.apk) from the [latest release](https://github.com/Novyra-Dev/quill/releases/latest) and open it.
- **If there is no release yet**: open the [Actions](https://github.com/Novyra-Dev/quill/actions/workflows/build.yml) tab, open the latest successful run, and download the `quill-apk` artifact (a zip that contains `quill.apk`). Unzip it and open the APK.

Android may ask you to allow installing from your browser or file manager.

**Updating:** every build is signed with the same key, so a new APK installs over the old one as an update. Your data stays. Do not uninstall first. (An APK built before the key was fixed was signed with a different key. Remove that one once, then future updates install normally.)

Quill has no cloud backup, so uninstalling deletes your quotes. Export a backup first if you ever have to uninstall.

## Build

Push to GitHub. The workflow in `.github/workflows/build.yml` installs JDK 17 and Gradle 8.9, runs the checks and unit tests, builds a signed APK, uploads it as the `quill-apk` artifact and publishes it to the GitHub Release `v<versionName>`.

To build locally you need JDK 17, the Android SDK (platform 35) and Gradle 8.9 (there is no Gradle wrapper in the repo): `gradle :app:assembleRelease`. The APK is created in `app/build/outputs/apk/release/`.

**Signing:** the private key is not in the repository. Add these repository secrets (Settings > Secrets and variables > Actions): `KEYSTORE_B64` (the keystore as base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Use the same key in every build and never change it once people have installed the app. Without the secrets the build still works, but it is signed with a temporary debug key and no release is published.

Developer notes are in [DEVELOPERS.md](DEVELOPERS.md).

## License
MIT. See [LICENSE](LICENSE).

From Novyra.
