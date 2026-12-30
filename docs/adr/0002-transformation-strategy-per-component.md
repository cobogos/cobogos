# Transformation strategy chosen per component

CobogOS does not apply one technique to the whole system. Each component uses the cheapest strategy that still delivers Full Immersion, because every modified upstream file becomes a conflict to resolve on each Android rebase.

| Component | Strategy | Reason |
|---|---|---|
| Home (Tile Grid, App List, Shelf, and multitasking) | Replace with a new app | Core of the identity; nothing in the AOSP launcher is reusable; the most isolated component. In current Android the launcher also provides the recent-apps screen, so replacing it means Home provides multitasking. |
| SystemUI (status bar, notifications, quick controls, lock screen, volume, power menu) | Fork and modify | Too coupled to the platform to rewrite; changes are kept in the presentation layer |
| Settings | Modify the root and shared list components, overlay the rest | Hundreds of screens are generated from the same building blocks |
| System theme (type, color, shape, motion, dialogs, sounds) | Resource overlays plus minimal framework patches | Makes permission dialogs, the share sheet, and similar surfaces follow Brise |
| Core apps | See ADR-0004 | |

The requirement is set on the result (Full Immersion), not the mechanism: resource overlays compiled into the system image are allowed wherever they are indistinguishable to the user from modified code.

## Consequences

- Third-party apps keep their own appearance; no strategy changes that.
- Providing multitasking is privileged work tied to the system navigation gestures. It makes Home larger than a launcher, and how the platform's recents service works must be confirmed against the current LineageOS branch before that work is sized.
