# Surface Inventory

[`inventory.json`](./inventory.json) lists every System Surface of CobogOS. The words are those of [CONTEXT.md](../CONTEXT.md).

| Field | What it says |
|---|---|
| `id` | `group.name`, which never changes once given |
| `name` | What a person calls it |
| `owner` | The component that draws it |
| `open` | Shell commands that put it on screen, starting from Home, awake and unlocked |
| `state` | `Native`, `Adapted`, or `Leak` |
| `icons` | `Brise` when drawn for Brise, `Base` from the base set, `Upstream` when still Android's, `None` when it has none |
| `note` | Optional: what else is needed to open it, or why it is as it is |

A surface is `Native` or `Adapted` only when that was seen in the three Corner Styles and both themes. What was not looked at is a `Leak`.

```sh
python3 tools/surfaces/surfaces.py check
python3 tools/surfaces/surfaces.py leaks                  # empty at 1.0
python3 tools/surfaces/surfaces.py capture /tmp/surfaces  # needs a running CobogOS and adb
```
