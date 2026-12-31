# Camera

Designed and built in the prototype, on 2026-12-31, over a wallpaper: no camera is used there. The image has the app of LineageOS until this one is built ([ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md)).

## The screen

The picture fills the screen, behind the system's bars, in both themes. Everything that is touched is at the bottom, within reach of the thumb, and the picture darkens towards it with no edge, so it is readable on any picture. The top is darkened a little too, for the status bar, and holds nothing else.

| Row | Holds |
|---|---|
| First | Flash, with its state in words; the zooms; More |
| Second | The last picture, the shutter, and changing the camera |
| Third | The modes: Video, Photo, Scan |

- Everything here is [round](./shape.md#round), in the three Corner Styles. The first version was made of blocks, and the maintainer found it ugly: a camera is a lens and a shutter.
- The shutter is a disc in a ring, the largest thing on the screen. In Video its center is red, and shrinks to a small block while recording, which is the sign to stop.
- The zooms share one bar, and the one in use is solid.
- Dragging the picture sideways changes the mode, as it changes the section of a Pivot. The mode in use has a short bar of the Accent under it.
- The last picture has no place until there is one.
- More unfolds the timer and the grid above the rows. Back folds it.
- While recording, only what works then is shown, and the time is at the top.
- Scan has no shutter: it reads what it sees.

## Open

- Pinching to zoom, touching to focus, and the exposure.
- What Scan shows when it reads a code.
- The camera opened by another app, which takes one picture and returns it, and opened over the lock screen.
- The phone on its side.
- Resolution, frame rate, and where pictures are kept.
- The timer is a switch here, and takes the picture at once.
