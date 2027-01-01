# Releases

## Version numbers

CobogOS has its own version numbers, in three parts.

| Part | Rises when |
|---|---|
| First | The underlying Android version changes |
| Second | A feature release ships |
| Third | A monthly security update ships |

Everything before the first stable version is 0.x. Each milestone in the [roadmap](./roadmap.md) corresponds to a 0.x version.

## Codenames

Each major version, from 1.0 on, has a codename on the theme "Brasilidades", with no fixed category. A codename is never a registered trademark, the name of a living person, or religious or political.

- Each major version has [wallpapers](../brand/wallpapers/README.md) that refer to its codename.
- 1.0 is "Olinda". The 0.x versions carry no codename.
- Where the system says which version it is to a person, such as the first page of setup, it says the codename, and the number only while there is none. The number is in About the phone. In the image they are `ro.cobogos.version.name` and `ro.cobogos.version`.
- "Samba" is noted as a candidate for a later version.

## Channels

| Channel | Built | Signed with | For |
|---|---|---|---|
| Nightly | Automatically | Test keys, and marked as such | Developers |
| Release | By the maintainer | The project's own keys | Users |

Each release ships in two variants: vanilla, and with Google apps.

## Signing

The project's keys are generated once and kept off any server, with an offline backup from the first day. Only the maintainer signs a release, on their own machine. Losing the keys would mean no user could update without wiping their phone.

## Updates

The first version is updated by hand: the user flashes the new image from a computer, following the guide. An in-system updater is [deferred](./deferred.md).

## Security patches

Upstream is tracked monthly through the weekly rebase. The About screen shows the security patch level clearly. The project promises no number of days, because an unkept security promise is worse than none.

## Before a release

- The image boots on the emulator and reaches Home.
- The Surface Inventory has zero Leaks.
- The smoothness threshold is met on the reference device.
- The real-device checklist passes: calls, camera, sensors, battery.
