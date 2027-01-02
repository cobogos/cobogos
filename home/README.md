# Home

The launcher of CobogOS: the Tile Grid, the App List, the Shelf, multitasking, and Personalization. The tile service is in the same app, so a Tile is drawn from memory, with no call between processes.

It runs in two ways, from the same code:

| | As an ordinary app | In the image |
|---|---|---|
| How it gets there | `./gradlew :home:installDebug` | `vendor_cobogos` puts it in place of the upstream launcher |
| Being the home screen | The user chooses it. Personalization has a button for it while another launcher is in charge. | Always |
| Multitasking | Only apps opened from Home, without pictures | Every recent app, with its picture |
| Theme, Accent, Corner Style | Change Home | Change the whole phone |
| Tiles from notifications and media | After the user allows it in Settings | From the first start |

In the image Home starts before the phone is first unlocked, because SystemUI connects to `RecentsService` while it starts, and the user's files cannot be read yet. Whatever reads them that early waits in `whenUnlocked`, of [`Unlock.kt`](./src/main/kotlin/org/cobogos/home/system/Unlock.kt).

`HomeApplication` chooses between them by asking whether it has the permission. Each permission and its reason is in [`permissions.json`](./permissions.json).

## How it works

```mermaid
flowchart LR
    apps["AppRepository<br/>installed apps"] --> model
    grid["GridStore<br/>the user's arrangement"] --> model
    store["TileStore<br/>what apps published"] --> model
    sources["PlatformSources<br/>notifications, media"] -->|"derive()"| model
    prefs["PreferenceStore"] --> model
    model["HomeModel"] -->|"HomeState"| screen["HomeScreen"]
    screen -->|"HomeActions"| model
    other["Any app"] -->|"tile API"| provider["TileProvider"] --> store
    prefs --> follow["SystemAppearance<br/>theme and overlays of the phone"]
```

`HomeModel` is the only place where these meet. It gives one `HomeState`, and the screen draws it and decides nothing. Everything on the left is an interface or takes its storage from outside, so tests replace it.

When a Tile is drawn, what the app published comes first, then what the system derives, and last the icon.

## What sits on the wallpaper

The status bar and the two buttons under the Tiles have no surface behind them, so Home looks at the picture to choose dark or light for each ([the rule](../docs/brise/status-and-actions.md)). `Wallpaper.kt`, in `system/`, takes the band of the picture behind each one, and counts over how many of its points black and white reach a contrast of 3 to 1. Once the Tiles scroll up behind the status bar, it is light.

Reading the picture needs a permission that only the image gives. As an ordinary app, and with a live wallpaper, Home uses the hint Android gives for the whole picture.

## Where things are

Under `src/main/kotlin/org/cobogos/home/`:

| Package | Holds |
|---|---|
| (root) | `HomeApplication` makes everything once; `HomeActivity` is the screen; `HomeModel` joins the data; `Preferences.kt` keeps the user's choices and arrangement |
| `apps/` | The list of apps, search, and the symbol of each app: its own, then Lawnicons, then its icon |
| `grid/` | The rules of the Tile Grid, with no screen: sizes, the mosaic it starts as (`Mosaic.kt`), and where a dropped Tile lands and who makes room (`Placement.kt`) |
| `tiles/` | The tile service: `TileProvider` is its door, `TileStore` keeps what was published, `Derivation.kt` makes a Tile from notifications and media |
| `ui/` | What is drawn: the grid, one Tile (`TileView.kt`), the App List, the Shelf, and their motion |
| `recents/` | Multitasking: the screen, the service SystemUI calls, and the two sources of recent apps |
| `personal/` | Personalization |
| `system/` | What Home changes in the rest of the phone |

The build makes the app smaller and renames what it can. A method that the platform calls by name, on a class the app does not carry, is listed in [`keep.pro`](./keep.pro).

The `aidl/` files and [`platform/stubs`](../platform/README.md) describe the parts of Android that the public SDK leaves out.

## Rules to keep

- **An app only changes its own Tiles.** `TileProvider` takes the caller from the system, never from what the call says, and rebuilds any intent it is given so that it can only lead back into the app that sent it.
- **What an app sends is limited.** Text and rows are cut, and publishing too often is delayed by `PublishLimit`.
- **The new overlay goes on before the old one goes off**, so the factory look never flashes when the Accent changes.
- **Nothing reads the disk on the main thread.**

## Tests

```sh
./gradlew :home:testDebugUnitTest :home:verifyRoborazziDebug
```

| Test | Covers |
|---|---|
| `TileGridTest` | The rules of the grid |
| `TileServiceTest` | Publishing, limits, and Derived Tiles |
| `HomeModelTest`, `AppsTest`, `SymbolsTest` | Joining the data, the list of apps, and symbols |
| `HomeScreenTest`, `RecentsTest`, `PersonalizationTest` | What touching does |
| `SystemAppearanceTest` | Which overlays each choice turns on |
| `HomeScreenshotTest` | Each screen against its approved image in `src/test/screenshots/` |

To change something here, start from [changing.md](../docs/changing.md).

## What it costs

Measured on the emulator on 2027-01-01, on the image of that day, before and after the first review. The emulator draws with the graphics card of a computer, so its frame times only compare one version with another. Nothing was measured on a phone yet, battery included.

| What | Before | After |
|---|---|---|
| Times Home woke in 20 s with another app in front and one Tile counting down | 60 | 0 |
| GPU memory of Home after leaving multitasking, once Android has cleaned up | 29 MB, kept | 3 MB |
| Late frames while Tiles leave and arrive, eight rounds one after the other | 3 in 114 | 3 in 114 |

| Late frames, with the version after the review | Wallpaper behind the Tiles | Inside the Tiles |
|---|---|---|
| Scrolling the Tile Grid | 2 and 3 in about 225 | 0 in 40, 8 in 217 |
| Tiles leaving and arriving | 5 in 115 | 5 in 116 |

The two places of the wallpaper cost the same within what one round differs from the next, so the setting says nothing of it to the user. It is measured again on a phone, where the GPU is the one that counts.

To measure: no build running, the versions compared installed in the same way, and `cmd package compile -m speed -f org.cobogos.home` first. Without that, the same Home gave from 3 to 38% of late frames.

Since 2027-01-02 the app is asked for while the last Tile leaves. Opening Phone and coming back, three or four times over, the main thread worked 0.8 ms a frame on average before, and from 0.5 to 0.9 ms in three rounds after. The slowest frame, one in which Home draws every Tile again, took 14.8 ms before, and 6.7, 9.3, and 19.7 ms after: it varies more between rounds than between versions, and can pass the 8 ms of the [performance check](../docs/testing.md#the-performance-check). In SystemUI, putting the wallpaper behind Home costs nothing each frame: its slowest was 0.5 ms.

What keeps it so, and has to stay:

- The list of apps is put in order when an app comes or goes, and not at each notification or key pressed (`HomeModel`).
- A notification changes only itself. The picture of a song is copied when the song changes (`TileListener`).
- Only the cards near the screen have a picture, and multitasking leaves none behind (`Cards`). Android's own notice of a new picture is listened to only while multitasking is open.
- What moves in a Tile asks by itself whether it is seen (`LocalTilesLive`). The answer is not passed down as a value, which would compose every Tile again.
