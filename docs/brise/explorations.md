# Explorations

The visual comparisons that led to Brise's decisions: what was put side by side, what was chosen, and why. It exists so a later reader does not reopen a comparison that has already been seen and settled.

Each comparison used the same screen in every option, so that only the variable under study changed.

## Corners

The same Tile Grid and the same system dialog, at three radii.

| Option | Radius | Outcome |
|---|---|---|
| Sharp | 0 | Kept as the Classic Corner Style |
| Minimal | 3 dp | Kept, at 4 dp, as the Soft Corner Style |
| Large | 14 dp | Chosen as the look of the system; became Modern at 12 dp |

The large radius reads as more modern, which was the brief. The comparison also showed its cost: nested rounded elements (artwork inside a tile, a button inside a dialog) look wrong at one shared radius, which is why the Radius Scale has three steps. Instead of picking one option, all three became a user preference. See [Shape](./shape.md).

## Typeface

The same Settings screen, with identical sizes and weights, in four open typefaces.

| Typeface | Character | Outcome |
|---|---|---|
| Source Sans 3 | Humanist; the closest in feeling to the original reference | Chosen |
| Open Sans | Humanist, wide | Rejected: used so widely it reads as generic |
| Inter | Neo-grotesque | Rejected: the face of almost every current app, so it removes identity |
| Hanken Grotesk | Soft geometric | Rejected: the furthest from the reference |

With rounded corners as the default, light humanist type at large sizes became the strongest remaining signal of the heritage. See [Typography](./typography.md).

## Accent palette

Twelve candidate colors, each previewed on a tile, a link, a toggle, and a button, in both themes.

- Contrast was calculated, not estimated. Every fill reaches at least 5:1 under white text.
- None reaches 4.5:1 as text on black (the range is 2.7 to 4.1), which is why each Accent has a second, lightened form for text on the dark theme.
- A true yellow cannot carry white text, so Ipê is a dark gold.

Three tones were compared for the Cobogó color:

| Tone | Value | Outcome |
|---|---|---|
| Clay | `#B4491F` | Chosen: the fired-clay color the word evokes |
| Brick | `#A23E2A` | Rejected: nearly indistinguishable from Urucum |
| Concrete | `#6F675E` | Rejected: a gray button does not read as a button |

Cobogó replaced a color first named Terracota and became the factory default in place of Cobalto, the blue. A warm default sets the system apart: blue is the default of almost every technology brand. See [Color](./color.md).

## Sections of a screen

The same Settings screen, with the same four sections and the same list.

| Option | What it is | Outcome |
|---|---|---|
| Classic pivot | Huge title cut at the edge; sections as text side by side | Rejected: you cannot tell how many sections exist, and it is text only |
| Modern pivot | Title that fits; every section visible with an icon and a one-word label; swipe still switches | Chosen |
| Bottom tabs | Small title and actions on top, icon tabs at the bottom | Rejected: nothing sets it apart, and it conflicts with the Command Bar at the bottom |

The classic pivot's problems were the cut-off titles and the absence of icons, not the pattern itself. See [Navigation](./navigation.md).

## The Pivot title as content scrolls

The same Settings screen scrolled, in both themes, beside the screen at rest.

| Option | What it is | Outcome |
|---|---|---|
| Only the title shrinks | The title goes down to the Pivot size and the line above it leaves; the sections stay whole | Rejected: the icons weigh more than the small title |
| Title and sections shrink | The sections also lose their icons, and keep their labels | Chosen, after scrolling both: closest to the Windows Phone pivot, more room for the content, and the icons are back at the top |
| The title leaves | Only the sections stay | Rejected: the most room, but nothing says which screen you are in |

## Mark

Three symbols, each shown large, at 48, 24, and 16 px in one color, and as the home button in a navigation bar; and two wordmarks.

