# Next steps

Where the work stands and what to do next, in order. Read this first when picking the project up. It is the one page here that is expected to go stale: update it as steps are done, and delete a step once it is finished and recorded elsewhere.

## Where the work stands

Five repositories exist, in the `cobogos` organization on GitHub:

| Repository | Holds | Visibility |
|---|---|---|
| `cobogos` | The specification, Brise, Home, the tile API, and the prototype. The Android code is on the branch `feat/v1`, not yet on `main`. | Public since 2026-12-30 |
| `website` | The single-page site for `cobogos.org` | Private |
| `vendor_cobogos` | What goes into the image | Public since 2027-01-01. Its links to the Android code of `cobogos` open once `feat/v1` is on `main` |
| `manifest` | Which repositories make up the system | Public since 2027-01-01 |
| `android_frameworks_base` | The fork with the Action Center, on the branch `cobogos-0.6` | Public since 2026-12-31: a fork of a public repository cannot be private |
| `android_packages_apps_SetupWizard` | The fork with first-run setup, on the branch `cobogos-0.6` | Public since 2026-12-31, for the same reason |

The three steps that come before the first version number are done at working level (see [roadmap.md](./roadmap.md)): the brand identity, the Brise prototype, which the maintainer closed on 2026-12-30, and the website. Home, the tile API, and the build configuration of the image are written. The first image for the emulator started on 2026-12-31, and the Action Center and Settings have the look of Brise in it since the same day.

