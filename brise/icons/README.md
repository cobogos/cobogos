# Brise icons

Every icon the system uses, by the name it is used under ([icons.md](../../docs/brise/icons.md)).

| Path | Holds |
|---|---|
| `icons.json` | The name of each icon, and the file that draws it |
| `base/` | Icons of the base set, [Lucide](https://lucide.dev) 1.97.0, unchanged. Under the ISC license, and the MIT license for those that come from Feather: see [LICENSE.md](./base/LICENSE.md) |

An icon drawn for Brise goes in a folder of its own, `brise/`, and its name in `icons.json` then points there. Nothing that uses the icon changes.

```
python3 tools/icons/brise_icons.py
python3 -m unittest discover tools/icons
```

The first command writes `prototype/generated/icons.js` for the prototype and `BriseIcons.kt` in [the library](../library/README.md) for Android. Neither is edited by hand.
