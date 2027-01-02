# Settings

Ten categories, each a Pivot of its sections, and one search over all of it. How it looks and behaves is in [navigation](../docs/brise/navigation.md#settings); this page says how it is built.

It is beside the Settings of LineageOS, and not in its place: a line whose screen is not written yet opens the one of LineageOS ([ADR-0014](../docs/adr/0014-settings-beside-the-one-of-lineageos.md)). Today that is all of them but the theme, colors, and Home, which Home draws.

## How it works

```mermaid
flowchart LR
    other["Another app asks<br/>for settings"] --> activity["SettingsActivity"]
    categories["Category<br/>sections, entries"] --> screen["SettingsScreen"]
    categories --> index["Index"] -->|"Found"| screen
    activity --> screen
    screen -->|"Screen"| activity
    activity -->|"intent"| lineage["Settings of LineageOS"]
    activity -->|"intent"| home["Personalization, in Home"]
```

- **The list is data.** `Category` holds every category, its sections, and their entries, in order. What is added there is drawn, and found by the search.
- **What a line opens** is a `Screen`. The ones of LineageOS are asked for by the action Android gives each, and by class where there is none.
- **The search** looks at names and descriptions, in any order, without capitals or accents. A category found opens itself. A setting found opens the section it is in.
- **Being the one that answers.** In the image it is a privileged app, so Android gives it `android.settings.SETTINGS` before the one of LineageOS. Installed as an ordinary app, Android asks which to use.

## Where things are

Under `src/main/kotlin/org/cobogos/settings/`:

| File | Holds |
|---|---|
| `Category.kt` | The categories, what each line opens, and the search. It draws nothing. |
| `SettingsScreen.kt` | What is drawn: the list, the search, and a category |
| `SettingsActivity.kt` | The app, and opening a `Screen` |

## Adding a setting

Add its name to `values/strings.xml` and `values-pt-rBR/strings.xml`, and an `Entry` in its section, in `Category.kt`. A Pivot holds at most four sections, and a test says so.

## What it costs

Measured on the emulator on 2027-01-02, as the time the main thread worked in each frame, while scrolling, opening Network, changing section, and going back, three times: 0.5 ms on average, 3.1 ms the longest, and none of 215 frames over 8 ms. From nothing it opens in 190 ms, and keeps 34 MB. It does nothing while out of sight. Nothing was measured on a phone.

## Permissions

It asks for none yet, so [`permissions.json`](./permissions.json) is empty.

## Checking a change

```sh
./gradlew :settings:testDebugUnitTest :settings:verifyRoborazziDebug
./gradlew :settings:recordRoborazziDebug   # after changing what is drawn: look at the images
```

Seen on the emulator on 2027-01-02, in the dark theme and the Soft corners: the list, the search, Network, and Wi-Fi options of LineageOS opening from it, in English, and the first two screens in Portuguese. That each action has a screen which any app may open was read in the manifest of LineageOS and asked of the image; the other lines were not touched one by one. Not tried yet: the image with this app in it.

## To decide

Where some settings went is a first proposal, which the drawing did not say: accounts, users, and the keyboard are in System, NFC and casting in Bluetooth, and printing in Sharing.
