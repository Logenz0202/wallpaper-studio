# Wallpaper Studio

**An Android editor for photo-collage wallpapers.**

Pick a layout, drop photos into its frames, choose which part of each photo shows, and export a
full-resolution wallpaper. Layouts are flexible starting points, not fixed templates: every one is
an editable grid you can reshape and save as your own.

## Features

- **Built-in layouts:** Halves, Hero, Star, Mosaic and Cascade.
- **Layout editor:** rows and columns, gaps, top/bottom margins and corner radius. Cells can be
  joined into bigger frames and split again.
- **Shifted (staggered) grids:** shift columns or rows in an alternating, cascading or per-line
  pattern, starting from either side. A shifted line holds one cell fewer, so photos never run off
  the screen.
- **Custom layouts:** save a layout under a name, reopen it later, update it or delete it. You're
  asked whether to save layout changes when leaving the editor.
- **Photo framing:** pinch and drag to pick which part of a photo fills its frame; double-tap to
  reset. Photos always cover their frame with no gaps. Up to 12 photos per layout.
- **Fit it around your apps:** the phone button in the editor shows your home or lock screen over
  the canvas while you edit the layout and frame photos (touches go straight through to the
  frames). It uses a generic mock until you add your own: take a screenshot of your home or lock
  screen over a plain black wallpaper, choose it in the app, and the black turns see-through,
  leaving exactly your icons, widgets and clock.
- **Device-true canvas:** previews and exports use the exact screen resolution and display corners
  of the phone the app runs on, so an exported wallpaper fits with nothing to scroll or crop.
- **Set as wallpaper or save:** pick a background colour as the last step (it fills the gaps,
  margins and any empty frames; editing always happens on black), then set the result straight
  onto the home screen, the lock screen or both, or save a full-resolution JPEG to
  `Pictures/Wallpaper Studio`. On phones whose home screen enlarges the wallpaper (stock Android
  zooms it 10% so it can zoom out behind the app drawer), the home-screen image is shrunk to
  match, so it looks exactly like the editor, while the lock screen gets it at exact size. This
  can be switched off in the export sheet.

### Privacy by design

The app stores **layouts only**. Photos are referenced from the system photo picker for the
current session and never copied, cached or kept with long-lived permissions. A wallpaper's
working copy is discarded when you leave the editor.

The one exception is opt-in: if you add your own home or lock screen screenshot, the app keeps a
private copy so you don't have to add it again. It's excluded from backups and can be removed from
the phone-button menu at any time.

## Planned

- **Free positioning:** place and size frames by hand, outside the grid.
- **Target device choice:** design for another phone than the one the app runs on.

## Tech stack

- Kotlin, Jetpack Compose (Material 3), Navigation 3
- Coil 3 for image loading, kotlinx.serialization for saved layouts
- minSdk 24, target/compile SDK 37, AGP 9.5, Gradle 9.6, JDK 17 bytecode

## Project layout

```
app/src/main/kotlin/com/wallpaperstudio/
  core/model/       Project, Frame, GridSpec, CanvasSpec, PhotoTransform
  core/display/     target device and screen metrics
  core/export/      full-resolution renderer and gallery export
  core/media/       system photo picker
  domain/grid/      grid → frames, shifting and merge rules
  domain/photo/     zoom/pan framing maths
  domain/templates/ built-in layouts
  data/             saved layouts (JSON), your home/lock screenshots, in-memory working copies
  ui/               main screen, editor, canvas, home/lock screen preview, theme
tools/test-photos/  script that fills a device's gallery with test images
```

## Building

Requires Android Studio (its bundled JDK works for command-line builds) and the Android SDK with
platform 37.

```sh
./gradlew assembleDebug          # build the APK
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew connectedDebugAndroidTest   # UI tests on a connected device/emulator
```

On Windows use `gradlew.bat`. If `java` isn't found, set `JAVA_HOME` to Android Studio's `jbr`
folder.

### Release APK

Release builds are signed with your own key, read from `keystore.properties` in the project root.
That file and the key are git-ignored and stay on your machine.

1. Create the key once, outside the project, with the `keytool` that ships in Android Studio's
   `jbr\bin`. It asks for a password and a name:

   ```powershell
   New-Item -ItemType Directory -Force "$HOME\keys" | Out-Null
   & "$env:LOCALAPPDATA\Programs\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\keys\wallpaper-studio.jks" -alias wallpaper-studio -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Copy `keystore.properties.example` to `keystore.properties` and fill in the path and passwords.
3. Build: `./gradlew assembleRelease`. The signed APK is
   `app/build/outputs/apk/release/app-release.apk`.

**Back up the `.jks` file and its password.** Every update must be signed with the same key: lose
it and installed copies can't be updated, only uninstalled and reinstalled. Raise `versionCode` in
`app/build.gradle.kts` for each build you hand out.

### Test photos

A fresh emulator has an empty gallery. With the emulator running (or one phone connected), run:

```powershell
.\tools\test-photos\push-test-photos.ps1
```

This puts two albums in the device's gallery:

- **Test Cards:** 8 framing cards drawn locally by [TestCards.java](tools/test-photos/TestCards.java):
  a 10% grid, centre cross, size label, corner labels and coloured edges (red top, green right,
  blue bottom, yellow left), in everyday and extreme shapes from 300 px to 6000 px. Handy for
  checking that zoom/pan limits and exports match the preview exactly. Also a mock home-screen
  screenshot over black (`screen_home_on_black.png`) for trying "Use my home screen".
- **Test Photos:** 20 stock photos (portrait, landscape, square) from
  [Lorem Picsum](https://picsum.photos), about 5 MB, cached after the first download.

Use `-CardsOnly` to skip the download, or `-Serial <id>` to pick a device when several are
connected.

## Status

Working prototype under active development.
