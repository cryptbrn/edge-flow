# EdgeFlow

Swipe gestures for any Android phone: swipe inwards from an edge of the screen to go home, go
back, open the recent apps and more, with a fluid shape that follows your finger.

EdgeFlow is inspired by Fluid Navigation Gestures, the classic gesture app, and follows its
features and base: the gestures, the shape and the default triggers. It is written in Kotlin for
current Android.

## How it works

- Each edge of the screen, bottom, left, right and top, is one trigger. A trigger covers a part
  of its edge and is split into up to four zones.
- Swiping inwards from a zone runs its quick action. Swiping a long way inwards and pausing runs
  its hold action. A finger that springs back towards the edge on its way up still counts; to call
  a swipe off, slide back to the edge and stay there a moment.
- Sliding along the edge, up and down on the sides or left and right on the top and bottom,
  runs two more actions.
- A tap that stays at the edge goes through to the app below, so nothing at the very edge is lost.
- On a phone with buttons for navigation, the bottom zone reaches over the navigation bar, so a
  swipe starts at the very edge of the screen. Taps on the buttons of the bar still go through.
  It can be switched off for that edge.
- When the keyboard opens, the bottom zone stays at the edge of the screen, so a swipe up from
  it still works. The zones on the sides end above the keyboard, so they never get in the way of
  typing.
- The gestures pause on the lock screen, in full-screen apps, while the keyboard is open, and in
  the apps you pick.
- The same switch is in the app and in Quick Settings: add the **EdgeFlow** tile once to turn the
  gestures off and on again.
- Everything you set can be saved to a file and restored from it, on this phone or another.

Out of the box, as in Fluid Navigation Gestures: the bottom edge has **Back**, **Home** (hold for
**Recent apps**) and **Notifications**; the left and right edges have **Back** (hold for
**Previous app**).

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

1. Open **Settings > Accessibility > Installed apps** and tap **EdgeFlow**. The Gestures tab
   of the app has a button that opens this page.
2. Switch **Use EdgeFlow** on and accept.

The gestures work from then on, also after a restart.

Force-stopping the app from the settings switches the service off, like it does for any
accessibility service; switch it back on the same way.

## Android's own gestures

Android listens to the edges of the screen too, and what it does there depends on how the phone
is navigated.

**With buttons:** the bottom zone lies over the navigation bar, as in Fluid Navigation Gestures. Only the
lowest 12dp of the bar are under it, so the buttons are tapped as usual, and a tap that does land
on the zone is handed to the bar.

**With gesture navigation:** back on the left and right, home at the bottom, the notification
shade at the top. The app stays out of their way rather than fighting them:

- The strips on the top and the bottom start above and below the areas Android keeps for its own
  gestures.
- The strips on the left and the right ask Android to leave their touches alone. Android honours
  that for the 200dp nearest the bottom corner of the screen, and takes the back gesture above
  that. The side zones sit low by default, where a thumb rests, so they work there.

The zones on the left and the right reach 24dp inwards by default, twice as far as the top and
the bottom: a thumb coming off a side edge lands further in than the eye would guess. How far is
a setting of each edge.

The strips follow the phone being turned, and keep clear of the camera cutout and of a navigation
bar on the side of the screen in landscape.

## Known limits

- Some phones, XOS among them, do not let an app change system settings unless it came from a
  store they trust. There the auto-rotate action only opens the page where that permission would
  be.
- Like any accessibility service, this one is switched off by Android when the app is
  force-stopped. Phones that kill background apps aggressively to free memory do exactly that, so
  exempt the app from battery optimisation on such a phone.
- Android reports nothing about the keyboard to a window like this one, so the app asks for it
  four times in a second while the screen is on.
- **Split screen** relies on a system action that some phones lack, XOS among them. There the
  app swipes up with three fingers instead, which is how those phones open their multi-window:
  on XOS the current app then becomes a floating window, from which split screen is one tap
  away. Apps of the phone's maker may refuse it, and say so on the screen.