Also on 2026-12-31, designed and built in the prototype, and not in Android: [first-run setup](./brise/first-run.md), [Phone](./brise/phone.md), [Camera](./brise/camera.md), the categories of [Settings](./brise/navigation.md#settings), and [unlocking](./brise/lock-screen.md#unlocking). The rules they share were written as the [directives of the interface](./brise/directives.md).

## What only the maintainer can do

These need the maintainer's own hands or judgment. An agent prepares them and stops.

1. **Keep tuning the motions.** The maintainer watched the prototype and accepted the values in [brise/motion.md](./brise/motion.md) for the first version. They are adjusted little by little from here, and on a real device at 0.3 Home.
2. **Read the website's words.** They are in `js/site.js` of the website repository, in English and Portuguese.
3. **Upload the organization's avatar** on GitHub, from `brand/avatar-512.png`. This cannot be done from the command line.
4. **When there is time, and blocking nothing:** choose the core sounds ([brise/sound.md](./brise/sound.md) lists them), and request the bootloader unlock of the Redmi 12, which can take weeks and wipes the phone.

## Next, in order

### 1. Confirm the contact address

The website is online at `cobogos.org`. `cobogos.dev`, `www.cobogos.dev`, and `www.cobogos.org` redirect to it, and so does plain HTTP. Mail for `contato@cobogos.org`, the address the contribution files give, is routed by Cloudflare: send it a message from another account and confirm that it arrives.

### 2. Milestone 0.1, Foundation

See [roadmap.md](./roadmap.md) for what it delivers and when it is done. The first tasks:

- **Walk the system.** Open each System Surface in the image, in the three Corner Styles and both themes, and correct [the Surface Inventory](../surfaces/README.md). In the first setup, walked from a clean install on 2027-01-01 in the dark theme and the default Corner Style, the title Internet starts with a capital: Settings uses the same text in a list, so it waits for Settings.

### 3. The apps

[ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md) says which are rewritten, and that every other one is redesigned. In order:

1. [Phone](../phone/README.md) is in the image. [Settings](../settings/README.md) has its categories, its search, and the controls of Display. The other lines open the screens of LineageOS. Now write those, Network and Personalization first. Then Camera.
2. Draw the others in the prototype, one by one: messages, contacts, calculator, files, gallery, browser, calendar, music, and recorder. Then adapt each to its drawing.

### Review everything built so far, before the next app

Asked for by the maintainer: part by part and screen by screen, against the prototype, the [directives](./brise/directives.md), and [the performance check](./testing.md#the-performance-check), which is newer than all of it. What does not pass is done again. Phone starts when the whole list has passed.

| In order | What is looked at |
|---|---|
| 1. Home | Scrolling with each Wallpaper Place, the Turnstile, arranging, the live Tiles, the App List, the Shelf, multitasking, the Personalization, starting, and what goes on with the screen off |
| 2. The Action Center | Opening and closing, a long list of notifications, the Quick Controls |
| 3. Settings | Opening each category, scrolling, the title that shrinks |
| 4. Clock | The stopwatch and the timer on screen, the alarm, what runs with nothing set |
| 5. Setup, the navigation bar, and the boot | Time to start, and what stays in memory after setup |
| 6. The Brise library | What every screen above shares: a cost here is paid everywhere |

Measured on the emulator on 2027-01-01, as the time the main thread worked in each frame. Nothing was measured on a phone. Home is compiled ahead in the image. Installed as an app and not yet compiled by Android, the same drag had 4 frames in 300 over 8 ms, the longest 12 ms.

| What | Frames | Average | Longest | Over 8 ms |
|---|---|---|---|---|
| Home, opening an app and coming back | 95 | 0.5 ms | 8.1 ms | 1 |
| Home, scrolling the Tile Grid | 120 | 0.9 ms | 4.2 ms | 0 |
| Home, one Tile counting and three turning over together, in 12 s | 63 | 1.2 ms | 6.8 ms | 0 |
| Home, a Tile dragged over the others, which make room and go back, in 9 s | 280 | 0.6 ms | 4.2 ms | 0 |
| Home, scrolling the App List | 153 | 1.3 ms | 5.1 ms | 0 |
| Action Center, scrolling 12 notifications | 226 | 0.9 ms | 3.1 ms | 0 |
| A call and then a message arriving, as the band | 160 | 1.3 ms | 11 ms | 5 |
| The same, as the card of Android it replaced | 153 | 2.0 ms | 21 ms | 6 |
| Settings, scrolling the first page | 211 | 0.4 ms | 1.5 ms | 0 |
| Settings, scrolling Display, Internet, Sound, and All apps | 90 to 120 each | 0.4 to 1.0 ms | 3.2 ms | 0 |
| Clock, swiping between its pages | 156 | 1.8 ms | 7.5 ms | 0 |
| Clock, a timer running for 10 s | 80 | 0.3 ms | 0.8 ms | 0 |
| Clock, the stopwatch running for 10 s | 198 | 0.4 ms | 1.3 ms | 0 |
| The keyboard, opening and closing three times | 15 | 1.3 ms | 6.1 ms | 0 |
| The keyboard, 20 keys touched | 25 | 1.3 ms | 3.3 ms | 0 |

Opening the Action Center, the heaviest frame has 6 ms of work. With nothing happening, SystemUI worked 3 ms in 15 s. From nothing, Home opens in about 150 ms, Settings in 294 ms, its inner pages in 212 to 334 ms, and Clock in 184 ms.

Starting, the emulator was ready 10.3 s after it was turned on and showed the lock screen at 16.8 s: the 6.5 s between are the boot animation, which finishes its turn (up to 1.8 s) and then closed in 4.1 s. The closing was made 2 s on that day. On 2027-01-01 it took 3.3 s: the part with the name has 73 frames and took 2.5 s, about 29 a second where 60 are asked. Android reads each picture from the archive as it draws it. Whether a phone keeps up is not known; if it does not, the closing needs fewer or smaller pictures. With nothing opened, 1.2 GB of memory was in use, of which SystemUI had 167 MB, Clock 30 MB, and Home 26 MB. An alarm sounded after a restart with the phone still locked by a PIN.

Seen and not yet right: the inner pages of Settings have their title in another weight and with a capital, and the volume icons of Android; in setup, "Internet" has a capital and the other titles do not.

The keyboard had 35 MB in memory after typing. [What each piece of the Brise library costs](../brise/library/README.md#what-it-costs) was measured too, and touch and icons were made cheaper.

The Soft and Classic corners were looked at in Home, the Personalization, Settings, Clock, the Action Center, and multitasking, in the dark theme.

### Opening an app and coming back, in Home

How it goes is in [motion](./brise/motion.md#arriving-at-the-tile-grid). Seen on 2027-01-02 in films of the emulator, frame by frame, with Phone, in the Soft corners and both themes: nothing is black on the way back, by Home or by Back. The wallpaper is alone for a frame or two when the app is in memory, and for three or four, about 0.1 s, when it has to start.

Left to do:

- An app that has to start shows an empty window first. In the light theme it is beige, which is Android's color and not the background of Brise.
- After the lock screen leaves, the Tiles appear at once, without their arrival.

### Measure the wallpaper inside the Tiles on a phone

Asked for by the maintainer. On the emulator the two [Wallpaper Places](./brise/tile-grid.md#wallpaper-place) [cost the same](../home/README.md#what-it-costs). If on a phone the one inside the Tiles is worse, the setting says so to the user, in a line under it.

### 4. A notification arriving

It is [designed](./brise/status-and-actions.md#a-notification-arriving) and in the prototype, and the band is in the fork of SystemUI. What it does not do yet:

- The actions of a message always show. In the design they show when the band is pulled down. To decide with the maintainer.
- When another arrives, the words fade in. In the design they turn over.
- Over something in full screen it is not one thin line.
- A card that made a sound has the bell of Android beside its title.
- The messaging app of LineageOS shows its old unread messages again each time one arrives.

### 5. The lock screen, and every way to unlock

Asked for by the maintainer on 2027-01-01: it has to be the same as the prototype, in every case of unlocking. What is built, and how it differs, is in [lock-screen.md](./brise/lock-screen.md#in-the-image): the screen, the swipe, the PIN, the pattern, the password, the fingerprint, the face, and the PIN and PUK of the SIM card, each with its errors. What is left:

- The page that About the owner opens, in [Emergency](./brise/phone.md#emergency), is still Android's, which makes it a Leak. Emergency itself is a screen of Phone, as the maintainer decided on 2027-01-02.
- The PIN of the SIM card with two cards, and with an eSIM. It was seen with one card.
- The frames over 8 ms when the phone wakes and opens, in [what it costs](./brise/lock-screen.md#what-it-costs).
- On a phone that can blur a window, whether the picture behind the PIN is blurred. The emulator cannot.
- To decide with the maintainer: with the Action Center closed while the phone is locked, as designed, the flashlight needs an unlock.

The website still shows the lock screen of the prototype, and says so.

### 6. Checks in every repository

Asked for by the maintainer: as many automatic checks as each repository can use, for security, safety, tests, integrity, lint, pull requests, and commit messages. `cobogos` has [most of them](./testing.md). The others lack:

| Repository | Has | Lacks |
|---|---|---|
| `cobogos` | Commit format, links, tokens, icons, rules, Android tests and screenshots, prototype, secrets, lint, CodeQL for Python, JavaScript, and the workflows | CodeQL for Kotlin, Android Lint, a review of new dependencies |
| `vendor_cobogos`, `manifest` | Unit tests, commit format, secrets, lint | The revisions of the manifest exist, CodeQL |
| The two forks | Nothing of ours | Commit format, sign-off, and secrets in our patches only, and the patch count |
| `website` | Commit format, secrets, lint | Links, valid HTML, accessibility, and that the prototype is the one of `cobogos` |

Each check added is then required in [`tools/github/repositories.json`](./repositories.md#settings-on-github). The checks that are the same everywhere are in [`.github`](https://github.com/cobogos/.github). Every repository also gets what a contributor looks for: README, license, how to contribute, conduct, security, and the templates of issues and pull requests.

### 7. Images other than the emulator's

[building.md](./building.md) and [installing/](./installing/README.md) say what was tried and what was not. A phone, a Generic System Image, and a build from an empty machine come next.

## How to check work here

| To check | Do |
|---|---|
| The token files and generator | `python3 -m unittest discover tools/tokens` |
| Commit messages, before a pull request | `python3 checks/commits/check_commits.py main..HEAD`, with the script of [`.github`](https://github.com/cobogos/.github) |
| Links between the documents | `python3 tools/ci/check_links.py` |
| That everything is documented | `python3 tools/ci/check_docs.py` |
| Values written by hand in Kotlin | `python3 tools/rules/check_kotlin.py` |
| The Android code | `./gradlew verifyRoborazziDebug testDebugUnitTest` |
| That the generated files are current | `python3 tools/tokens/brise_tokens.py build`, then the tests |
| The generated Kotlin and XML | `python3 tools/tokens/check_compose.py` and `python3 tools/tokens/check_resources.py`, with `ANDROID_HOME` set |
| The behavior of the prototype | `node --test tools/prototype/test/placement.test.mjs tools/prototype/test/prototype.test.mjs` |
| Secrets in the history | `checks/secrets/check_secrets.sh <directory>`, of the same repository |
| The icons | `python3 tools/icons/brise_icons.py`, then `python3 -m unittest discover tools/icons` |
| A surface of the prototype | `tools/prototype/drive.sh <name> '<javascript>'`, then look at the screenshot it writes |
| The website | In the website repository, `tools/realtime-shot.sh`, then look at the screenshot |

Three things learned while building the prototype, written into [testing.md](./testing.md):

- An assertion about a surface can pass while the surface is drawn in the wrong place. Look at the screenshot.
- Headless Chrome with virtual time does not advance animations reliably. Set `data-motion="reduced"` to see final states, or take the screenshot in real time.
- Motion cannot be verified from a screenshot. Say that it was not watched.

## Working with the maintainer

- Decisions are the maintainer's. Ask, one question at a time, with the options and a recommendation; never infer.
- Show before asking, when the decision is visual.
- Say what was verified, what was only measured, and what was not checked.
- Commits and pull requests carry only the author's name: no tool attribution anywhere in the repository.
- Publishing, making a repository public, and anything else that cannot be undone wait for an explicit yes.
