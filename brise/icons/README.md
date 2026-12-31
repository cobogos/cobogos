# Brise icons

Every icon the system uses, by the name it is used under ([icons.md](../../docs/brise/icons.md)).

| Path | Holds |
|---|---|
| `icons.json` | The name of each icon, and the file that draws it |
| `base/` | Icons of the base set, [Lucide](https://lucide.dev) 1.97.0, unchanged. Under the ISC license, and the MIT license for those that come from Feather: see [LICENSE.md](./base/LICENSE.md) |
| `brise/` | Icons drawn for Brise, Apache 2.0 like the rest of the repository |
| `status/` | The solid icons of the status bar, drawn for Brise, Apache 2.0. Used by file name, so they are not in `icons.json` |

An icon of the base set is replaced by drawing it in `brise/` and pointing its name in `icons.json` there. Nothing that uses the icon changes.

```
python3 tools/icons/brise_icons.py
python3 -m unittest discover tools/icons
```

The first command writes `prototype/generated/icons.js` for the prototype, `BriseIcons.kt` in [the library](../library/README.md) for Compose, and one drawable per icon in `brise/xml/res/drawable/`, for the apps of Android that CobogOS changes. None is edited by hand.
