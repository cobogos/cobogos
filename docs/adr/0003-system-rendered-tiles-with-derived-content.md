# Tiles are always rendered by the system, with derived content as the default

Every Tile is drawn by the system from structured data, in one of a closed set of Tile Templates. Apps supply data through a public, versioned tile API; for apps that have not adopted it, the system builds a Derived Tile from what Android already exposes: notifications (count and latest text), the media session (artwork, track, transport controls), and live progress notifications. This gives every app a live tile from day one while keeping the Tile Grid entirely in Brise.

Tiles may carry Tile Actions, but only from a small closed set drawn by the system in fixed template positions, and only in the templates that allow them (Media, Progress, and Value). The small tile size can show live data but never has actions. Any tile can be locked to static by the user. The eight Tile Templates are listed in the [Tile Grid chapter](../brise/tile-grid.md).

CobogOS's own apps use the same public tile API with no private privileges.

## How an app supplies content

The app tells the system. It calls a small library saying what its Tile now shows, the same way it posts a notification today; the system stores the content and shows it even when the app is closed.

- **Outside CobogOS the library does nothing.** On ordinary Android it detects that the tile service is absent and returns silently, so one build of an app serves both.
- **The app sends data, never drawing.** It picks a Tile Template and fills typed fields (title, lines, image, count, actions).
- **The API is versioned and has a capability query.** An app asks what the running system supports before using a newer template. Templates are only ever added.
- **Secondary Tiles.** An app can offer a Tile for a destination inside it (a conversation, a list, a city); the user decides whether to pin it.
- **The system limits how often an app may update**, so no app drains the battery.

Content resolves in this order:

1. What the app published through the tile API.
2. Otherwise, Derived Tile content from the app's notifications, media session, or live progress.

An app's developer can opt the app out of derivation. The user's own per-tile controls apply on top of either source.

Inside the system both sources become the same thing, data in a Tile Template, before reaching the screen.

## Considered Options

- **Hosting Android app widgets as tiles**: rejected because each widget draws itself, which breaks visual coherence on the screen that most defines the project.
- **Tile API only**: rejected because no third-party app would support it at launch, leaving almost every tile static.
- **Free-form interactive tiles**: rejected because it is the widget model under another name.
- **The system polling a service the app implements**: rejected because the app could not update the moment something happens, and it is more work to adopt.
- **Extra fields on existing notifications as the only channel**: rejected because a Tile would change only when a notification arrives, which does not serve a clock, weather, or a calendar.

## Consequences

- Android app widgets are out of the first version and never appear on the Tile Grid. They are planned for the Shelf.
- Derived notification text on a tile is visible to anyone looking at the screen; tiles need a per-tile content control that respects notifications marked sensitive.
