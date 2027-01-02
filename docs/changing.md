# How to change something

Find what you want to change, and this page says which file holds it, what to run after, and what goes stale if you forget. What each repository is comes first, in [repositories.md](./repositories.md).

Three rules save most of the trouble:

1. **A generated file is never edited.** It says so near its top. Change its source and run its generator.
2. **A value is never written by hand.** Colors, sizes, corners, type, and durations come from a Brise Token. `python3 tools/rules/check_kotlin.py` finds the ones that do not.
3. **A changed surface is looked at.** Run it, or read the new screenshot, in the three Corner Styles and both themes.

## The look

The rules every screen follows are the [directives of the interface](./brise/directives.md). Read them before drawing.

| To change | Edit | Then run |
|---|---|---|
| A color, size, type role, corner, or duration | `brise/tokens/*.tokens.json` | [The tokens](#after-changing-a-token) |
| Which Brise color or corner a part of Android takes | `brise/platform/roles.json` | `python3 tools/tokens/platform_colors.py`, then [the image](#getting-a-change-into-the-image) |
| The drawing of an icon | A file under `brise/icons/`, and its name in `icons.json` | `python3 tools/icons/brise_icons.py` |
| An icon of the status bar | The same, under `brise/icons/status/`, by [its own rules](./brise/icons.md#status-bar-icons). Which icon of Android each one replaces is in `status_icons` and `STATUS_ICONS` of `tools/assemble.py`, in `vendor_cobogos` | The same script, then [the image](#getting-a-change-into-the-image) |
| A wallpaper, or which one is the default | `brand/wallpapers/`, whose [page](../brand/wallpapers/README.md) says the rest | [The image](#getting-a-change-into-the-image) |
| The symbol of an app that has none | The app itself, or [Lawnicons](../home/LAWNICONS.md) | `tools/icons/lawnicons.py` says how the pack is made |
| A component: button, Pivot, Command Bar | `brise/library/`, described in [its page](../brise/library/README.md) | [The Android tests](#after-changing-kotlin) |
| The boot animation | `tools/brand/boot_animation.py` | The same file run as a script, then [the image](#getting-a-change-into-the-image) |
| The icon of Home and Personalization | `tools/brand/app_icon.py` | The same file run as a script, then [the Android tests](#after-changing-kotlin) |
| The typeface of Android's own apps | `tools/assemble.py`, in `vendor_cobogos` | [The image](#getting-a-change-into-the-image) |

## The behavior

| To change | Edit |
|---|---|
| Tile Grid, App List, Shelf, multitasking, Personalization | `home/`. [Its page](../home/README.md) says which package does what. |
| Alarms, world clock, timer, stopwatch | `clock/`. [Its page](../clock/README.md) says what each file does. |
| Settings: its categories, its search, and what each line opens | `settings/`. [Its page](../settings/README.md) says what each file does. |
| Calls: recent, keypad, people, and the screen of a call | `phone/`. [Its page](../phone/README.md) says what each file does. |
| What a Tile shows for an app that publishes nothing | `home/src/main/kotlin/org/cobogos/home/tiles/Derivation.kt` |
| What an app can publish on its Tile | `tiles/api/`. Read [its page](../tiles/README.md) first: other people's apps depend on it. |
| A text on screen | `src/main/res/values/strings.xml` of the app, and the same file under `values-pt-rBR/` |
| The factory value of a preference | `BrisePreferences`, in `brise/library/src/main/kotlin/org/cobogos/brise/BriseTheme.kt`, and the default of the same preference in `brise/tokens/brise.resolver.json`. The factory choice has no overlay, so the overlays change too: run the tokens and the platform colors again. |
| Whether the phone starts in dark, or with three buttons | `overlay/CobogosDefaultsOverlay/`, in `vendor_cobogos` |

## What is in the image

These are in `vendor_cobogos`, whose README describes each directory.

| To change | Edit |
|---|---|
| Which packages the image has | `config/common.mk` |
| A resource of Android or of one of its apps, while the phone runs | An overlay under `overlay/` |
| A resource that no running overlay may reach | `overlay/static/`, which applies when the image is built |
| A permission an app of ours needs | `permissions.json` and the manifest of that app, in `cobogos`. The allowlists are generated from the first, and assembling fails when the two disagree. |
| Code of LineageOS, when no resource reaches it | A fork: the README of `manifest` says how one is added. It is the last resort, because each patch has to be carried to every new version. |

## After changing a token

```sh
python3 tools/tokens/brise_tokens.py build
python3 tools/tokens/platform_colors.py
python3 -m unittest discover tools/tokens
```

The tests fail when a text stops being legible on any Accent in either theme, and when a generated file is out of date. The prototype follows the tokens at once. For Home, continue below.

## After changing Kotlin

It needs a JDK 21 and `ANDROID_HOME` set to an Android SDK.

```sh
python3 tools/rules/check_kotlin.py
./gradlew verifyRoborazziDebug testDebugUnitTest
```

A change of look makes `verifyRoborazziDebug` fail, as it should: it compares every screen with an approved image. Read the difference under `build/outputs/roborazzi/`. If the new look is what you wanted, record it and look at the images before committing them:

```sh
./gradlew recordRoborazziDebug
```

To use it on a phone or an emulator with Android 12 or later:

```sh
./gradlew :home:installDebug
```

A launcher has no icon among the apps. Open Personalization, which has one, and tap **Use as home screen**; the home button then opens Home.

Home then runs as an ordinary app. Colors and corners of the rest of the phone, and other apps in multitasking, need [the image](#getting-a-change-into-the-image).

## Getting a change into the image

Nothing in `cobogos` reaches the image by itself. In the source tree, `vendor/cobogos` takes it:

```sh
python3 vendor/cobogos/tools/assemble.py cobogos
```

It builds Home and writes again every generated file of `vendor_cobogos`. Then the image is built. With `--no-build` it leaves Home as it was, which is enough when only colors, corners, or permissions changed.

## Larger changes

**A new Accent.** The set is closed, so it starts as a proposal to the maintainer. Then: its two forms in the palette of `base.tokens.json`, an `accent.<name>.tokens.json`, its line in `brise.resolver.json`, its written name in `properName` (`TileView.kt`), and [color.md](./brise/color.md). Run the tokens. The overlays, the Kotlin, and the choice in Personalization follow from there.

**A new Tile Template.** See [tiles](../tiles/README.md#adding-a-tile-template).

**A new System Surface.** Draw it, add it to [the Surface Inventory](../surfaces/README.md) with the commands that open it, and give it a screenshot test. It counts as Native or Adapted only after it was seen in the three Corner Styles and both themes.

**A new app, or the redesign of one.** In this order, as the [directives](./brise/directives.md#how-an-app-is-drawn) say:

1. Draw it in `prototype/`: a file under `js/`, its surface in `index.html`, and a test in `tools/prototype/test/`.
2. Look at it in both themes and in the three Corner Styles, and show it to the maintainer.
3. Write its page under `docs/brise/`, with what is open, and add it to [the chapters](./brise/README.md#chapters) and to the README of the prototype.
4. Build it from the Brise library, or adapt the app of LineageOS to the drawing.

**A new system permission for Home.** Declare it in `home/src/main/AndroidManifest.xml`, and in `home/permissions.json` with the reason: under `privileged` when its protection level in Android's own manifest has `privileged`, under `signature` otherwise. In the wrong one the phone does not start, so assembling the image refuses it. As an ordinary app Home will not have it, so put the feature behind an interface with a second implementation that does without, as `RecentTasks` does.

**A decision that a document already records.** An [ADR](./adr/) is not edited to say something else. Write a new one that supersedes it.
