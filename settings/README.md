# Settings

Ten categories, each a Pivot of its sections, and one search over all of it. How it looks and behaves is in [navigation](../docs/brise/navigation.md#settings); this page says how it is built.

It is beside the Settings of LineageOS, and not in its place: a line whose screen is not written yet opens the one of LineageOS ([ADR-0014](../docs/adr/0014-settings-beside-the-one-of-lineageos.md)). Display has its own controls, except for the lines named in [what is left](#what-is-left). Home draws the theme, the colors, and its own. Every other line opens LineageOS.

## How it works

```mermaid
flowchart LR
    other["Another app asks<br/>for settings"] --> activity["SettingsActivity"]
    categories["Category<br/>sections, entries"] --> screen["SettingsScreen"]
    categories --> index["Index"] -->|"Found"| screen
    activity --> screen
    screen -->|"Screen"| activity
    screen <-->|"Key"| values["Values"] <--> android["Settings tables<br/>of Android"]
    activity -->|"intent"| lineage["Settings of LineageOS"]
    activity -->|"intent"| home["Personalization, in Home"]
```

- **The list is data.** `Category` holds every category, its sections, and their entries, in order. What is added there is drawn, and found by the search.
- **A control** is a `Switch`, a `Pick`, or a `Slide`, over a `Key`: what Android calls the setting, and where it keeps it. It changes the phone at once, and a change made elsewhere, such as in the Action Center, shows here a quarter of a second later.
- **While a slider moves** the screen shows each value, and only the last one waiting is written. The size of the text is written when the finger rests, because the whole phone is drawn again.
- **What the phone cannot do** is not shown: automatic brightness without a light sensor, the night light without a screen that can.
- **What a line opens** is a `Screen`. The ones of LineageOS are asked for by the action Android gives each, and by class where there is none.
- **The search** looks at names and descriptions, in any order, without capitals or accents. A category found opens itself. A setting found opens the section it is in.
- **Being the one that answers.** In the image it is a privileged app, so Android lets it ask for a higher priority on `android.settings.SETTINGS` than the one of LineageOS, which has 1. Installed as an ordinary app, Android asks which to use.

## Where things are

Under `src/main/kotlin/org/cobogos/settings/`:

| File | Holds |
|---|---|
| `Category.kt` | The categories, what each line opens, and the search. It draws nothing. |
| `Values.kt` | What Android calls each setting, reading, writing, and following them, and how a value becomes the place of a slider |
| `SettingsScreen.kt` | What is drawn: the list, the search, and a category |
| `SettingsActivity.kt` | The app, and opening a `Screen` |

## Adding a setting

Add its name to `values/strings.xml` and `values-pt-rBR/strings.xml`, and a line in its section, in `Category.kt`. A control also needs its `Key`, in `Values.kt`. A Pivot holds at most four sections, and a test says so.

## What it costs

Measured on the emulator on 2027-01-02, as the time the main thread worked in each frame, while scrolling, opening Network, changing section, and going back, three times: 0.5 ms on average, 3.1 ms the longest, and none of 215 frames over 8 ms. From nothing it opens in 190 ms, and keeps 34 MB. In Display, moving the brightness back and forth and changing section, three times: 0.7 ms on average, 1.9 ms the longest, none of 400 frames over 8 ms, and 33 MB. While out of sight it follows nothing. Nothing was measured on a phone.

## Permissions

Android keeps brightness, rotation, the timeout, and the size of the text under `WRITE_SETTINGS`, which an app of the image has. Bold text and the night light are under `WRITE_SECURE_SETTINGS`, which only the system gives. [`permissions.json`](./permissions.json) declares both. An ordinary app cannot change any of them, and the control goes back.

## Checking a change

```sh
./gradlew :settings:testDebugUnitTest :settings:verifyRoborazziDebug
./gradlew :settings:recordRoborazziDebug   # after changing what is drawn: look at the images
```

Seen on the emulator on 2027-01-02, in the dark theme and the Soft corners: the list, the search, Network, and Wi-Fi options of LineageOS opening from it, in English, and the first two screens in Portuguese. That each action has a screen which any app may open was read in the manifest of LineageOS and asked of the image; the other lines were not touched one by one. Also seen, on the image: each control of Display changing what Android keeps, the brightness moving in the Action Center, and a change made outside showing here. Not tried: automatic brightness, the night light at sunset, and how warm the screen gets, which a picture of the emulator does not show.

## What is left

In Display, still screens of LineageOS: the colors of the screen, the hours of the night light, and the two lines that say More.

## To decide

Where some settings went is a first proposal, which the drawing did not say: accounts, users, and the keyboard are in System, NFC and casting in Bluetooth, and printing in Sharing.
