# Brise Tokens

The single source of every value in Brise (ADR-0007). The files follow the Design Tokens format of the W3C Design Tokens Community Group, version 2025.10: the Format, Color, and Resolver modules.

| File | Holds |
|---|---|
| `brise.resolver.json` | The resolver document: the base set, and one modifier per user preference |
| `base.tokens.json` | Values that never change with a preference: the palette, neutrals, type roles, spacing, sizes, motion |
| `theme.*.tokens.json` | Dark and light: background, surfaces, text |
| `corner.*.tokens.json` | The Radius Scale of each Corner Style |
| `accent.*.tokens.json` | One per Accent, pointing at its fill and its text form in the palette |
| `density.*.tokens.json` | Grid Density |
| `motion.*.tokens.json` | Motion Level |

Tile Transparency is a slider, not a closed set, so it is not a modifier: `base.tokens.json` holds its factory value, and the system changes the value at runtime.

## Conventions

- Lengths are written in `px`, the unit the format allows, and stand for dp on Android. Type sizes stand for sp.
- Colors are written in the `srgb` color space as components, with the `hex` field as a readable fallback. The two must agree.
- A value that depends on a preference is an alias, so it follows whichever context is chosen.

## Generating

```
python3 tools/tokens/brise_tokens.py check
python3 tools/tokens/brise_tokens.py build
```

It writes these files, all kept in the repository:

| File | For |
|---|---|
| `prototype/generated/tokens.css` | The prototype: custom properties, with one data attribute per preference |
| `brise/library/src/main/kotlin/org/cobogos/brise/BriseTokens.kt` | Compose: the class `BriseTokens`, which takes the preferences and gives every token as a property |
| `brise/xml/res/` | Android XML: the factory values, with the theme as night resources. The [icons](../icons/README.md) are written beside them. |
| `brise/xml/overlays/` | One resource overlay per other choice of a preference ([ADR-0011](../../docs/adr/0011-xml-follows-preferences-through-resource-overlays.md)) |

Android's own colors and shapes have names of their own. `brise/platform/roles.json` gives each a Brise Token, and a second command writes the resources of the framework from it, with one overlay per other Accent and Corner Style:

```
python3 tools/tokens/platform_colors.py
```

Android has three accents and Brise has one, so its second and third are neutrals. The tests check that what Android writes on each surface is legible with every Accent, in both themes.

`BriseTokens` also takes what a closed set cannot give: the font, which the caller loads, and Tile Transparency, whose factory value is the default.

The generator is in [`tools/tokens/`](../../tools/tokens/), with its tests beside it. It implements the part of the specification Brise uses and has no dependencies outside the Python standard library.

## One note on the specification

The Resolver module states the required `version` as `2025-10-01` in one place and `2025-11-01` in another. These files use `2025-10-01`; the generator accepts both.