| Option | What it is | Outcome |
|---|---|---|
| Block forming a C | A 3 × 3 grid shaped as the letter C, with two arc corners | Rejected |
| Three modules | A wide module, a square one, and an arc | Chosen as the working direction: it is a Wide tile over a Medium tile, with the hollow curve of a cobogó |
| Monogram | The letter C at right angles, with a tile in the hollow | Rejected |
| Wordmark, type only | "cobog" light, "OS" semibold | Chosen |
| Wordmark with blocks | The three letters "o" replaced by cobogó blocks | Rejected: it competes with the symbol when both appear together |

Three finishes of the chosen symbol were then compared, each large and at 48, 24, and 16 px.

| Finish | What it is | Outcome |
|---|---|---|
| Sharp | Sharp corners, full arc | Chosen: the cleanest at 16 px, and neutral towards the user's Corner Style |
| Rounded | Each module's corners rounded | Rejected: the modules blur at small sizes, and the arc stops standing out |
| Hollow | The arc becomes a ring | Rejected: the thin ring risks vanishing at 16 px |

Two directions were ruled out before drawing: any four equal squares in a 2 × 2 grid, and any tilted four-pane window. See [Brand](../brand.md).

## Mark color

| Option | Contrast on black | Outcome |
|---|---|---|
| Cobogó `#B4491F` | 3.9 | Chosen: the mark and the factory Accent are the same color, balanced on dark and light backgrounds |
| Vivid orange `#D85A30` | 5.4 | Rejected: stronger on black, but weak on light backgrounds (3.1), unusable as an Accent under white text (3.9), and a second orange to manage |

## Light tones

The same screen three times, changing only the color of light text over the black background and over Accent fills.

| Option | On background | On Accent | Outcome |
|---|---|---|---|
| Pure white | `#FFFFFF` | `#FFFFFF` | Rejected: too harsh on absolute black |
| Two tones | `#EAE6DF` | `#F4F2EF` | Chosen: the softest tone each place allows |
| One tone | `#F4F2EF` | `#F4F2EF` | Rejected: stronger on black than it needs to be |

Tones between the off-white and pure white were tested against all twelve Accents. `#F4F2EF` is the softest that passes 4.5:1 on every one with margin.

## Grays

The action center and Settings, in both themes, changing only the temperature of the grays. Every option has the same luminance, so contrast does not change. The light theme's surfaces were already warm and are the same in all three.

| Option | Surface, dark theme | Secondary text, dark theme | Outcome |
|---|---|---|---|
| Cool | `#1C1E22` | `#A9AEB6` | Rejected: the first values, bluish beside the warm light tones |
| Neutral | `#1E1E1E` | `#AEAEAE` | Rejected: safe with every Accent, but not of the same family as the text |
| Warm | `#1F1E1C` | `#B5ADA0` | Chosen: the same family as the off-white text and the Cobogó Accent |

## Semantic colors

The same notifications and the same field in error, in both themes, beside a Cobogó and an Urucum button.

| Option | Error, dark and light theme | Outcome |
|---|---|---|
| Vivid | `#FF4545`, `#CC0022` | Chosen: the most vivid red of the three, clearly apart from the Accents |
| Soft | `#FF7A70`, `#B8323A` | Rejected: less vivid than Urucum, so an error could pass for an ordinary element |
| Warm | `#FF5233`, `#CC1500` | Rejected: the red leans to orange, close to Cobogó |

## Multitasking icon

Five drawings in the stroke style of the other icons, each shown enlarged and in the navigation bar beside the back arrow and the mark.

| Option | What it is | Outcome |
|---|---|---|
| Two overlapping squares | The first proposal | Chosen. It resembles the common drawing for "copy", which is why alternatives were drawn, but it was preferred to all of them. |
| Carousel | A card in the center and the edge of another at each side | Tried in the prototype and withdrawn in favor of the two squares |
| Stack | A card in front and two receding behind | Rejected: reads as layers or a drawer |
| Three bars | Three vertical strokes | Rejected: reads as a pause or a menu to anyone who has not seen it |
| Square | A rounded square, as in stock Android | Not chosen: needs no learning, and has nothing of its own |

The two squares are the decision. They were confirmed again after the row of cards was chosen for multitasking, the arrangement the carousel would have described.

## System navigation default

