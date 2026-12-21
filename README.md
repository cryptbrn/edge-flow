# EdgeFlow

Swipe gestures for any Android phone: swipe inwards from an edge of the screen to go home, go
back, open the recent apps and more, with a fluid shape that follows your finger.

The original Fluid Navigation Gestures has not been maintained for years and was never open
source. This app is a rewrite in Kotlin that follows how the original behaves: the gestures, the
shape, the springs and the default triggers, built for current Android with none of the old
workarounds.

## How it works

- Each edge of the screen, bottom, left, right and top, is one trigger. A trigger covers a part
  of its edge and is split into up to four zones.
- Swiping inwards from a zone runs its quick action. Swiping a long way inwards and pausing runs
  its hold action.
- Sliding along the edge, up and down on the sides or left and right on the top and bottom,
  runs two more actions.
- A tap that stays at the edge goes through to the app below, so nothing at the very edge is lost.
- On a phone with buttons for navigation, the bottom zone reaches over the navigation bar, so a
  swipe starts at the very edge of the screen. Taps on the buttons of the bar still go through.
  It can be switched off for that edge.
- When the keyboard opens, the strips move above it.
- The gestures pause on the lock screen, in full-screen apps, while the keyboard is open, and in
  the apps you pick.
- The same switch is in the app and in Quick Settings: add the **EdgeFlow** tile once to
  turn the gestures off and on again.

Out of the box: the bottom edge has **Back**, **Home** (hold for **Recent apps**) and
**Notifications**; the left and right edges have **Back** (hold for **Previous app**).

## Permissions

Only the accessibility service. It performs the actions and listens for which app is in the
foreground, for the pause rules, and reads nothing on the screen. The shapes are accessibility
overlays, so "draw over other apps" is not needed. The app has no internet permission.

## Screenshots

| The gestures | A trigger | Try the shape | Mid-swipe |
| --- | --- | --- | --- |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="The Gestures tab: the service is on, the master switch is on and the four edges are listed with their actions" width="220"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="The bottom edge with its three zones, the first selected, and its actions" width="220"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="The Look & feel tab with the shape rising out of the Try it box" width="220"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="The Fluid shape with the Home icon, halfway through a swipe over the Settings app" width="220"> |

Taken on an Android 16 emulator.

## Install

Download the APK from the **Releases** page of the repository and install it on the phone, either
by opening the file on the phone or from a computer:

```bash
adb install app-release.apk
```

## One-time setup

Android only lets you switch an accessibility service on in the settings:

1. Open **Settings > Accessibility > Installed apps** and tap **EdgeFlow**.
   The Gestures tab of the app has a button that opens this page.
2. Switch **Use EdgeFlow** on and accept.

The gestures work from then on, also after a restart.

Force-stopping the app from the settings switches the service off, like it does for any
accessibility service; switch it back on the same way.

## Android's own gestures

Android listens to the edges of the screen too, and what it does there depends on how the phone
is navigated.

**With buttons:** the bottom zone lies over the navigation bar, as in the original app. Only the
lowest 12dp of the bar are under it, so the buttons are tapped as usual, and a tap that does land
on the zone is handed to the bar.

**With gesture navigation:** back on the left and right, home at the bottom, the notification
shade at the top. The app stays out of their way rather than fighting them:

- The strips on the top and the bottom start above and below the areas Android keeps for its own
  gestures.
- The strips on the left and the right ask Android to leave their touches alone. Android honours
  that for the 200dp nearest the bottom corner of the screen, and takes the back gesture above
  that. The side zones sit low by default, where a thumb rests, so they work there.

The strips follow the phone being turned, and step aside for the keyboard, the camera cutout and
a navigation bar on the side of the screen in landscape.

## Known limits

- Some phones, XOS among them, do not let an app change system settings unless it came from a
  store they trust. There the auto-rotate action only opens the page where that permission would
  be.
- Like any accessibility service, this one is switched off by Android when the app is
  force-stopped. Phones that kill background apps aggressively to free memory do exactly that, so
  exempt the app from battery optimisation on such a phone.
