# ORBIT · Newal Edition

[Download the signed APK](https://github.com/Mustafaiq1998x/orbit-newal/releases/download/orbit-v1.0.0/ORBIT-Newal-1.0.apk) · [SHA-256](https://github.com/Mustafaiq1998x/orbit-newal/releases/download/orbit-v1.0.0/ORBIT-Newal-1.0.apk.sha256) · [العربية](Home.md) · [Gallery](README.md)

ORBIT is an Arabic home screen for TVs running Android 14 or newer. It combines app shortcuts, TV inputs, a 12-hour clock and weather from [Open-Meteo](https://open-meteo.com/). The built-in screensaver preloads the next image for a gradual transition. Online updates require internet access. The APK does not bundle YouTube, Netflix or Google services.

## Installation

1. Download `ORBIT-Newal-1.0.apk`. To verify the download on Windows, run `Get-FileHash .\ORBIT-Newal-1.0.apk -Algorithm SHA256` in the download folder and compare the result with the linked checksum.
2. Copy the APK to a USB drive. Open it with the TV file manager. If prompted, allow installation from this file manager only and revoke that permission afterwards.
3. Select **Install**, then **Open**. Try the arrow keys, open another app and come back. Leave ORBIT visible for two minutes to preview the screensaver.
4. **Optional** — If the TV offers a default Home app setting, choose ORBIT. Press Home from another app twice in separate tests. Keep the original launcher installed and enabled.

### Return to the factory launcher

Select the factory launcher in the same Home app setting. Verify that Home opens it before uninstalling ORBIT from Apps. If your TV has no picker, leave ORBIT installed as a regular app. If the original launcher is missing, keep the working launcher. The [Arabic recovery guide](Home.md) includes ADB commands specific to user 0 on the Newal model with the factory CVTE package still present.

### Installation conflicts

The public package is `org.newalcommunity.orbit`, version 1.0 (18). It has a dedicated release signing key. The research product image contains an independently signed build with the same package name. Android will reject an in-place update between these builds. Do not remove a system launcher to work around a signing conflict.

## Remote and YouTube

Try the on-screen shortcut and the physical YouTube button separately. If only the physical button opens a different app, check the TV button mapping. If both open a substitute such as WebTube, check which app is installed and whether Google Play offers the official TV app. The tested installation required an additional architecture split. A base APK alone was insufficient. See the [device notes](YouTube.md).

## Device tests

The personal build ran on a Newal HDR-3216 with board `TP.T950ST.PB752`, Amlogic T950S, 1 GB RAM, 8 GB storage and Android 14. Home persisted across reboot. Directional keys, the mouse pointer and YouTube audio and video worked. We also reopened the factory launcher. External inputs were not fully tested.

Across four rounds per stage, average activity resume time fell from 93.25 to 16.75 ms while short-term background memory grew from 57.4 to 104.1 MiB. The renderer keeps priority for 12 seconds after leaving Home. Measured focus return after reboot was 0.805 seconds versus 0.738 initially. Activity resume measures only part of the wait. [Full measurements in Arabic](Performance.md)

The public package uses a different ID from the personal build. Its signature and contents were checked on a computer. It has not been installed on the test TV.

## Build from source

Use Python 3.11+, a JDK on PATH, Android platform 35 and SDK Build Tools 35.0.1. From the repository root, choose a new output directory and adjust the SDK paths.

```sh
python build.py /path/to/android-35/android.jar /path/to/build-tools/35.0.1 out
```

[Sign](https://developer.android.com/studio/publish/app-signing) `out/unsigned.apk` with your own private key. Edit [the interface](app/assets/index.html) for layout and image credits, [the Android activity](app/Orbit.java) for remote handling and [the manifest](app/AndroidManifest.xml) for permissions. Keep signing material outside the repository.

## Partition research

The [separate research release](https://github.com/Mustafaiq1998x/orbit-newal/releases/tag/newal-a14-research-1) contains nine public partitions per variant. The modified image was checked offline only. Neither archive is a flashing or disaster recovery package. The APK works independently of these archives.

[Back to the project](README.md)
