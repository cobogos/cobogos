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
| `grid/` | The rules of the Tile Grid, with no screen: sizes, order, how gaps close (`Mosaic.kt`) |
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
