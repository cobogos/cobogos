# Tools

Generators, checks, and the scripts that drive the prototype. The Python ones use only the standard library, except those in `brand/`, whose page says what they need. Each says at its top what it does, and its tests are beside it.

| Directory | Does | Run after changing |
|---|---|---|
| [`tokens/`](./tokens/) | `brise_tokens.py` writes the CSS, Kotlin, and XML of the [Brise Tokens](../brise/tokens/README.md). `platform_colors.py` writes the colors and corners of Android's own apps. `check_compose.py` and `check_resources.py` compile both. | `brise/tokens/`, `brise/platform/roles.json` |
| [`icons/`](./icons/) | `brise_icons.py` writes the [icons](../brise/icons/README.md) for Compose and for the prototype. `lawnicons.py` packs the [symbols of apps](../home/LAWNICONS.md). | `brise/icons/` |
| [`brand/`](./brand/README.md) | Draws the mark, its animations, and the boot animation | The brand |
| [`rules/`](./rules/) | `check_kotlin.py` finds values written by hand | Any Kotlin |
| [`surfaces/`](./surfaces/) | Checks the [Surface Inventory](../surfaces/README.md), lists the Leaks, and captures every surface | A System Surface |
| [`prototype/`](./prototype/) | `drive.sh` opens the [prototype](../prototype/README.md) and takes a screenshot; `test/` holds its tests | The prototype |
| [`github/`](./github/) | `settings.py` compares the [settings of every repository](../docs/repositories.md#settings-on-github) on GitHub with `repositories.json`, and applies them | `repositories.json`, or after creating a repository |
| [`ci/`](./ci/) | Checks links and documentation. Commits, secrets, and workflows are checked by [`.github`](https://github.com/cobogos/.github) | Documentation |

Run every Python test:

```sh
for tests in tokens icons brand rules surfaces github ci; do python3 -m unittest discover tools/$tests || break; done
```

What each check proves, and when it runs, is in [testing.md](../docs/testing.md).
