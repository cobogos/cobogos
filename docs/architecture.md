# Architecture

CobogOS is LineageOS with its system UI layer replaced or restyled so that every System Surface is presented in Brise. This page shows how the pieces fit. The reasons behind each choice, and the alternatives rejected, are in the [decision records](./adr/).

## The layers

```mermaid
flowchart TB
    subgraph own["CobogOS's own code (repository: cobogos)"]
        tokens["Brise Tokens<br/>single source"]
        brise["Brise library<br/>Compose components"]
        home["Home<br/>Shelf · Tile Grid · App List · multitasking"]
        tiles["Tile service<br/>and public tile API"]
        clock["Clock"]
        phone["Phone"]
    end
    subgraph forks["Forks of LineageOS, as rebased patch series"]
        sysui["SystemUI"]
        settings["Settings"]
        fw["Framework theme"]
    end
    subgraph up["Upstream, unmodified"]
        core["Core apps, Adapted through the theme"]
        los["LineageOS 24 / Android 17"]
    end
    tokens --> brise
    tokens -->|generated XML| fw
    brise --> home
    brise --> clock
    brise --> phone
    brise --> sysui
    brise --> settings
    tiles --> home
    fw --> core
    home --> los
    clock --> los
    phone --> los
    sysui --> los
    settings --> los
    core --> los
```

| Layer | What it is | Strategy |
|---|---|---|
| Brise Tokens | Every value of Brise, defined once in the Design Tokens format and generated for Compose and for XML | Own code ([ADR-0007](./adr/0007-compose-and-a-single-source-of-brise-tokens.md), [ADR-0009](./adr/0009-design-tokens-format-with-an-in-house-generator.md)) |
| Brise library | The components: Pivot, Command Bar, lists, buttons, dialogs, controls | Own code |
| Home | Shelf, Tile Grid, App List, and multitasking | Replaces the upstream launcher ([ADR-0002](./adr/0002-transformation-strategy-per-component.md)) |
| Tile service and tile API | Assembles every Tile's content and exposes the public API | Own code ([ADR-0003](./adr/0003-system-rendered-tiles-with-derived-content.md)) |
| Clock | Alarms, world clock, timer, and stopwatch | Own code, in place of the app of LineageOS ([ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md)) |
| SystemUI | Lock screen, status bar, notifications, quick controls, volume, power menu | Fork, modified in the presentation layer |
| Settings | Root in categories, and each setting in Brise | Own code, beside the app of LineageOS until every screen is written ([ADR-0014](./adr/0014-settings-beside-the-one-of-lineageos.md)). That one is overlaid. |
| Framework theme | Type, color, shape, motion, dialogs, sounds, system-wide | Resource overlays and minimal patches |
| Core apps | Phone, messages, contacts, calculator, files, camera, gallery, browser | Phone and camera to be rewritten in Brise for 1.0 ([ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md)); the others adapted first, rewritten later ([ADR-0004](./adr/0004-core-apps-adapted-first-rewritten-later.md)) |
| Base | LineageOS 24 (Android 17) | Tracked by weekly rebase ([ADR-0006](./adr/0006-rebased-patch-series-on-latest-upstream.md)) |

The project's own code is Kotlin with Jetpack Compose, under the package prefix `org.cobogos`.

## How a Tile gets its content

```mermaid
flowchart LR
    app["App using the tile API"] -->|data in a Tile Template| svc["Tile service"]
    notif["Notifications"] --> derive["Derivation"]
    media["Media session"] --> derive
    live["Live progress"] --> derive
    derive -->|data in a Tile Template| svc
    svc --> grid["Tile Grid<br/>the system draws"]
```

Content published through the tile API takes precedence. Without it, the Tile is a Derived Tile. Either way the system receives data in a Tile Template and does the drawing itself, which is why the Tile Grid cannot Leak.

Notifications, the media session, and live progress are privileged platform features. Each sits behind an interface with a test implementation, so Home and the tile service also run as ordinary apps on unmodified Android.

## User preferences

Eight preferences apply to the whole system. Six have a small closed set of values, validated in advance; Tile Transparency and Action Center Transparency are sliders. All resolve to Brise Tokens identically in Compose and in XML.