Gestures were first set as the factory default, with buttons as the option. After seeing both in the prototype the choice was reversed: the bar of buttons is the factory default, because it is part of the heritage and the first thing that makes the system feel like the original. Gestures are the option.

## Multitasking arrangement

The same four open apps in three arrangements.

| Option | What it is | Outcome |
|---|---|---|
| Row of cards | One large card centered, neighbors' edges showing, swiped sideways; as in Windows Phone 8.1 | Chosen: the thumbnail is large enough to recognize, and it moves sideways like the rest of Brise |
| Grid | Four or six smaller apps at once; as in Windows 10 Mobile | Rejected: small thumbnails, and a grid of rectangles that competes with the Tile Grid without being it |
| Stack | Overlapping cards scrolled vertically; as in older Android | Rejected: only the front card shows whole, and it has nothing of Brise |

## Controls on a held Tile

The same six actions in three places, with the messages tile held.

| Option | What it is | Outcome |
|---|---|---|
| Two on the Tile, the rest in the Command Bar | Unpin and resize at the Tile's corners; color, icon, static, and hide in the bar | Chosen: the grid stays free for dragging, and the controls stay off the Tile's content |
| A menu beside the Tile | A floating list of all six | Rejected: it covers the neighboring Tiles, where the Tile would be dropped, and puts six lines of text on screen |
| Everything around the Tile | Six controls on the Tile's edges | Rejected: they cover the Tile's content, and six do not fit a Small tile |

## A notification's actions

The action center with the same notifications, in both themes, showing their actions in three ways.

| Option | What it is | Outcome |
|---|---|---|
| Always visible | A row of buttons on every card | Rejected: only two whole cards fit on screen, and the same labels repeat down the list |
| On hold | Holding a card selects it, and its actions take the Command Bar | Rejected: nothing on screen says the actions exist |
| Expanding | An arrow on each card shows them; the first card arrives expanded | Chosen: they can be found by looking, and the list stays compact |

## A held multitasking card

Multitasking with one card held, in both themes, showing its options in three places.

| Option | What it is | Outcome |
|---|---|---|
| In the Command Bar | The options replace "Close all" while the card is held | Chosen: the card stays visible, the options sit within reach of the thumb, and it is how a held Tile works |
| On the card | Buttons over the darkened card | Rejected: they hide the app being chosen |
| A menu | A floating list over the card | Rejected: it covers part of the card and adds a component |

## App List

The same apps in three drawings.

| Option | What it is | Outcome |
|---|---|---|
| Boxes | Letter in an outlined box, icon in an Accent square; as in Windows Phone | Rejected after being built: two boxes per row, repeated down the screen, read as too square |
| Typographic | Large title, loose light letters in the Accent, icons with no box, the alphabet at the side | Chosen, with the icons in the primary text color so the drawing helps find the app |
| Icon grid | Four columns of icons with names below | Rejected: it is any Android's app drawer, and it resembles the Tile Grid without being it |

## Base icon set

Four open sets, each on every screen of the prototype beside the icons drawn by hand for it. Coverage was checked by name, for 28 icons an Android system needs.

| Set | What it is | Outcome |
|---|---|---|
| Lucide | The closest to the hand-drawn icons; stroke weight can be set; lacks only screen rotation | Chosen |
| Tabler | Smaller and rounder; stroke weight can be set; the largest stroke set, but without a flashlight, a missed call, or voicemail | Rejected |
| Phosphor | Thinner; drawn as outlines, so its weight is fixed; lacks VPN, automatic brightness, and a missed call | Rejected |
| Material Symbols | Lacks nothing, but some icons are filled, its weight is fixed, and it looks like any Android | Rejected |

Icons drawn for Brise will sit beside the base ones for a long time, so a stroke that can be matched decided it. See [Icons](./icons.md).

## Status bar icons

Three directions, for nine icons each, shown enlarged and at 16 in a dark and a light bar, on 2026-12-31.

| Direction | What it is | Outcome |
|---|---|---|
| Modules | Solid blocks and quarter discs, with the cut of the mark | Chosen: the most legible when small, and the one that looks like the mark |
| Stroke | One line, like the rest of the icons, with its own geometry | Rejected: consistent, but close to any Android |
| Cobogó | Everything divided into equal small blocks | Rejected: the most distinctive, but it clogs at the real size |

