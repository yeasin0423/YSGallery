# AGENTS.md

Guidance for agents working in this repository.

## What this app is

**Gallery** (`com.gallery.app`) is a private, offline Android photo/video gallery. It has **no internet
permission**, no ads, no tracking and no account. Keep it that way: never add network permissions,
analytics, crash reporting or telemetry.

The UI is **Samsung One UI styling only** and **English only**. The upstream project shipped four design
languages (Samsung One UI, Google Gemini, iOS Liquid Glass, Xiaomi HyperOS) and English/German strings;
this fork intentionally keeps only One UI and English.

This fork is built around its photo editor: crop/rotate/mirror, adjust, filters, focus blur, manual
blur, bokeh, drawing (brush, eraser, mosaic), text labels with fonts, frames, before/after comparison
and a floating text bar. Videos and GIFs are intentionally not editable (`MediaItem.isImage` gates the
entry point); the video export pipeline was removed, so do not reintroduce editing without building a
full pipeline for it.

## Repository layout

```
.
├── app/
│   ├── build.gradle.kts          # namespace/applicationId = com.gallery.app
│   ├── src/main/
│   │   ├── AndroidManifest.xml   # one launcher alias: .LauncherOneUi
│   │   ├── java/com/gallery/app/
│   │   │   ├── GalleryApplication.kt   # Application, graphics-quality tiers, Coil setup
│   │   │   ├── MainActivity.kt         # app shell, navigation, theme
│   │   │   ├── data/                   # MediaStore repository, thumbnails
│   │   │   ├── model/                  # MediaItem, AlbumItem, sorts
│   │   │   ├── service/                # live wallpaper, move-media service
│   │   │   ├── ui/
│   │   │   │   ├── components/         # shared composables (bars, sheets, grid items)
│   │   │   │   ├── design/             # design-system primitives, motion, overlays
│   │   │   │   ├── editor/             # photo editor (see below)
│   │   │   │   ├── i18n/Strings.kt     # English strings (only language)
│   │   │   │   ├── screens/            # feature screens + One UI settings pages
│   │   │   │   ├── theme/              # palettes, shapes, ThemeState
│   │   │   │   └── viewmodel/          # GalleryViewModel
│   │   │   └── util/                   # launcher icon, wallpaper accents, helpers
│   │   └── res/                        # strings, themes, launcher icons
│   └── proguard-rules.pro
├── build.gradle.kts              # pins R8 8.8.34 for reproducible builds
├── settings.gradle.kts           # rootProject.name = "Gallery"
├── gradle/wrapper/               # Gradle 8.9
├── fastlane/metadata/android/en-US/   # store listing (English only)
└── .github/workflows/build-release.yml
```

## Editor structure

`ui/editor/MediaEditorScreen.kt` holds the screen state, gestures, preview canvas and tool panels;
`MediaEditor.kt` holds loading, decoding and the export pipeline. Everything the preview draws must be
reproduced by the exporter, in this order:

1. mirror, rotate, crop
2. colour matrix (adjustments combined with the filter)
3. portrait background blur (`EditorFocusBlur.kt`)
4. blur and mosaic patches (`EditorBlur.kt`)
5. bokeh lights (`EditorBokeh.kt`)
6. freehand strokes (`EditorDraw.kt`)
7. text labels (`EditorText.kt`)
8. frame (`EditorFrame.kt`)

- `EditSpec` is the single source of truth passed to `saveImage`; add new effects there and
  in `EditorSnapshot` (undo), `applySnapshot`, `reset` and the `changed` check.
- The Blur tab has two tools: **Focus area** (portrait background blur, `EditorFocusBlur.kt`) and
  **Manual blur** (painted patches). Mosaic is a patch style in Draw, not a separate tab. Do not move
  mosaic out of Draw or add a blur brush to Draw.
- Strokes, labels, patches and orbs store normalized coordinates so rotation, mirroring and cropping
  carry them along.
- The before/after original is the current frame with adjustments, filters, bokeh, ink, patches,
  labels and the frame removed; rotation/mirror stay so both halves line up.
- Text is typed in the floating writing bar, not inside the box; the tick finishes the edit. The bar
  is an overlay above the keyboard, so the editor never resizes. The first tap on a label only selects
  it (and a drag moves it straight away); a second tap opens the bar. A newly created box opens it at
  once. While the editor is open the window uses `SOFT_INPUT_ADJUST_NOTHING` (restored on close), which
  is what stops the system from shrinking the page when the IME appears.
- Selecting a lead photo opens the editor through `MediaDetailScreen`; closing it with unsaved changes
  must go through `requestClose`.

## Player and system entry points

- `ui/components/VideoPlayerScreen.kt` is the only screen on the `FullscreenOverlayWindow` /
  `LocalFullscreenOverlayHost` path; the photo and collage editors stay on the normal `OverlayWindow`.
  The fullscreen host hides the system bars, uses the short edge for the cutout and paints the decor
  black, so landscape video fills the screen with no strip around the punch-hole.
- The player's `AUTO` orientation maps to `SCREEN_ORIENTATION_FULL_SENSOR`, so it follows the sensor
  even when the phone's rotation lock is on. Closing forces portrait immediately and restores
  `originalOrientation` on dispose; re-assert the white system-bar tint after rotation if you touch it.
- Picker mode lists only the requested kind everywhere (photos, albums, favorites) and hides albums
  that contain only the other kind. `MediaItem.isImage` treats stills and GIFs as images.