| Preference | Values | Factory default |
|---|---|---|
| Corner Style | Classic, Soft, Modern | Modern |
| Theme | Dark, Light | Dark |
| Accent | Twelve colors, or follow the wallpaper | Cobogó |
| Grid Density | Four, Six | Four |
| Wallpaper Place | Behind the Tiles, Inside the Tiles | Behind the Tiles |
| Tile Transparency | A slider, with a value for each Wallpaper Place | 15% behind, 50% inside |
| Action Center Transparency | A slider | 0% |
| Motion Level | Full, Reduced | Full |

One system setting sits beside them. It changes behavior, not Brise Tokens.

| Setting | Values | Factory default |
|---|---|---|
| System navigation | Buttons (back, home, multitasking), Gestures | Buttons |

Home applies the theme, the Accent, and the Corner Style to the whole phone: it sets Android's night mode and turns on the overlay of each choice ([ADR-0011](./adr/0011-xml-follows-preferences-through-resource-overlays.md)). As an ordinary app it changes only itself.

## How SystemUI reaches multitasking

The resource `config_recentsComponentName` names the component that presents recent apps, and `vendor_cobogos` sets it to Home. SystemUI connects to a service in that package that answers the action `android.intent.action.QUICKSTEP_SERVICE`, hands it the door to split screen, and calls it when the multitasking button is pressed. The platform gives the pictures of recent apps, and the right to close them, only to an app signed with its key, which is why each permission is listed in `home/permissions.json`. As an ordinary app, Home shows only what it opened itself.

## Two build tiers

```mermaid
flowchart LR
    subgraph app["App tier: seconds, any laptop"]
        src["cobogos repository"] --> gradle["App build"]
        gradle --> apks["Components, compiled"]
        gradle --> t["Tests: logic, appearance, Brise rules"]
    end
    subgraph sys["System tier: hours, a large machine"]
        manifest["manifest"] --> tree["LineageOS tree and forks"]
        vendor["vendor_cobogos"] --> tree
        apks --> tree
        tree --> image["System image"]
        image --> boot["Test: boots on the emulator, every surface captured"]
    end
```

| Tier | Builds | Where | When |
|---|---|---|---|
| App | The project's own components, as ordinary Android projects | Any laptop; GitHub-hosted runners in CI | Every change |
| System | The full image | A large machine; the creator's workstation to begin with | Less often, and on request |

The components have one build definition. The image build compiles them from source with it and includes the results ([ADR-0008](./adr/0008-one-build-definition-prebuilt-into-the-image.md)). A full build stays possible on anyone's own machine, and the build guide must cover it.

## Targets

The emulator and a Generic System Image are the primary targets ([ADR-0001](./adr/0001-lineageos-base-with-device-agnostic-targets.md)). The emulator is the reference for development, CI, and verifying Full Immersion. The first test phone is a Redmi 12 4G (`fire`), which receives the GSI.

Each release ships in two variants from the same build: a vanilla image, which is the reference, and one with Google apps ([ADR-0005](./adr/0005-two-variants-and-no-integrity-bypass.md)).

## Repositories

All in the `cobogos` organization on GitHub. How they connect, and what they depend on, is in [repositories.md](./repositories.md).

| Repository | Holds | Upstream |
|---|---|---|
| `cobogos` | All of the project's own code and documentation: Brise Tokens (`brise/tokens/`) and their generator (`tools/tokens/`), the tools that produced the brand files and that drive the prototype (`tools/brand/`, `tools/prototype/`), the Brise library, Home, the tile service and API, the Surface Inventory, decision records, the glossary, the brand files (`brand/`), and the Brise prototype (`prototype/`) | None |
| `manifest` | Which repositories make up the system, and at which version | None |
| `vendor_cobogos` | System build configuration: what goes into the image, typeface, sounds, framework theme resources | None |
| Forks | One per LineageOS repository that needs a patch, created only when its first patch exists, keeping its original name | Yes |
| `website` | The site at `cobogos.org`. This repository is private; the others are public. It takes the generated Brise Tokens, the typeface, and the brand files from `cobogos`. | None |

The tile API may move to a repository of its own if third-party apps come to depend on it with independent versioning. That is a possibility, not a plan.
