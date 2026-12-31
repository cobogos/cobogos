# Camera

Designed and built in the prototype, on 2026-12-31, over a drawn scene: no camera is used there. The image has the app of LineageOS until this one is built ([ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md)).

## The screen

The picture fills the screen, behind the system's bars, in both themes. Everything that is touched is at the bottom, within reach of the thumb, over a dark layer that keeps it readable on any picture. Nothing is at the top.

| Row | Holds |
|---|---|
| First | Flash, with its state in words; the zooms; More |
| Second | The last picture, the shutter, and changing the camera |
| Third | The modes: Video, Photo, Scan |

- The shutter is a block with the corners of the surface, the largest thing on the screen. In Video its center is red, and shrinks while recording.
- Dragging the picture sideways changes the mode, as it changes the section of a Pivot. The mode in use has the same bar of the Accent under it.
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
