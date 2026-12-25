# H00K Photos Cloud

**Created by Mickael Morice (MikeTef).**  
Android photo picker integration for Nextcloud through Android's Storage Access Framework (SAF). A small, independent, read-only experimental app.

[Documentation française](README.fr.md) · [License (MIT)](LICENSE) · [Privacy](PRIVACY.md)

## Why?

When an Android application uses the system photo picker, remote photos normally appear only through an eligible cloud media provider. H00K Photos Cloud uses the folder that you explicitly select in the existing Nextcloud Android app. It presents its photos and folder-based virtual albums to Android, without modifying Nextcloud, installing a server plugin, or requesting a second Nextcloud login.

- No network permission of its own; Nextcloud handles the existing connection.
- No broad storage permission; a persistent, read-only folder grant is requested.
- No bulk image download: a private metadata catalog is indexed; previews and originals are opened on demand.
- Albums are virtual (one aggregate album, plus folders named with their relative paths). Android's album view is flat.
- Java only, no third-party runtime libraries.

## Status: experimental beta (v0.3)

The app is **not an officially approved Google or Nextcloud product**. Android restricts which apps may be cloud media providers; a one-time ADB configuration is needed on supported devices. This may not work on every Android build.

Verified on a Samsung Galaxy S21 Ultra / Android 14: provider activation, Nextcloud folder enumeration, album names, and cover thumbnails in v0.2. The v0.3 code corrects the album-filter cursor metadata type required by Android. The complete album contents and actual attachment flow still need device confirmation. No claim is made that this beta works on all devices.

## Build locally

Install Android SDK Platform 34, JDK 17 and Gradle 8.7. Open the project in Android Studio, or run:

```sh
gradle assembleDebug
```

The Gradle project is configured for Android Gradle Plugin 8.5.2. The beta was originally compiled using SDK 34 tools directly; the Gradle setup is provided for community builds and requires validation in a Gradle-enabled environment. Debug builds use your own local debug signing key. Never publish or reuse another person's private signing key.

## Setup

1. Install the app on Android 13+ (tested target Android 14).
2. Open it and choose a small test folder in Nextcloud through the Android folder picker. Only select a folder you want exposed in the system photo picker.
3. Refresh the catalog; confirm the photo count.
4. If H00K is not offered under Android's cloud media app settings, see [ADB activation](ACTIVATION.md). The user must explicitly authorize the selected provider.
5. In the photo picker, open Albums → Nextcloud or a folder album. Test selecting a nonprivate image in an unsent draft first.
6. Refresh the catalog when cloud files change. Use Remove folder access to revoke the app's grant.

## Limitations

Photos only, no dedicated video support. The beta caps indexing at 15,000 photos and 50,000 entries; select a smaller folder if needed. The photo order uses source modification dates if capture dates are not exposed by SAF. Some Nextcloud versions or configurations may not expose folder-tree selection. Android may deselect a custom provider after app updates. Provider permission does not imply a successful thumbnail or original-file transfer.

Please report device model/Android version, beta version and which step fails: folder selection, index count, album display, previews or attachment. Do not upload private photographs, access tokens, server URLs, or logs containing personal filenames.

## Attribution and license

Project creator: **Mickael Morice (MikeTef)**. Built and tested collaboratively with Émilie H00K. MIT licensed; the copyright and permission notice must be retained in copies or substantial portions. This project is independent and is not affiliated with Nextcloud GmbH, Samsung or Google.
