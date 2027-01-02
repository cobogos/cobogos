# CobogOS

<img src="./brand/cover-readme.svg" alt="CobogOS" width="100%">

*Leia em [português](./README.pt-BR.md).*

**What if Windows Phone were launched today?**

CobogOS is an open Android system, made in Brazil, in which everything follows one design language, **Brise**: the home screen, and also the notifications, Settings, the keyboard, the dialogs, and the apps that come with it. It is not a launcher, and it is not a theme.

<img src="./brand/screens/system.webp" alt="Four screens of CobogOS: Home with its tiles, the list of apps, the Action Center, and Settings" width="100%">

<sub>Photographed on CobogOS running in the emulator, on January 1, 2027.</sub>

> [!NOTE]
> CobogOS is being built, and there is no version to install yet. [Where it stands](#where-it-stands) says what is ready.

## The name

A **cobogó** is a hollow building block. A wall made of it gives shade and privacy, and still lets the light and the wind through. It was patented in Recife, in the northeast of Brazil, in 1929, and its name joins the first syllables of the surnames of its three creators: **Co**imbra, **Bo**eckmann, and **Gó**is.

The plural is *cobogós*. The "OS" was already there.

It suits a system made of tiles: simple blocks, one beside the other, that make a wall, and something alive behind them. The mark is three of those blocks. The color it starts with is that of fired clay, and the wallpapers are walls of cobogó.

**Brise** comes from the *brise-soleil*, the sun-breaker of modernist architecture. Each version has the name of something Brazilian, and 1.0 is **Olinda**: the city's water tower, the Caixa d'Água de Olinda, is cited as one of the first works built with cobogó.

## Where it comes from

Windows Phone did something rare: it did not imitate. It had large, light type where others had glossy buttons, flat color before that was common, and a home screen that told you things without your opening anything. And it ran smoothly on modest phones.

CobogOS starts from that, in Windows Phone 8.1 and Windows 10 Mobile, and asks what it would be now. What made it special stays. What did not age well, or confused people, is drawn again. Nothing was copied: every icon, sound, and picture is original or freely licensed.

## What sets it apart

### One system, all the way down

Most systems change the home screen and leave the rest. Here, a system screen that looks like another system is [a bug](./docs/brise/directives.md), and is fixed as one. Each surface is checked in dark and light and in the three corner styles before it counts as done.

### Tiles that are alive

A tile shows what matters without being opened, and every app has one. An app can publish to its tile through a [public API](./tiles/README.md). For those that do not, the system makes the tile from what Android already knows: notifications, what is playing, and progress.

Put each one where you want it, in the size you want. The others make room, and nobody is sent far away.

### Yours, and always beautiful

<img src="./brand/screens/yours.webp" alt="The same system in another look: Home in blue with square corners, the twelve accent colors, and the Action Center and Clock in the light theme" width="100%">

<sub>The same system in blue, with no rounding, and in the light theme.</sub>

Twelve accent colors with Brazilian names, dark or light, three corner styles, two grid densities, your own wallpaper behind the tiles or inside them, and the transparency you like. Every combination was designed to be legible. The corner style called Classic has no rounding at all, for those who want it as it used to be.

### Light and fast, and measured

Of the ways to build something, CobogOS takes the one that costs the phone least. When a feature works, [its cost is measured](./docs/testing.md#the-performance-check) before the next one starts, and the numbers are [written down](./docs/next-steps.md), including the bad ones.

### Few words, within reach

What you touch is at the bottom, near the thumb. Labels have one or two words. Back, home, and multitasking are three buttons, as they were; gestures are an option.

### Open, in everything

The code is Apache 2.0, on top of [LineageOS](https://lineageos.org). The design, [the decisions and what was rejected](./docs/adr/), and even the rules of the repositories are public. No usage data is collected.

## Where it stands

| Part | State |
|---|---|
| [Home](./home/README.md): tiles, list of apps, search, multitasking, Personalization | Written. Also runs as an ordinary app on Android 12 or later |
| [Clock](./clock/README.md): alarms, cities, timer, stopwatch | Written |
| [Phone](./phone/README.md): recent calls, keypad, people, and the screen of a call | Written |
| [Settings](./settings/README.md) | Categories, search, and Display written. The other settings still open the screens of LineageOS |
| Action Center, status bar, Settings, keyboard, first-run setup | In Brise in the image, with details left to fix |
| Settings and Camera, rewritten in Brise | Designed, and next to be written |
| [The system image](./docs/building.md) | Starts in the emulator. Not tried on a phone yet |

The [roadmap](./docs/roadmap.md) goes up to 1.0. Until then, try the [prototype](https://cobogos.org/prototype/) in your browser: it has the surfaces of the system, with the same [Brise Tokens](./brise/tokens/README.md).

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
