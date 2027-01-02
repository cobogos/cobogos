# The Brise library

The components of Brise in Jetpack Compose. Everything the project draws itself is made of these. It does not use Material: a check fails if a file imports it.

```kotlin
BriseTheme(preferences) {
    Text("settings", style = Brise.tokens.typeDisplay)
    Button("Done", onClick = { })
}
```

`BriseTheme` takes the choices of the user, and `Brise.tokens` gives every [Brise Token](../tokens/README.md) resolved for them. A component never asks which theme or Corner Style is on: it uses the token, and the token already knows.

| File | Holds |
|---|---|
| `BriseTheme.kt` | `BrisePreferences`, `BriseTheme`, and `Brise.tokens` |
| `Basics.kt` | `Text`, `FittedText`, `Overline`, `Icon`, and `Modifier.pressable`, the answer to a touch |
| `Controls.kt` | `Button`, `IconButton`, `Choice`, `Swatches`, `Several`, `Toggle`, `SwitchItem`, `Switch`, `Slider`, `Field`, `ListItem`, `CommandBar`, `Dialog`, `Scrim` |
| `Blocks.kt` | `Wheel`, `EmptyingBlock`, and `TakeOver` with its `Answer`s, the page of what takes over the phone |
| `Insets.kt` | `pageTop` and `pageBottom`: where a page starts and ends, clear of the bars of the system |
| `PhoneTheme.kt` | `PhoneTheme`, which is `BriseTheme` with the preferences the whole phone has. Every app but Home uses it. |
| `Pivot.kt` | `Pivot`, the page with sections side by side. A section out of sight is not started: what counts or listens in it follows `LocalLifecycleOwner`, and waits. A section that may grow without end is a `PivotSection.list`, which makes only the rows in sight |
| `BriseTokens.kt`, `BriseIcons.kt` | Generated, from [the tokens](../tokens/README.md) and [the icons](../icons/README.md) |

How each component must look and behave is in [components.md](../../docs/brise/components.md). The page describes the design; this library follows it.

## What it costs

Measured on the emulator on 2027-01-01, with 40 of the same piece made anew in every frame for 3 s, in an app compiled as the image compiles it. It is the time the main thread worked in a frame, and the line "nothing" is what remains with no piece at all. Nothing was measured on a phone.

| 40 of | Before | After |
|---|---|---|
| Nothing | 0.56 ms | 0.60 ms |
| A plain `BasicText` of Compose | 2.93 ms | 2.78 ms |
| `Text` | 2.85 ms | 2.88 ms |
| `Icon` | 1.42 ms | 1.04 ms |
| An empty box that only answers a touch, with `clickable` of Compose | 0.98 ms | 1.06 ms |
| The same box with `Modifier.pressable` | 2.07 ms | 1.13 ms |
| `Button` | 4.27 ms | 3.28 ms |
| `Switch` | 2.60 ms | 2.53 ms |
| `ListItem` with an icon and a detail | 6.88 ms | 5.98 ms |

Between the two columns, two things changed:

- **The Tilt is made when it is needed.** `Modifier.pressable` used to prepare an animation, two listeners, and a layer for each element. It is now an indication of Compose, which makes them the first time the element is touched or has the focus. An element nobody touches costs what a plain `clickable` does.
- **An icon is read once.** Its drawing is text that has to be read into a path. Each `Icon` did that for itself; now the icon keeps the path for the whole app.

What remains is mostly text, which costs the same as Compose alone. The 40 are only there so that the difference can be measured: a list makes a few as it scrolls.

## Adding a component

1. Describe it in [components.md](../../docs/brise/components.md). If it is not decided there, ask first.
2. Write it from tokens only. A number that is not a Brise value ends its line with `// rule: ` and the reason.
3. Touch goes through `Modifier.pressable`, and an icon alone needs a label for screen readers.
4. Add it to `ComponentsScreenshotTest`, which draws it across the matrix in `Matrix.kt`, record the images, and look at them.

```sh
./gradlew :brise:library:recordRoborazziDebug
./gradlew :brise:library:testDebugUnitTest :brise:library:verifyRoborazziDebug
```
