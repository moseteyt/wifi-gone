# wifi-gone

An Android app that makes the phone sound and vibrate when it loses the Wi-Fi, so that you do not find out later that you were using mobile data or had no connection at all.

**English** · [Español](README.es.md)

<img src="docs/screen.png" width="270" alt="The app: “On Wi-Fi. You will be told when it is lost”, and its settings"> <img src="docs/warning.png" width="270" alt="The notification: “You have lost the Wi-Fi. The phone is using mobile data”">

## Why

Android changes from Wi-Fi to mobile data without a word, and if mobile data is off you are simply cut off. In the F-Droid forum somebody [asked in November 2026](https://forum.f-droid.org/t/notify-when-losing-wifi/34982) for "something that will make noise or vibrate when the WiFi connection is lost", after leaving home with mobile data off and missing it when sending an important text.

General automation apps (MacroDroid, Tasker, Automate) can do it if you build the rule yourself, and do much more. On 27 December 2026 I found no free, open app just for this.

## Install

1. Download the APK from the [latest release](https://github.com/moseteyt/wifi-gone/releases/latest) and open it on the phone. Android will ask you to allow installing from your browser.
2. Press **Warn me**.
3. If the app shows "The phone may stop the watch", press **Allow it**.

Android 8.0 or newer. It is not on Google Play or F-Droid.

## Use

- **Wait before the warning:** 3 seconds, 20 seconds, 1 minute or 5 minutes. If the Wi-Fi comes back in that time, it says nothing.
- **The warning** says whether the phone is on mobile data or has no other connection, and has a button to the network switches.
- **If you switch the Wi-Fi off yourself** it stays quiet, unless you ask for it in the settings.
- **When the Wi-Fi is back** it can tell you too.
- **Sound and vibration** opens Android's own screen to choose them.
- It starts again by itself when you turn the phone on.

## Limits

- It notices that the phone has *left* the Wi-Fi, not that the Wi-Fi is there but without Internet.
- It does not switch Wi-Fi or mobile data on or off: Android no longer lets apps do that.
- It cannot remind you to turn the Wi-Fi on when you get home, because that would need your location.
- In silent mode or Do not disturb, the warning is as quiet as any other notification.
- While it watches there is a permanent notification; Android requires it. Some brands close background apps anyway: open the app and it starts again.
- Tested in emulators with Android 8 and 15, not yet on a physical phone.

## Privacy

It has no Internet permission, so it cannot send anything. It knows whether there is Wi-Fi, not its name or where you are. It has no ads, trackers or accounts.

## Development

Kotlin, no libraries. `./gradlew testDebugUnitTest` for the rules and `./gradlew connectedDebugAndroidTest` on an emulator, where it really switches the Wi-Fi off.

## License

[MIT](LICENSE)
