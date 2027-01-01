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
| `Basics.kt` | `Text`, `Overline`, `Icon`, and `Modifier.pressable`, the answer to a touch |
| `Controls.kt` | `Button`, `IconButton`, `Choice`, `Swatches`, `Several`, `Toggle`, `Switch`, `Slider`, `Field`, `ListItem`, `CommandBar`, `Dialog`, `Scrim` |
| `Blocks.kt` | `Wheel`, `EmptyingBlock`, and `TakeOver` with its `Answer`s, the page of what takes over the phone |
| `Insets.kt` | `pageTop` and `pageBottom`: where a page starts and ends, clear of the bars of the system |
| `PhoneTheme.kt` | `PhoneTheme`, which is `BriseTheme` with the preferences the whole phone has. Every app but Home uses it. |
| `Pivot.kt` | `Pivot`, the page with sections side by side. A section out of sight is not started: what counts or listens in it follows `LocalLifecycleOwner`, and waits |
| `BriseTokens.kt`, `BriseIcons.kt` | Generated, from [the tokens](../tokens/README.md) and [the icons](../icons/README.md) |

How each component must look and behave is in [components.md](../../docs/brise/components.md). The page describes the design; this library follows it.

## Adding a component

1. Describe it in [components.md](../../docs/brise/components.md). If it is not decided there, ask first.
2. Write it from tokens only. A number that is not a Brise value ends its line with `// rule: ` and the reason.
3. Touch goes through `Modifier.pressable`, and an icon alone needs a label for screen readers.
4. Add it to `ComponentsScreenshotTest`, which draws it across the matrix in `Matrix.kt`, record the images, and look at them.

```sh
./gradlew :brise:library:recordRoborazziDebug
./gradlew :brise:library:testDebugUnitTest :brise:library:verifyRoborazziDebug
```
