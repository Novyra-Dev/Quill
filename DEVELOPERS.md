# Developer notes for Quill

## Release signing
The private key is never in the repository. Add the repository secrets `KEYSTORE_B64` (`base64 -w0 novyra.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. With the same key on every build, a new APK installs over the old one as an update. Never change the key after people installed the app: Android refuses to update an app signed with another key.

Without the secrets the build uses the debug key and the workflow does not publish a release.

## Releases
The workflow publishes the signed APK to the GitHub Release `v<versionName>` on every push to `main`/`master`. Raise `versionName` and `versionCode` in `app/build.gradle.kts` for a new release.