- External `ACTION_VIEW` opens the viewer. A camera hand-over (the REVIEW actions, or a view whose
  referrer is the camera app) expands the file to its whole bucket, so a single camera shot swipes
  through the camera roll (images and videos), and the video page shows a still with a Play button
  instead of starting playback. Any other app keeps the single-file viewer. `ACTION_EDIT`, the camera
  `REVIEW` actions and `ACTION_ATTACH_DATA` open the editor directly; a save writes a copy, returns
  its URI with `RESULT_OK` and finishes. A plain view is not closed when it is edited from inside the
  app, and GIFs remain non-editable.

## Build and verification

There is no local JDK/Android SDK guarantee in every environment. Prefer CI as the build check:

```sh
./gradlew assembleRelease --no-daemon
```

- CI runs **only** via manual `workflow_dispatch` (Ubuntu 24.04, Temurin JDK 21); a normal push does
  **not** start a build. Two workflows exist:
  - `.github/workflows/build-release.yml` — the normal build, via the Gradle wrapper, which downloads
    Gradle 8.9 from `services.gradle.org` and verifies its SHA-256.
  - `.github/workflows/build-release-mirror.yml` — the fallback; downloads the same archive from the
    repository's `v2.7-b12` release when the normal download fails, verifies the same SHA-256 and runs
    that `gradle` directly.
  Never commit the Gradle distribution to the repository again; use the mirror workflow instead.
- The workflow uploads `app-release-unsigned.apk` as `Gallery-unsigned-<ref>` (GitHub zips it). The
  unsigned APK is deliberately **not** attached to the GitHub release.
- The release APK is unsigned unless a git-ignored `keystore.properties` exists.
- Keep the R8 `8.8.34` pin in the root `build.gradle.kts`; changing it breaks the reproducible build.
- Kotlin/JVM target is 17, `compileSdk`/`targetSdk` 34, `minSdk` 29.

## Current styling/translation state (important)

- `DesignLanguage` has a single value, `SAMSUNG_ONEUI`. The Gemini, iOS Liquid Glass and HyperOS
  screens, helpers and enum values were deleted; only the One UI paths exist. **Do not add a design
  picker or reintroduce those styles.**
- `AppLanguage` is reduced to `ENGLISH`; `LanguageState.language`/`locale` are constants. `strings`
  always returns `EnglishStrings`. Do not reintroduce a language picker or `GermanStrings`.
- The manifest has a single launcher alias, `.LauncherOneUi`. `LauncherIcon.apply` also disables the old
  Gemini/iOS/HyperOS aliases from previous builds.
- Launcher icons are adaptive: `res/mipmap-anydpi-v26/ic_launcher*.xml` use the gradient
  `@drawable/ic_launcher_background` plus `@mipmap/ic_launcher_foreground`, all rendered from
  `docs/assets/logo.png`. The legacy squircle PNGs in `res/mipmap-*dpi/` stay as fallbacks. The
  adaptive background keeps launchers from drawing a white plate around the artwork; the foreground is
  the flower alone, centred at 40% of the 108dp layer. `AdaptiveIconDrawable` draws the layers at 1.5×
  and shows only their middle 72dp, so 40% of the layer reads as roughly 60% of the icon on screen —
  the same flower-to-circle ratio as the legacy PNGs and the master artwork. Keep it near 40%; 60%
  looks zoomed in a launcher.
- Appearance offers Automatic, Light and Dark. Automatic follows the phone's night mode; the palette
  is swapped in place when the phone flips. A fresh install starts on one of the wallpaper's own
  colours (`WallpaperAccents`, falling back to the One UI blue when the phone reports none), not on a
  fixed blue.
- The settings hub shows only section titles. Counts, storage summaries and version numbers belong on
  the pushed pages, not in the list rows.
- Legacy `amoled_gallery_*` SharedPreferences names are kept intentionally so existing settings survive.
- Internal names `AmoledBlack` and `AmoledVideoPlayer` remain for historical reasons; renaming them is
  optional churn.

## Editing conventions

- **Bump the version on every commit.** Increase `versionCode` by 1 and update `versionName` in
  `app/build.gradle.kts` with each change that is committed, so every build is distinguishable.
  The name is the code with a dot before the last digit: 64 is `6.4`, 65 is `6.5`, 77 is `7.7`.
  Do not use multi-digit minor versions such as `6.12`.
- Keep changes split into focused commits; the owner builds each one on CI so a regression is easy to
  bisect.
- Match the surrounding Compose style (4-space indent, trailing commas, one composable per concern).
- Read user-facing text from `strings` / `AppStrings`; do not hardcode UI strings in composables.
- Keep the One UI look: AMOLED black background, compact top titles, floating frosted bars, grouped
  cards with coloured circle icons.
- All Kotlin files live under `app/src/main/java/com/gallery/app/` and their `package` line must match
  the directory.
- Do not commit `keystore.properties`, signing keys, `local.properties` or build output.
- Saving defaults to a copy; overwriting the original must stay behind an explicit confirmation.

## Testing notes

- There are no unit/instrumentation tests in this fork; CI compilation is the primary gate, followed by
  manual installs of the artifact.
- When changing resources, verify `R.*` references still resolve and that removed drawables/mipmaps are
  not referenced from the manifest or Kotlin.
- For editor changes, check both the live preview and the exported file; a mismatch usually means the
  preview and `MediaEditor.renderImage` drifted apart.
