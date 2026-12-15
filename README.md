# مواقيت الصلاة — Prayer times for Android

An offline prayer-times app for Android, free and open source, published here as ongoing
charity (صدقة جارية). No accounts, no analytics, no ads, and no network calls at runtime:
everything the app needs is inside the APK.

## Install

1. Open the [latest release](../../releases/latest) and download the `.apk` file.
2. Open the downloaded file. Android asks whether to allow installing from that app
   (Chrome, or your file manager): allow it for that one app, then tap **Install**.
3. Play Protect may warn that the app did not come from the Play Store. That is expected
   for any app installed from a file: choose **Install anyway**.

Needs Android 6.0 (API 23) or newer.

## Automatic updates with Obtainium

The app does not install updates by itself, and it should not. Play Protect now blocks
updates of apps that were installed from outside the Play Store, and an in-app installer
would put the app at risk of being blocked entirely. Use
[Obtainium](https://github.com/ImranR98/Obtainium) instead: a small open-source app that
watches GitHub releases and hands each new APK to Android's normal installer for you to
confirm. No extra permissions, and nothing is uploaded anywhere.

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases).
2. Open Obtainium, tap **Add App**, and paste this repository's link:
   `https://github.com/wesamtechno/weso-prayer-times`
3. Tap **Add**, then install the APK it offers.
4. From then on Obtainium checks this repository's releases and tells you when a new
   version is out. Install it from there; your settings, bookmarks and marks stay as they are.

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

The app has no accounts, no analytics, no ads, and makes no network calls at runtime.
Location is read on the phone to compute prayer times and is never sent anywhere. Nothing
is collected or transmitted.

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