- **Keyboard picker** opens the list of keyboards to choose from. On Android 14 and up that is
  the keyboard page of the settings, since the system only shows its own picker to the app
  that has the keyboard open.
- When the phone turns an action down, the app says so instead of staying silent.

## Build

Requires JDK 17 and an Android SDK; `local.properties` points at the SDK. The libraries and
their versions are listed in `gradle/libs.versions.toml`.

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

Seventy-four tests pin down the parts that must not drift: the rules of a swipe (when a zone is
selected, when the hold action is armed, what lifting the finger runs), where the zones go on
every edge, when the gestures pause, how a stored document reads back (older, unknown and broken
alike), that every change made through the repository arrives, also when changes come at the same
time, and that a backup holds everything and puts it all back.

## What differs from Fluid Navigation Gestures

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

Fluid Navigation Gestures was made by Francisco Barroso. EdgeFlow is inspired by it and follows
its features and base, and contains none of its code or assets.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/id/my/cryptbrn/edgeflow/domain/` | What the app knows and decides. No screen and no storage in it |
| `.../domain/model/` | `Action`, `TriggerConfig` and `AppSettings`, brought together in `AppConfig`; `Defaults` for a fresh install; `InstalledApp` |
| `.../domain/gesture/` | `GestureEngine` holds the rules of one swipe; `Zones` says where a zone goes on an edge; `ZoneRect`, `Edges` and `ScreenInfo` hold the rectangles and the facts about the screen they speak of |
| `.../domain/rules/` | When the gestures pause, and which app counts as the one in front |
| `.../domain/repository/` | The contracts: `SettingsRepository`, `AppRepository`, `SystemStateRepository` |
| `.../data/` | `ConfigJson` turns the settings into text and back, `ConfigSerializer` keeps that text in DataStore, `BackupFiles` writes and reads a backup file, and `AppIcons` draws the icons of apps once and keeps them |
| `.../data/repository/` | What sits behind the contracts: the settings in DataStore, the apps from the launcher, the state of the system from its settings |
| `.../service/` | `GestureService`, the accessibility service, with `ActionExecutor`; `ToggleTile` for Quick Settings |
| `.../service/overlay/` | The windows: `OverlayController` runs them, `TriggerOverlay` is the strip of an edge, `ScreenProbe` with `KeyboardWatch` measures the screen, `TapReplay` hands a lost touch to the app below, `GestureTone` does the sound and the vibration |
| `.../ui/feedback/` | The shape a gesture draws: `FeedbackView` with `GestureDriver`, `Spring` and `GestureTimer`, and `ActionIcons`. The overlays and the "Try it" box share it |
| `.../ui/navigation/` | `Screen`: where the user can be; `EdgeFlowApp`: the navigation, and the home screen with its three tabs, which slide into each other |
| `.../ui/gestures/`, `trigger/`, `picker/`, `apps/`, `look/`, `about/`, `backup/` | One package per screen: its `Screen`, its `ViewModel`, and the `UiState` the screen is drawn from |
| `.../ui/components/`, `.../ui/theme/` | The pieces more than one screen uses, and the colours |
| `.../di/` | Where Hilt is told what sits behind what |
| `app/src/test/.../` | Tests, in the same packages as the code they cover |
| `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/accessibility_service.xml` | The service declaration and what it may see |

The package is `id.my.cryptbrn.edgeflow`: the reverse of cryptbrn.my.id, with `edgeflow` for
this app.

The layers lean downwards only. `domain` depends on nothing else in the app. `data` and `service`
depend on `domain`, and so do the screens, which take nothing from `data`: a screen asks a
`ViewModel`, which asks a repository contract, and shows the `UiState` that comes back as a
`StateFlow`. `di` is the one place that knows both sides and puts the implementations behind the
contracts. The overlays do not know the service class: they read what they need through the small
`OverlayHost` interface, which the service implements.

The screens are Jetpack Compose; the places they can lead to are Navigation Compose routes that
carry what the next screen needs. The settings are one document that DataStore keeps and the
service follows, so that a change made on a screen reaches the gestures without anything in
between having to pass it on.
