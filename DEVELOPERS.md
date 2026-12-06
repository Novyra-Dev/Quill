# Developer notes for Quill

## Release signing
Optional fixed signing key via repository secrets: `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

Without these secrets the debug key signs both APKs. A new build installs over an old one only if the old one was signed with the same key. Otherwise uninstall first, and export a backup before you do.
