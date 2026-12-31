# Brise, as files

The design language as values, icons, and code. What it is and why is in [docs/brise](../docs/brise/README.md). Here is what the system is built from.

| Directory | Holds | Written by |
|---|---|---|
| [`tokens/`](./tokens/README.md) | Every color, size, corner, type role, and duration | Hand. It is the source of the rest. |
| [`icons/`](./icons/README.md) | Every icon, by the name it is used under | Hand |
| [`library/`](./library/README.md) | The components in Jetpack Compose | Hand, but `BriseTokens.kt` and `BriseIcons.kt` are generated |
| `platform/` | The colors and corners of Android's own apps. `roles.json` says which Brise Token each one takes. | `roles.json` by hand, the rest by `tools/tokens/platform_colors.py` |
| `xml/` | The Brise Tokens as Android resources, with one overlay per choice of a preference | `tools/tokens/brise_tokens.py` |

To change any of it, start from [changing.md](../docs/changing.md).
