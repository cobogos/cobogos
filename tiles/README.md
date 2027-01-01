# The tile API

How an Android app says what its Tile shows. The app sends data, and the system draws it: there is no color, size, or type to choose. Why it is so is in [ADR-0003](../docs/adr/0003-system-rendered-tiles-with-derived-content.md).

An app does not need this to have a live Tile. Without it, the system makes one from the app's notifications and from what it is playing.

| Directory | What it is |
|---|---|
| `api/` | The library an app adds. It works from Android 8 on and depends on nothing. |
| `sample/` | An app that publishes every Tile Template: `./gradlew :tiles:sample:installDebug` |
| `demo/` | One small app for each Tile Template, with made-up content, for the pictures of the website: `./gradlew :tiles:demo:assembleDebug` makes the eight. The song and its band do not exist, and the two pictures are cut from [our wallpapers](../brand/wallpapers/README.md). |

The library is not published to a package repository yet, so for now an app has to include the module from source.

## Using it

```kotlin
val tiles = Tiles(context)

tiles.publish(TileContent.Text(listOf("Lunch with Ana", "12:30"), count = 2))
tiles.clear()   // back to what the system derives
```

On a phone without CobogOS every call returns `Unsupported` and does nothing, so an app needs no check of its own.

| Tile Template | Shows | Sizes |
|---|---|---|
| `Icon` | The app's icon and name | All |
| `Count` | How many | Small, Medium, Wide |
| `Text` | Lines of text, the newest first | Medium, Wide, Large |
| `Value` | One large value and a label. With `endsAt`, the system counts down. | Small, Medium, Wide |
| `Image` | A picture, with or without a caption | All |
| `Media` | What is playing, with up to three actions | Medium, Wide, Large |
| `Progress` | Something under way, with up to two actions | Medium, Wide |
| `List` | Rows with a title and a detail, sent as `TileContent.Rows` | Wide, Large |

| Answer | Means |
|---|---|
| `Shown` | The system has the content |
| `Delayed` | The app published too often. The newest content appears when the wait is over: an app may publish 10 times at once, and once every 5 seconds after that. |
| `Unsupported` | This is not CobogOS, or it is older than the template |
| `Refused` | The content could not be understood, or there is no such Tile |
| `Unseen` | The user has no such Tile on the Tile Grid, or made it static. Nothing was kept. |

**A Tile for a place inside the app.** `tiles.offer("work", "Work mail", intent)` offers a Secondary Tile. The user decides whether to pin it, and `publish(content, tile = "work")` fills it. The intent has to lead into the same app.

**Work only while it is seen.** `tiles.isSeen()` says whether what the app publishes is seen. An app that does something only for its Tile, such as asking a server every hour, does it only then, and stops otherwise: that is the user's battery. To hear of the change, extend `TileReceiver` and declare it:

```xml
<receiver android:name=".MyTileReceiver" android:exported="true">
    <intent-filter><action android:name="org.cobogos.tiles.SEEN" /></intent-filter>
</receiver>
```

It is called when the user pins or unpins a Tile, or makes it static or live. A Tile that has just begun to be seen shows nothing of the app until the app publishes.

**No Derived Tile.** An app that does not want its notifications on its Tile adds this to `<application>` in its manifest:

```xml
<meta-data android:name="org.cobogos.tiles.NO_DERIVED" android:value="true" />
```

## How it works

`Tiles` calls a content provider, `org.cobogos.tiles`, that Home answers. Who is calling comes from Android, so an app can only change its own Tiles. `TileContract` names the calls and `TileBundles.kt` writes the content into a bundle and reads it back.

## Adding a Tile Template

Apps built today must keep working on every later version, so a template is only ever added, never changed or removed.

1. Agree on it first: the set is closed on purpose. Describe it in [tile-grid.md](../docs/brise/tile-grid.md).
2. In `TileContent.kt`, add it to `TileTemplate`, with `since` one higher than today's version, and add its data class.
3. In `Tiles.kt`, raise `TileContract.VERSION` to that number.
4. In `TileBundles.kt`, write it and read it back. Reading trusts nothing: a missing or wrong field gives no content, not a crash.
5. In Home, draw it in `ui/TileView.kt`.
6. Add it to the sample, to `TilesTest`, and to Home's screenshots.
