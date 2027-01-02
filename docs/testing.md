# Test strategy

## Four layers

| Layer | Verifies | Runs on | When |
|---|---|---|---|
| 1. Logic | Rules with no screen: how a Derived Tile is assembled from a notification, where a dropped Tile lands and who makes room, how a change of Grid Density reorganizes the layout | Any machine, no emulator | Every pull request |
| 2. Appearance | A screenshot of each component and screen, compared with an approved reference image, across the full matrix: three Corner Styles, two themes | Any machine, no emulator | Every pull request |
| 3. Brise rules | Static analysis that fails a color, radius, type size, or duration written by hand instead of coming from a Brise Token | Any machine | Every pull request |
| 4. System | The full image boots on the emulator, reaches Home, and a script opens every surface in the Surface Inventory and captures it | The system-tier build machine | Every full build |

Layers 1 to 3 fit GitHub-hosted runners.

## Unit and integration tests

**Unit tests** cover logic in isolation and belong to layer 1.

- New behavior arrives with a test. For logic, the test is written first.
- A bug fix arrives with a regression test that fails before the fix.
- A test depends on nothing outside itself: no network, no real clock, no device state.

**Integration tests** cover the places where components meet, wherever such a seam exists.

| Seam | What the test proves |
|---|---|
| Tile API ↔ Home | An app publishing through the public tile API gets the Tile it described, in every Tile Size |
| Notifications, media session, live progress → Derived Tile | Each platform source, replaced by a test implementation, produces the expected Derived Tile |
| Preference → Brise Tokens | Changing Corner Style, theme, Accent, or Motion Level changes the resolved tokens in Compose and in XML alike |
| Token source → generated files | The generator's output matches the single source for every technology |

Privileged platform features (reading the media session, listening to notifications) sit behind an interface with a test implementation, so components run and are tested as ordinary apps on unmodified Android.

## The Surface Inventory is data

The Surface Inventory is a structured file in the repository. Each System Surface has an identifier, how to open it automatically, its state (Native, Adapted, or Leak), and the state of its icons.

- The layer-4 script reads it to know what to capture.
- A generated gallery shows every surface in the three Corner Styles and two themes, which is how a person spots a Leak at a glance.
- The first-version exit criterion (zero Leaks) is a query against the file.

## Performance

Smoothness is an acceptance criterion (see [Brise motion](./brise/motion.md)). Tile Grid scrolling and the Turnstile are measured with Android's own frame-timing tooling in two places:

- On the emulator, on every full build, only to detect regressions between versions. Emulator numbers are not absolute.
- On the reference device, by hand, before every release. This is where the threshold applies.

A threshold exists and is mandatory. Its value is fixed at the first milestone that has something to measure, against the reference device's verified refresh rate.

### The performance check

Decided by the maintainer on 2027-01-01: every feature and every screen is checked when it is finished, and the next step of the [roadmap](./roadmap.md) starts after the check passes.

**Before writing it**, ask which way costs the phone least ([ADR-0013](./adr/0013-light-and-fast.md)). The question is asked of everything; how long it takes depends on how often the thing runs. For a plain screen of text and buttons it is a moment's thought. For what runs at each frame, in the background, or all the time: list the ways, read how Android does each, and write down which was chosen and why, in the page that owns the feature. [Wallpaper Place](./brise/tile-grid.md#how-it-is-drawn-and-why) is an example.

**When it is finished**, measure it against the same thing before the change, or against the nearest screen that exists:

| What | Ask | Measure with |
|---|---|---|
| Processor | Does anything run again that did not change? Does it run on the main thread and could it not? | `dumpsys gfxinfo <package> framestats`; `dumpsys cpuinfo` |
| GPU | How many times is a pixel drawn? Does anything see-through get a buffer of its own? | Debug GPU overdraw, in the developer options; `dumpsys gfxinfo <package>` |
| Memory | Is a picture kept larger than it is shown, or kept after it left the screen? | `dumpsys meminfo <package>`, before, during, and after |
| Battery | What goes on with the screen off? Does it ask again and again for what Android could announce? | `dumpsys batterystats`, `dumpsys alarm`, `dumpsys jobscheduler` |

**Count the work of a frame, and not only the late frames.** On the emulator a frame is late for reasons that are not ours: the first one after a window appears waits some 20 ms for its surface. A Perfetto recording with `sched/sched_switch` and the `view` and `gfx` categories tells the time the main thread worked from the time it waited. The work has to stay under 8 ms in every frame, which is a whole frame at 120 Hz.

**It passes** when it is no worse than what it is compared with, or when the cost is known and the maintainer accepts it. A cost the user can avoid, by choosing another option, is said in one line under that option.

Write the numbers, the device they came from, and what was not measured in the pull request. Numbers from the emulator only compare one version with another; how long a battery lasts counts only on a phone. Until there is a phone, say that it was not measured.

**Battery is thought of from the start, without waiting for a phone.** What spends it can be counted anywhere: how often the phone is woken, how long the processor works with the screen off, what stays running, and how often something is drawn while nothing changes. Each feature says what it does of these, and the answer to aim for is nothing at all.