- Android reports nothing about the keyboard to a window like this one, so the app asks for it
  four times in a second while the screen is on.

## Build

Requires JDK 17 and an Android SDK; `local.properties` points at the SDK.

```bash
./gradlew assembleDebug
```

The debug build lands in `app/build/outputs/apk/debug/`. It is signed with the debug key and is
fine for your own phone.

### Build a release

Release builds are signed with your own key, so keep that key: an update of the app has to be
signed with the same one.

1. Create a key (once):

   ```bash
   keytool -genkey -v -keystore release.jks -alias edgeflow -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Create `keystore.properties` next to `gradle.properties`:

   ```properties
   storeFile=release.jks
   storePassword=the store password
   keyAlias=edgeflow
   keyPassword=the key password
   ```

3. Build:

   ```bash
   ./gradlew assembleRelease
   ```

The signed APK lands in `app/build/outputs/apk/release/app-release.apk`. Without
`keystore.properties` the build still works but leaves the APK unsigned. The key and the
properties file are ignored by git.

## Tests

```bash
./gradlew testDebugUnitTest
```

Fifty tests pin down the parts that must not drift: the rules of a swipe (when a zone is
selected, when the hold action is armed, what lifting the finger runs), where the zones go on
every edge, when the gestures pause, and that a trigger and its zones survive being stored and
read back.

## What is different from the original

- **Gone:** hiding the navigation bar (phones have gesture navigation now), the actions that
  needed root (Menu, Key code, Kill app, Next app), the Pro purchase, the Tasker plugin, and the
  workarounds for Android 8 and 9. Everything is free and nothing calls home.
- **New:** a tap at the edge goes through to the app below; no "draw over other apps" permission;
  the strips keep clear of Android's own gestures (see above); the shape can be tried out inside
  the app; auto-rotate, screenshot and lock screen work without root on Android 9 and up.

## License

GNU General Public License v3.0 or later. The full text is in [LICENSE](LICENSE).

This program is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of the
License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
GNU General Public License for more details.

Fluid Navigation Gestures was made by Francisco Barroso. This is an independent implementation
of how it behaves; it contains none of its code or assets.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/id/my/cryptbrn/edgeflow/core/model/` | What a trigger is: `Action`, `Trigger`, `AppSettings`, `InstalledApp`. Nothing here depends on the rest of the app |
| `.../core/config/` | `ConfigStore` keeps it all in shared preferences, with `SegmentCodec` and the `Defaults` of a fresh install |
| `.../core/gesture/` | `GestureEngine` holds the rules of one swipe; `Zones` says where a zone goes on an edge; `Geometry` holds the rectangles and screen facts they speak of |
| `.../core/rules/` | `PauseRules`: when the gestures pause |
| `.../core/apps/`, `.../core/actions/` | Listing the apps on the home screen; running an action |
| `.../core/overlay/` | The windows: `OverlayController` runs them, `TriggerOverlay` is the strip of an edge, `FeedbackView` with `GestureDriver` and `Spring` draws the shape, `ScreenProbe` with `KeyboardWatch` measures the screen, `TapReplay` hands a lost touch to the app below, `ActionIcons` and `GestureTone` do the icon and the sound |
| `.../core/service/` | `GestureService` (the accessibility service), `ToggleTile`, `ServiceStatus` |
| `.../ui/` | The screens: `EdgeFlowApp` holds the navigation, then one file per tab and page, `TryBox` is where the shape can be tried out, `Common` for the shared pieces, `Theme`, `FluidState` |
| `app/src/test/.../core/` | Tests for the rules, in the same packages as the code they cover |
| `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/accessibility_service.xml` | The service declaration and what it may see |

The package is `id.my.cryptbrn`, the reverse of cryptbrn.my.id, with `edgeflow` for this app.
Inside it, `core` holds everything that works without a screen and `ui` holds the screens; `core`
never depends on `ui`. Inside `core` the packages only lean on the ones listed above them, so
`model` is at the bottom and `service` at the top. The overlays do not know the service class:
they read what they need through the small `OverlayHost` interface, which the service implements.
