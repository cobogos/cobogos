# Phone

The app for calls, and the screen of a call. Designed and built in the prototype, on 2026-12-31, and [written](../../phone/README.md) on 2027-01-01. It is the phone app of the image: its state is in the [Surface Inventory](../../surfaces/README.md), and that it is rewritten for 1.0 is in [ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md).

## The app

A Pivot of three sections.

| Section | Holds |
|---|---|
| Recent | Calls under the day they were made. A missed call says so in words, in the error color |
| Keypad | The number, the keys, and Call |
| People | The favorites as Small Tiles, four in a row and as many rows as it takes, then everyone by name |

- Tapping a name opens the person. Calling is always its own button, the phone at the right, so nobody is called by accident.
- A person is written in the app, never in another: the name, and as many numbers as it takes, with an empty line always there for one more. Save appears once there is a name and a number.
- The page of a person has Edit and Favorite in its Command Bar. Delete is inside Edit, and asks first. People has New contact.
- The keys go from edge to edge, with no circles. They have the Control radius and the surface color, and the digit is in the Pivot role.
- The number is in the Display role and steps down in size to fit. From the third digit, the person it matches is offered under it. When it is nobody's, saving it as a contact is.
- Touching a recent call from a number that is nobody's opens the number, to call, send a message, or save it. Once saved, the page is the person's.
- Erase appears once there is something to erase. Held, it erases everything.
- With nothing written, Call writes the last number that was called, and calls it at the second touch.
- Holding the 0 writes a +, and holding the 1 calls the voicemail.
- The same call several times in a row is one line, with how many they were.

## A call

The whole screen is the Accent, up to its edges and behind the system's bars, and the name of the person is its title.

- Above the name, one line says the state: Incoming call, Calling, the time, or On hold.
- While the phone is locked, a call that arrives takes the screen. While it is in use, it is [a band at the top](./status-and-actions.md#a-notification-arriving), and the app stays.
- An incoming call has two buttons: Answer, solid, and Decline, a darker tone of the Accent. Neither relies on red or green, which would clash with some Accents and mean nothing to whoever does not tell them apart.
- During a call there are four controls: Mute, Speaker, Keypad, and More, which unfolds Hold and Add call. One that is on is solid.
- End call is solid and as wide as the screen.
- With two calls, the other one is a block under the name. Touching it speaks with it, and puts this one on hold. When one of the two ends, the other is spoken with again, so that nobody is forgotten on hold.
- A call that arrives with this screen in sight shows on it, without a band.
- With two SIM cards and none chosen in Settings, the screen asks which one calls.
- Back and home leave the screen, and the call goes on. A label in the Accent at the top of the screen shows the name and the time, and leads back to it. A call put away before it was answered has the same label, with the name alone. A long name is cut, and the time never is.

## Emergency

What Emergency opens on the lock screen, in the menu of the power button, and in the setup. The maintainer decided on 2027-01-02 that it is a screen of Phone.

- A block for each number that helps, side by side: the number, and who comes. The numbers are those of the country the phone is in, which Android knows: 190, 192, and 193 in Brazil, and only 911 in the United States, for all three. They follow the phone when it travels.
- A block calls at the second touch. After the first it takes the Accent and says so, and it forgets in four seconds. The keys stay in their place meanwhile, and when a number is refused. A pocket cannot call for help by accident.
- The keys are those of Phone. They call a number of emergency at once. Any other is refused, in words, and not in a dialog: the phone is still locked.
- It does not use red: as in a call, a color alone says nothing to whoever does not tell it apart.
- About the owner opens what the owner wrote for whoever helps. That page is still Android's.

## A missed call

One notification for each person: who it was, how many times, and when, with Call and Message. The Tile of the app shows the same, and how many there are in all. Opening Recent, or dismissing the notification, takes them from both.

## Open

- Listening to the voicemail in the app, video, conference calls, and replying to a call with a message.
- Searching people, and adding a number that called to someone who is already a contact.
- The rest of a contact (email, address, picture, the kind of each number), people without a number, and what other apps ask about contacts. They belong to the app of contacts, which [comes later](../deferred.md).
- Choosing between several Bluetooth devices, and deleting a recent call.
- `*#06#`, which shows the number that identifies the phone: reading it needs a permission only the system gives.
- The picture of a person, on their Tile and on the screen of a call.