The clock was drawn with the hour strong and the minutes light, as the wordmark sets one part light and the other strong. Without the colon it read as one number, so the colon stayed.

## Adjustments made while building the prototype

Decisions that changed once they could be seen and touched. Each records what it was, what it became, and why.

| Subject | First | Then | Why |
|---|---|---|---|
| Third navigation button | Search, as in Windows 10 Mobile | Multitasking | Search has its own place in the Shelf; multitasking had no visible target |
| System navigation default | Gestures | Buttons | The bar of buttons is part of the heritage |
| Page icons under the Tiles | Two outlined square buttons | Two icons with no box | They had the weight of a main action for a secondary one |
| | Fixed in a strip at the bottom of the page | Part of the scrolling content, resting at the bottom of the page when the Tiles do not fill it | The sideways swipe is the main way; a permanent strip was more than they deserve |
| Home action | Returned to whichever page Home was on | Always lands on the Tile Grid | The rule was already written; the first build broke it |
| Arriving at the Tile Grid | The whole page turned as one piece | Each Tile turns in from the left edge, one just after another | The classic arrival of the original |
| Leaving multitasking | Only the chosen card grew | The others also move away from it, left ones to the left and right ones to the right | Entering already had the others arriving |
| App List | Letter in a box, icon in an Accent square | Typographic, with the alphabet at the side | See App List above |
| Tile Transparency | A token fixed at 86% | A preference in four closed steps | Asked for, as in Windows 10 Mobile |
| | Four closed steps | A slider | As it was in the original; the one preference that is not a closed set |
| | A percentage of opacity | A percentage of transparency | It is what the user is after. The tokens still hold the opacity |
| Action Center Transparency | Opaque only | A slider, from 0% to 100% of what stays legible | Asked for; the user does not need to know the real limit |
| Media tile, Medium | Artwork beside text and one action | Artwork across the whole Tile with one action over it | The three did not fit |
| Media tile, Wide, at Grid Density six | Three actions | Two | Three did not fit; every limit drops by one at six |
| Small tile with a value, at Grid Density six | The value | The icon | No size in the type scale fits 47 dp |
| Wallpaper pattern | Dense, two layers | Sparse, one layer | It competed with the content of the Tiles |
| Page title | The Display size, cut when too long | Steps down until the whole word shows | A title is never cut at the edge |
| Dismissing notifications | One card at a time, or all of them | Also a whole app at once, by swiping its heading | Asked for: one app can fill the list |
| Replying to a notification | A reply action with nowhere to write | The field takes the place of the actions, on the card itself | The message being answered stays in view |
| After a reply is sent | Undecided | The card leaves | The conversation has been dealt with, as when it is marked as read |
| Name of a quick control | One word on one line | One or two words, broken into two lines when needed | "Do not disturb" left its Tile |
| Multitasking with a mouse | The row moved only by touch or trackpad | It can also be dragged with a mouse | Dragging to choose another app did nothing |
| Starting the phone | The prototype opened on Home | It can be restarted: the mark loads and assembles, then the lock screen, then the Tiles arrive | Asked for, to see the whole sequence |
| Changing a preference in Settings | The section went back to its top | It stays where it was scrolled to | Comparing the Pivot titles showed it |
| Notifications and Tiles | Separate | A Tile's count follows the app's notifications, and falls back to the icon at zero | They are two views of the same thing |

### Defects that looking caught and measuring did not

Three times a check passed while the screen was wrong, and only a screenshot showed it:

- Settings was drawn inside a row of the App List, because of an ambiguous selector. Every assertion about its contents passed.
- The text of the multitasking thumbnails was centered, inherited from the button that holds them.
- The row of cards in multitasking jumped during the arrival, because the element being animated was also the scroll-snap target.

And once the reverse: a screenshot showed no animation where there was one, because it was taken after the animation had ended. Measuring each Tile's opacity at a frozen instant showed the cascade.
