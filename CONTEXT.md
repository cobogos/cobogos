# CobogOS

An open, modifiable Android distribution whose entire system UI follows Brise, a design language descended from Windows Phone 8.1 and Windows 10 Mobile, modernized.

## Language

### Design language

**Brise**:
The design language of CobogOS: the single set of visual, typographic, and motion rules every system-owned surface follows.
_Avoid_: Theme, skin, Metro, Material, style

**Brise Token**:
A named Brise value (color, radius, type size, spacing, duration) defined in a single source and generated for every technology that consumes it.
_Avoid_: Design variable, theme constant, style value

**Accent**:
The single highlight color the user chooses for the whole system, taken from a closed, pre-validated palette.
_Avoid_: Theme color, primary color, brand color

**Corner Style**:
The user's system-wide choice of corner rounding, one of three closed presets: Classic (none), Soft, or Modern (the factory default).
_Avoid_: Shape theme, roundness, radius setting

**Radius Scale**:
The three radii a Corner Style defines: Surface (tiles, dialogs, cards), Control (buttons, fields), and Inner (elements nested inside a Surface).
_Avoid_: Corner radius, border radius

**Motion Level**:
The user's system-wide choice of animation intensity: Full (the factory default) or Reduced.
_Avoid_: Animation scale, animation setting

**Turnstile**:
The motion in which a whole screen rotates like a door hinged on its left edge, used when opening and leaving an app.
_Avoid_: Page flip, door animation, app-open animation

**Feather**:
The motion in which items enter in a cascade, one just after another.
_Avoid_: Stagger, cascade

**Tilt**:
The motion in which a touched element leans towards the finger, as if physically pressed.
_Avoid_: Press effect, ripple

**Flip**:
The motion in which a Tile turns over or slides to show new content.
_Avoid_: Tile animation, live update animation

**Shrink**:
The motion in which a whole screen shrinks into its card in multitasking, and a card grows back into a whole screen.
_Avoid_: Zoom, scale animation, overview animation

**Pivot**:
The navigation pattern in which a screen's sections, at most four, are all visible under a large title, each with an icon and a one-word label, and are switched by swiping sideways.
_Avoid_: Tabs, tab bar, view pager, hamburger menu

**Command Bar**:
The bar at the bottom of a screen that holds that screen's actions.
_Avoid_: App bar, toolbar, action bar, bottom bar

### Home

**Home**:
The set of three side-by-side pages the user lands on: Shelf, Tile Grid, and App List.
_Avoid_: Launcher, desktop, start screen

**Tile Grid**:
The central page of Home, holding the user's pinned Tiles.
_Avoid_: Start, start screen, home screen

**App List**:
The page to the right of the Tile Grid, listing every installed app alphabetically.
_Avoid_: App drawer, all apps

**Shelf**:
The page to the left of the Tile Grid, holding universal search and, later, widgets.
_Avoid_: Glance, feed, today view, minus-one screen

### System surfaces

**Action Center**:
The single screen that slides down from the status bar, holding Quick Controls above and notifications below.
_Avoid_: Notification shade, quick settings, control center, notification panel

**Quick Control**:
A system switch in the Action Center (Wi-Fi, torch, and so on), drawn as a Small tile that takes the Accent when on.
_Avoid_: Quick setting, toggle, quick tile

**Multitasking**:
The System Surface showing recent apps as a row of cards swiped sideways, for switching between them and closing them.
_Avoid_: Recents, overview, task switcher, app switcher

### Tiles

**Tile**:
The unit of the Tile Grid, representing an app or a destination inside an app.
_Avoid_: Widget, card, shortcut, icon

**Secondary Tile**:
A Tile for a destination inside an app, offered by the app and pinned by the user's choice.
_Avoid_: Deep-link tile, shortcut tile, pinned shortcut

**Tile Size**:
One of the closed set of sizes a Tile can take, each a multiple of the Small tile: Small, Medium, Wide, or Large.
_Avoid_: Tile dimensions, widget size

**Grid Density**:
The user's choice of how many Small-tile units the Tile Grid spans across: four or six.
_Avoid_: Column count, show more tiles, grid size

**Tile Transparency**:
The user's choice of how much of the wallpaper shows through the Tiles, set with a slider.
_Avoid_: Tile opacity, tile alpha, translucency

**Wallpaper Place**:
The user's choice of where the wallpaper is seen on the Tile Grid: behind the Tiles, or only inside them.
_Avoid_: Wallpaper mode, tile picture, parallax mode

**Action Center Transparency**:
The user's choice of how much of the app behind it shows through the Action Center, set with a slider that stops where text would no longer be legible.
_Avoid_: Panel transparency, action center opacity, blur

**Arrangement Mode**:
The state the Tile Grid enters when a Tile is held, in which Tiles are selected by a tap, moved by dragging, and configured in place, until the user leaves it.
_Avoid_: Edit mode, jiggle mode, customize mode

**Tile Template**:
One of the closed set of layouts in which the system draws a Tile.
_Avoid_: Tile layout, tile style, widget type

**Tile Action**:
A tappable control inside a Tile, drawn by the system in a fixed position of its Tile Template.
_Avoid_: Tile button, widget control

**Derived Tile**:
A Tile whose content the system assembles from an app's notifications, media session, or live progress, without the app adopting the tile API.
_Avoid_: Fallback tile, automatic tile, notification tile

### Directives

**Full Immersion**:
The project directive that every System Surface is presented in Brise, so the user never sees a different system underneath.
_Avoid_: Theming, skin, consistency

**System Surface**:
Any screen, dialog, or panel the user perceives as part of the system rather than a third-party app, including the bundled core apps.
_Avoid_: System screen, system UI, page

**Surface Inventory**:
The complete list of System Surfaces, each recorded in exactly one state: Native, Adapted, or Leak.
_Avoid_: Screen list, theming checklist

**Native**:
The state of a System Surface designed in Brise throughout: layout, navigation, motion, and appearance.
_Avoid_: Done, themed, finished

**Adapted**:
The state of a System Surface whose structure is inherited from upstream Android but whose appearance follows Brise; registered debt with a planned rewrite, not a bug.
_Avoid_: Themed, reskinned, partial

**Leak**:
The state of a System Surface whose appearance is outside Brise; a violation of Full Immersion, always classified as a bug.
_Avoid_: Unthemed screen, polish item, visual debt
