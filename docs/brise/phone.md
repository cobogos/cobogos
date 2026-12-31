# Phone

The app for calls, and the screen of a call. Designed and built in the prototype, on 2026-12-31. The image has the app of LineageOS: its state is in the [Surface Inventory](../../surfaces/README.md), and that it is rewritten for 1.0 is in [ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md).

## The app

A Pivot of three sections.

| Section | Holds |
|---|---|
| Recent | Calls under the day they were made. A missed call says so in words, in the error color |
| Keypad | The number, the keys, and Call |
| People | The favorites as Small Tiles, then everyone by name |

- Tapping a name opens the person. Calling is always its own button, the phone at the right, so nobody is called by accident.
- The keys go from edge to edge, with no circles. They have the Control radius and the surface color, and the digit is in the Pivot role.
- The number is in the Display role and steps down in size to fit. From the third digit, the person it matches is offered under it.
- Erase appears once there is something to erase.

## A call

The whole screen is the Accent, up to its edges and behind the system's bars, and the name of the person is its title.

- Above the name, one line says the state: Incoming call, Calling, the time, or On hold.
- While the phone is locked, a call that arrives takes the screen. While it is in use, it is [a band at the top](./status-and-actions.md#a-notification-arriving), and the app stays.
- An incoming call has two buttons: Answer, solid, and Decline, a darker tone of the Accent. Neither relies on red or green, which would clash with some Accents and mean nothing to whoever does not tell them apart.
- During a call there are four controls: Mute, Speaker, Keypad, and More, which unfolds Hold and Add call. One that is on is solid.
- End call is solid and as wide as the screen.
- Back and home leave the screen, and the call goes on. A label in the Accent at the top of the screen shows the name and the time, and leads back to it.

## Open

- Voicemail, two SIM cards, video, conference calls, and replying to a call with a message.
- Searching people, and adding one.
- The picture of a person, on their Tile and on the screen of a call.
