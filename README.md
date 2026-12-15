# مواقيت الصلاة — Prayer times for Android

An offline prayer-times app for Android, free and open source, published here as ongoing
charity (صدقة جارية). No accounts, no analytics, no ads. Everything the app needs is inside
the APK, so it works with no connection at all; the only request it makes is the update
check you start yourself from Settings.

The app itself is published at <https://salat.weso.live>, which serves the current APK and a
small `latest.json` the app reads when it checks for a newer version.

## Install

1. Open the [latest release](../../releases/latest) and download the `.apk` file.
2. Open the downloaded file. Android asks whether to allow installing from that app
   (Chrome, or your file manager): allow it for that one app, then tap **Install**.
3. Play Protect may warn that the app did not come from the Play Store. That is expected
   for any app installed from a file: choose **Install anyway**.

Needs Android 6.0 (API 23) or newer.

## Updates

The current build is always at <https://salat.weso.live/download/salat-prayer-times.apk>, and
<https://salat.weso.live/latest.json> carries its version and checksum. In Settings the app
has a row that checks that file: it makes one request, shows the newer version if there is
one, and opens the download. It never checks on its own and installs nothing by itself: you
install the new APK the same way you installed the first one, and your settings, bookmarks
and marks stay as they are.

## What is in the app

- Prayer times for your own location, with the calculation method and the adjustments you pick.
- The adhan with a choice of three recordings (Makkah, Kuwait, Egypt), or a short notification.
- Qibla by the phone's sensors.
- A mihrab-shaped home screen with the current prayer and a countdown.
- Home screen widgets, including an adhkar widget.
- The Madinah mushaf (604 pages) with index, search, bookmarks and night mode.
- Adhkar and duas, with a reminder after each prayer.
- The Hijri date, a Ramadan page, imsakiya and fasting reminders, a tasbih counter, kids'
  pages, and statistics built from your own marks.

## Privacy

No accounts, no analytics, no ads. The app needs no connection to work: prayer times, the
adhan, the Quran, adhkar and everything else are inside the APK. The single request it makes
is the update check you start from Settings, which fetches `latest.json` from
salat.weso.live and sends nothing about you. Location is read on the phone to compute
prayer times and is never sent anywhere.

## Build from source

This is not a Gradle project. It builds directly with the Android SDK tools (`aapt2`,
`javac`, `d8`, `zipalign`, `apksigner`); [BUILD.md](BUILD.md) has the exact commands. You
need JDK 17, Android build-tools 34.0.0 and platform android-34.

The published builds are signed with a key that is not in this repository, because Android
only installs an update over an installed app when both carry the same certificate.
BUILD.md lists the certificate of the published builds so anyone can check a build against
it. If you build your own copy, sign it with your own key: it installs as a separate app
and will not update over the published one.

## Content and licences

- Quran text: [Tanzil.net](https://tanzil.net), with the Madinah mushaf page division.
- Adhkar: Hisn al-Muslim. Duas: the sources are listed in [assets/credits.txt](assets/credits.txt).
- Fonts: Amiri, Amiri Quran, Reem Kufi and Noto Naskh Arabic, all under the SIL Open Font
  License 1.1.
- The three adhan recordings are Creative Commons or public domain. The attribution their
  licences require is in [assets/credits.txt](assets/credits.txt), which must stay with them.

## Licence

MIT. See [LICENSE](LICENSE).
