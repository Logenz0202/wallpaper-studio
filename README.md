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
- **Device-true canvas:** previews and exports use the target phone's exact resolution and display
  corners (currently the Galaxy A56, 1080 × 2340).
- **Export:** renders a JPEG at full resolution to `Pictures/Wallpaper Studio`.

### Privacy by design

The app stores **layouts only**. Photos are referenced from the system photo picker for the
current session and never copied, cached or kept with long-lived permissions. A wallpaper's
working copy is discarded when you leave the editor.

## Planned

- **Home-screen preview:** see the wallpaper behind app icons, widgets and the clock.
- **Free positioning:** place and size frames by hand, outside the grid.
- **Target device choice:** pick a phone, or follow the device the app runs on.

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
  data/             saved layouts (JSON in app storage), in-memory working copies
  ui/               main screen, editor, canvas, theme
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

## Status

Working prototype under active development.
