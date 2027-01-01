# CobogOS

<img src="./brand/cover-readme.svg" alt="CobogOS" width="100%">

*Leia em [português](./README.pt-BR.md).*

CobogOS is an open Android distribution in which the whole system, not just the home screen, follows one design language: **Brise**. Lock screen, notifications, Settings, system dialogs, and the bundled apps all belong to the same system. It is not a launcher.

Brise descends from Windows Phone 8.1 and Windows 10 Mobile and is modernized: large, light typography, flat color, a grid of live tiles, and motion with a rhythm of its own.

## Status

CobogOS is in development, and there is no version to install yet.

- **[Home](./home/README.md)** is written: the Tile Grid, the App List, the Shelf, multitasking, and Personalization. It runs as an ordinary app on Android 12 or later, built from this repository.
- **[Clock](./clock/README.md)** is written: alarms, other cities, a timer, and a stopwatch. It is the first of the four apps rewritten in Brise.
- **[The tile API](./tiles/README.md)** lets any app publish to its Tile.
- **The system image** is being put together for the emulator.
- Everything can be seen in the [Brise prototype](./prototype/README.md): open `prototype/index.html` in a browser and use the system's surfaces, with every value coming from the real [Brise Tokens](./brise/tokens/README.md).

See the [roadmap](./docs/roadmap.md) for what comes first.

## The idea

- **Full Immersion.** You never see a different system underneath. A system screen outside Brise is treated as a bug.
- **Light and fast.** Windows Phone ran smoothly on modest phones, and that was part of what it was. Every feature is built the way that costs the phone least, and is measured when it is finished.
- **Live tiles for every app.** The system draws every tile. Apps can publish to their tile through a public API; for those that do not, the system builds the tile from what Android already exposes: notifications, what is playing, and live progress.
- **Yours to shape, within a designed range.** Corner style, accent color, theme, grid density, and motion are choices with a few validated values each, so none of them can make the system ugly or illegible. Tile transparency is a slider, as it was in Windows 10 Mobile. The corner style called Classic has no rounding at all, for those who want it exactly as it used to be.
- **Three buttons at the bottom.** Back, home, and multitasking are there by default, as they were. Gestures are an option.
- **Open.** Apache 2.0, built on LineageOS, made to run on many phones rather than one.

## The name

A cobogó is a hollow building block that lets light and air through a wall. It was patented in Recife, Brazil, in 1929, and its name joins the first syllables of its three creators' surnames: Coimbra, Boeckmann, and Góis. The plural, *cobogós*, already ends in "OS".

Brise comes from the brise-soleil, the sun-breaker of modernist architecture. Version 1.0 is codenamed "Olinda": the Caixa d'Água de Olinda is cited as one of the first works built with cobogó.

## Known limitations

These are stated up front so nobody is surprised.

- **Banking and payment apps may not work.** Some fail Google's integrity checks on any phone with an unlocked bootloader. CobogOS ships no workaround for this.
- **Your phone must allow it.** Installing any alternative system requires unlocking the bootloader, and some manufacturers no longer permit that.
- **The first version updates by hand.** You flash each new image from a computer.
- **Third-party apps keep their own look.** Brise covers the system; no system can restyle other people's apps.

## Documentation

| Document | What it holds |
|---|---|
| [Architecture](./docs/architecture.md) | How the system is put together |
| [Repositories and dependencies](./docs/repositories.md) | What each repository is, and how they connect |
| [How to change something](./docs/changing.md) | Which file holds what, and what to run after |
| [Building the image](./docs/building.md) | From the source to a CobogOS that starts, and what the machine needs |
| [Installing](./docs/installing/README.md) | What can be installed today, and a page for each phone |
| [How documentation is written](./docs/documentation.md) | Where each fact lives |
| [Brise](./docs/brise/README.md) | The design language, chapter by chapter |
| [Glossary](./CONTEXT.md) | The project's vocabulary |
| [Decisions](./docs/adr/) | The decisions with real trade-offs, and what was rejected |
| [Roadmap](./docs/roadmap.md) | Milestones up to 1.0 "Olinda" |
| [Deferred and out of scope](./docs/deferred.md) | What is not in the first version, and why |
| [Testing](./docs/testing.md) | How CobogOS is verified |
| [Releases](./docs/releases.md) | Versions, codenames, signing, and updates |
| [Brand](./docs/brand.md) | Names, mark, and wordmark |
| [Prototype](./prototype/README.md) | Brise in a browser, on the real tokens |

## Contributing

Read [CONTRIBUTING.md](./CONTRIBUTING.md) and the [Code of Conduct](https://github.com/cobogos/.github/blob/main/CODE_OF_CONDUCT.md). To report a security problem, see [SECURITY.md](https://github.com/cobogos/.github/blob/main/SECURITY.md). Open questions are listed in [docs/decisions.md](./docs/decisions.md).

## License

Code is licensed under the [Apache License 2.0](./LICENSE). Documentation and the Brise specification are licensed under [Creative Commons Attribution 4.0](https://creativecommons.org/licenses/by/4.0/). The name CobogOS and its mark are covered by the [trademark policy](./TRADEMARKS.md).

CobogOS is an independent project. It is not affiliated with Microsoft, Google, or the LineageOS project.
