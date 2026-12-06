# Quill

Your quotes. Your thoughts. Offline.

Save quotes from books, movies and series with their source and your own reflection. No account, no ads, no INTERNET permission (CI fails the build if it ever gets one).

## Features
- **Save from any app**: share text to Quill, or select text and choose Quill. `“Quote” — Author` is split for you.
- **Library**: search (text, author, source, note, tags), tag filters, favourites.
- **Quote card**: share a quote as a picture in four styles (Dark, Light, Gold, Black), with preview; works with Arabic and English text.
- **Quote of the day** on Home, random quote button, and sorting.
- **Quote of the day**: an optional daily notification with a random quote from your library.
- **Backup**: export all quotes to one JSON file (importing adds new quotes and skips duplicates), or to a readable Markdown file.
- Dark and light themes follow the phone.

## Build
Push to GitHub. The workflow runs the unit tests and builds a debug and a release APK (both installable).
Optional fixed signing key: secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without it the debug key signs both APKs, so a new build only installs over an old one if that old one came from the same key (otherwise uninstall first; export a backup before).

From Novyra.