## What stays manual

- Real-device testing before each release, following a checklist: calls, camera, sensors, battery.
- Judging whether a screen looks like Brise. The machine detects change and values outside the tokens; whether the design is good remains a human call.

## What exists today

- **Token tests** (`tools/tokens/test_brise_tokens.py`), part of layer 3. They check that the token files follow the Design Tokens format, that every context of every preference resolves, that text is legible on every Accent in both themes, that the semantic colors are legible and the error red is more vivid than Cobogó and Urucum, that the Radius Scale never grows inwards, that the generated files are up to date with their source, that the Kotlin and the XML are written as intended, and that the XML gives the values of the source for every combination of preferences.
- **Compose check** (`tools/tokens/check_compose.py`). Compiles `BriseTokens.kt` against Compose and compares every token with its source, for every combination of preferences. The compiler and the libraries are pinned by checksum. It gives way to the app build once that exists.
- **Resource check** (`tools/tokens/check_resources.py`). Compiles and links the XML with Android's own tools, each overlay as a package of its own. Whether an overlay takes effect on a running Android is checked by hand: install the resources and their overlays on an emulator and read the values with `cmd overlay lookup`. On 2026-12-30 every token but the type roles and easings was read this way on Android 17, with each overlay enabled, in both themes, and matched its source.
- **Icon tests** (`tools/icons/`). Every icon follows the drawing rules, exists under the name the page uses, and is up to date in the generated file.
- **Prototype tests** (`tools/prototype/test/`). Real mouse and keyboard input in headless Chrome: every surface opens in the three Corner Styles and both themes, multitasking, a reply to a notification, and the boot sequence. Any script error or failed request fails them, and so does any request to the network. They check behavior; how a surface looks is still judged by looking.
- **Repository checks** (`tools/ci/`), with their own tests. One checks that every link between the documents leads to a file and a heading that exist. Links to other websites are not followed. Another, that everything is documented: each directory has a page, each page names what is beside it, and links lead to every page ([documentation.md](./documentation.md)).
- **Android tests** (`home/`, `tiles/`, `brise/library/`). Logic and touch run on the JVM with Robolectric, and Roborazzi compares each screen and component with its approved image. A check finds values written by hand in Kotlin (`tools/rules/check_kotlin.py`).
- **Surface Inventory** (`tools/surfaces/surfaces.py check`). Every entry is complete and uses the words of the glossary.

- **What is added to SystemUI** (`packages/SystemUI/testsCobogos/` in the fork of `frameworks/base`): the Action Center coming down in one piece, the cards of each app under its heading, swiping a heading, and a notification at the top of the screen appearing alone. Also the unlocking, the SIM card, and the wallpaper being behind Home while it comes back. They run on the emulator, by hand:

  ```sh
  vendor/cobogos/tools/build/build.sh lineage_sdk_cobogos_x86_64-cp2a-userdebug CobogosSystemUITests
  adb install -r -t -g out/target/product/emu64x/testcases/CobogosSystemUITests/x86_64/CobogosSystemUITests.apk
  adb shell am instrument -w org.cobogos.systemui.tests/androidx.test.runner.AndroidJUnitRunner
  ```

  They are apart from Android's own tests of SystemUI, whose helpers do not compile in LineageOS 24.0. So nothing checks that our patches keep Android's tests passing.

### Security

- **Shared with every repository**, and kept in [`.github`](https://github.com/cobogos/.github#using-the-checks): the format of the commits and of the title of a pull request, secrets, and lint.
- **Secrets**. Gitleaks reads every commit, looking for passwords, keys, and tokens. A key planted at each run proves that it still finds them.
- **CodeQL** reads the Python, the JavaScript, and the workflows, looking for vulnerabilities. Kotlin joins with the app build.
- **Workflow rules**, part of the lint. Every action is pinned to a commit, permissions are read-only unless a job asks for more, and no workflow gives secrets to code from a fork or runs text taken from an event.

### In CI

`.github/workflows/checks.yml` and `codeql.yml` run all of this on every pull request, on `main`, and every Monday, when newer rules may find something in old code. The commit check runs on pull requests only.

### A check that passes is not a screen that was seen

Building the prototype showed this more than once: assertions about a surface's contents passed while the surface was drawn in the wrong place, or with the wrong alignment. Each was caught only by looking at a screenshot. This is why layer 2 compares images, and why a change to a System Surface is not verified until someone, or some test, has looked at it.

Motion is the part no screenshot verifies. Positions can be measured at a frozen instant, but whether a movement feels right is judged by a person watching it, on a real device.

## Dependencies

Every dependency of the Android build is checked against the hash recorded in `gradle/verification-metadata.xml`, and a build with an unknown one fails. After adding or updating a dependency, record it again and read the difference:

```
./gradlew --write-verification-metadata sha256 :home:assembleRelease :tiles:sample:assembleDebug verifyRoborazziDebug testDebugUnitTest
```
