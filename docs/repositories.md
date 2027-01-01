# Repositories and dependencies

What each repository is, what it takes from the others, and what the project depends on from outside. The layers of the system itself are in [architecture.md](./architecture.md).

## How they connect

```mermaid
flowchart LR
    subgraph ours["CobogOS"]
        cobogos["cobogos<br/>design, own code, documentation"]
        vendor["vendor_cobogos<br/>what goes into the image"]
        manifest["manifest<br/>which repositories, at which version"]
        forks["android_frameworks_base<br/>android_packages_apps_SetupWizard<br/>forks, with our patches"]
        website["website<br/>cobogos.org"]
    end
    lineage["LineageOS 24<br/>1,243 repositories"]
    tree["Source tree"]
    image["System image"]

    cobogos -->|"Home, colors, shapes, typeface,<br/>permissions, boot animation"| vendor
    cobogos -->|"tokens, typeface, brand,<br/>prototype"| website
    lineage -->|"fixed commits"| manifest
    vendor --> manifest
    cobogos --> manifest
    vendor -->|"tokens and icons,<br/>to compile"| forks
    forks -->|"takes the place of<br/>the LineageOS original"| manifest
    manifest -->|"repo sync"| tree
    tree -->|"build"| image
```

`cobogos` depends on none of the others. Everything flows from it to the image, and nothing flows back.

| Repository | What it is | Takes from the others | Without it |
|---|---|---|---|
| `cobogos` | The design language, the project's own code, and all documentation of the system | Nothing | There is no project |
| `vendor_cobogos` | The product definition: which packages, overlays, typeface, defaults, and boot animation turn LineageOS into CobogOS. Lives at `vendor/cobogos` in the source tree. | `tools/assemble.py` builds Home and copies the rest from `cobogos` | The image is plain LineageOS |
| `manifest` | The list of repositories that make up the source tree: those of LineageOS at fixed commits, and ours at their main branch until the first release | The names of the others | Nobody can get the same source tree twice |
| `android_frameworks_base` | A fork of the LineageOS repository of that name, with our patches on top, on the branch `cobogos-0.6`: the Action Center, the app pages of Settings, the battery and the clock of the status bar, and the slider of the volume. | The LineageOS original, and the tokens and icons in `brise/` of `vendor_cobogos` | Those surfaces stay as LineageOS draws them |
| `android_packages_apps_SetupWizard` | A fork of the LineageOS repository of that name, on the branch `cobogos-0.6`: the welcome page, the choices, and the page of navigation of first-run setup, with buttons as the default | The LineageOS original, and the tokens in `brise/` of `vendor_cobogos` | The wizard is the one of LineageOS, and starts with gestures |
| `.github` | The documents a contributor looks for, and the checks that are the same everywhere ([its page](https://github.com/cobogos/.github)) | Nothing | The others keep the version of the checks they name. Their documents for contributors are gone. |
| `website` | The site at `cobogos.org`. Private. | `tools/sync.sh` copies from `cobogos` | The system is unaffected |

The source tree is put together by [`repo`](https://gerrit.googlesource.com/git-repo/), the tool Android itself uses. The `manifest` repository does for it what submodules would do in a single repository, so no repository here has submodules.

## Settings on GitHub

Every repository follows the same rules, written in [`tools/github/`](../tools/README.md) and not by hand on the site:

| Rule | Why |
|---|---|
| A change enters a protected branch by pull request, with one approval given after its last commit, every conversation settled, and every check passed on top of the newest code | Nobody lands something nobody else read |
| Only the maintainer may go past these rules | There is one maintainer, and nobody can approve their own pull request |
| A protected branch is not deleted nor rewritten, and its history is a line | A commit someone has keeps existing |
| The branch of a pull request is deleted when GitHub merges it | Only work in progress stays in the list |
| A secret is refused when it is pushed, and a vulnerable dependency opens a pull request | |
| A vulnerability can be reported in private, on the site | [SECURITY.md](https://github.com/cobogos/.github/blob/main/SECURITY.md) |
| Workflows only read the repository, use actions pinned to a commit, and wait for a yes when a pull request comes from outside | A pull request cannot run what it likes with our permissions |

The protected branches are `main`, and in a fork also those named `cobogos-*`. In a fork, dependencies are left to its upstream. While `website` is private, the free plan gives it only the last rule's permissions and pinning, the deleted branches, and the dependencies.

```sh
python3 tools/github/settings.py            # says what differs, and changes nothing
python3 tools/github/settings.py --apply    # makes GitHub follow the file
```

**A new repository** takes its documents from `.github` with nothing to do, and copies the workflow and `dependabot.yml` there. Then it gets a line in `repositories.json`, with the names of its checks, and `--apply`. Until it has one, the command says it is missing. Who can see a repository is never changed by it.

## Inside `cobogos`

```mermaid
flowchart LR
    tokens["brise/tokens<br/>the source of every value"] -->|"tools/tokens"| library["brise/library<br/>Compose components"]
    tokens -->|"tools/tokens"| platform["brise/platform<br/>Android colors and shapes"]
    icons["brise/icons"] -->|"tools/icons"| library
    library --> home["home<br/>Home"]
    api["tiles/api<br/>public tile API"] --> home
    api --> sample["tiles/sample<br/>an app with every Tile Template"]
    library --> sample
    stubs["platform/stubs<br/>hidden Android interfaces"] -.->|"only to compile"| home
```

| Module | Its own page |
|---|---|
| Everything of Brise | [brise](../brise/README.md) |
| Brise Tokens | [brise/tokens](../brise/tokens/README.md) |
| Platform stubs | [platform](../platform/README.md) |
| Surface Inventory | [surfaces](../surfaces/README.md) |
| Prototype | [prototype](../prototype/README.md) |
| Home | [home](../home/README.md) |
| Tile API and sample | [tiles](../tiles/README.md) |
| Brise library | [brise/library](../brise/library/README.md) |
| Generators and checks | [tools](../tools/README.md) |

## What it depends on from outside

| Dependency | For | Version fixed in |
|---|---|---|
| LineageOS 24 (Android 17) | Everything under Brise | `lineage-24.0.lock.xml`, in `manifest` |
| Jetpack Compose, AndroidX, Kotlin, and coroutines | Home and the Brise library | `gradle/libs.versions.toml`, and the hash of every file in `gradle/verification-metadata.xml` |
| Robolectric, Roborazzi, JUnit | Tests only; not in the image | The same two files |
| Lucide | The base set of icons | [brise/icons](../brise/icons/README.md) |
| Lawnicons | Symbols for apps that have none | [home/LAWNICONS.md](../home/LAWNICONS.md) |
| Source Sans 3 | The typeface | [Its license](../brise/library/FONT-LICENSE.md) |
| Python 3, standard library only | The generators and checks under `tools/` | Not fixed |

How a dependency is checked and updated is in [testing.md](./testing.md).
