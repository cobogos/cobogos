# Phone

Recent calls, a keypad, people, and the screen of a call. In the image it takes the place of the app of LineageOS. How it looks and behaves is in [its chapter](../docs/brise/phone.md); this page says how it is built.

## How it works

```mermaid
flowchart LR
    telecom["Telecom<br/>of Android"] <-->|"what happened,<br/>what to do"| service["CallService"]
    service -->|"Call"| model["CallModel"]
    model -->|"Exchange"| service
    model -->|"Calls"| call["CallScreen"] --> model
    service --> notices["Notices<br/>band, label at the top"]
    notices -->|"full screen when locked"| call
    contacts["Contacts and call log<br/>of Android"] --> book["Book"] --> screen["PhoneScreen"]
    screen -->|"Draft"| keeper["Keeper"] --> contacts
    screen -->|"placeCall"| telecom
```

Android makes and keeps the calls. The app shows them: Telecom binds to `CallService` when a call starts, and lets it go when the last one ends. `CallModel` holds the calls as they are now and knows nothing of Android; what it asks goes through the `Exchange` interface, which the tests replace.

- **Arriving.** A call comes as a notification. Android shows it as a band while the phone is in use, and opens `CallActivity` over the lock screen when it is not. Android rings, and not this app.
- **Missed.** Android tells `MissedReceiver` that a call was missed, and leaves the notification to this app. `Missed` reads the calls nobody has seen from the call log and says each person once, so what shows is always what the log has. Home makes the Tile from those notifications. To mark them as seen, the app may write in the call log, which Android gives to the app chosen for calls.
- **Two calls.** `Calls.front` is the one the screen is about: one that arrives, then one being made, then the one being spoken, then the one on hold.
- **At the ear.** While the sound comes from the earpiece, the proximity sensor turns the screen off.
- **Numbers.** Two numbers are the same when their last eight digits are, so a person is known with or without the code of the country.
- **Codes.** `*#*#code#*#*` goes to the app of the system that listens to it.
- **Writing a person.** `Keeper` changes only names and numbers in the contacts of Android, so what other apps know of someone stays. Someone new goes to the account the user chose for new people, or stays in the phone. One person can come from several accounts: a number is changed in all that have it, and when every account can only be read, what is new goes beside them, as the same person. The page shows the change at once and reads it again once Android has it.
- **Emergency.** `EmergencyActivity` is what Android opens for Emergency: `vendor_cobogos` names this app in `config_emergency_dialer_package`, and if the app is not in the image Android opens its own. The numbers come from `TelephonyManager`, by country. It tells Telecom that the call is meant as one of emergency, since some numbers are also of something else. Nothing of another app is drawn over it.
- **Before the first unlock.** After a restart Android runs only what says it can work without the data of the user. `EmergencyActivity`, `CallService`, `CallActivity`, and `EndReceiver` say so, and read neither people nor calls. What is added to them cannot either.
- **Nothing of its own.** People and calls are read from Android and never copied. The app saves nothing but the number being written, while Android puts the app away. A contact being written is lost if Android ends the app.

## Where things are

Under `src/main/kotlin/org/cobogos/phone/`:

| File or package | Holds |
|---|---|
| `Call.kt`, `CallModel.kt` | What a call is, and the calls of now. No Android. |
| `Recent.kt`, `Person.kt` | The days of the recent calls, and finding a person by a number. No Android. |
| `Book.kt` | Reads people and calls from Android, again only when they change, and only with the app on screen |
| `Draft.kt`, `Keeper.kt` | What is written about someone and what changed in it (no Android), and writing it in the contacts |
| `Country.kt` | Writes a number as the country does |
| `Emergency.kt` | Which numbers of emergency are offered. No Android. |
| `Tones.kt` | The sounds of the keys |
| `PhoneApplication.kt`, `PhoneActivity.kt` | What is made once, and the app, with what other apps ask of it |
| `call/` | What speaks with Telecom: the service, its notifications, the missed calls, and the screens over the lock screen: a call, and Emergency |
| `ui/` | What is drawn: the three sections, a person and their editor, the keys, a call, and Emergency |

## What it costs

Measured on the emulator on 2027-01-01 with 1,000 people, as the time the main thread worked in each frame. Nothing was measured on a phone.

| What | Average | Longest | Over 8 ms |
|---|---|---|---|
| Scrolling the people | 0.6 ms | 4.1 ms | 0 in 359 |
| 12 keys touched | 0.1 ms | 4.9 ms | 0 in 417 |
| Switching sections, four times | 0.2 to 0.8 ms | 6.3 to 8.3 ms | 2 in 637 |
| Writing someone new, then opening a person and editing them | 1.2 ms | 15.2 ms | 1 in 81 |
| The same again, with the app still open | 1.3 ms | 8.2 ms | 1 in 63 |

The frame of 15.2 ms is the first field to write in since the app started, and happens once. The editor of an alarm in Clock, which has none, takes 7.9 ms. The longest frame of switching is the one in which a section shows for the first time and is made whole. It happens once for each section. From nothing, the app opens in 269 to 380 ms, and keeps 40 MB.

Emergency was measured on 2027-01-02, with six keys touched, a number refused, and a block waiting: 1.1 ms on average, 3.7 ms the longest, and none of 25 frames over 8 ms. From nothing it opens in 216 ms, and keeps 21 MB.

People and calls are lists that make only the rows in sight. They are read away from the main thread, and nothing is read or counted with the app out of sight. During a call the time is counted once a second, and only with its screen in sight.

## Permissions

Android gives them all to the app chosen for calls, so [`permissions.json`](./permissions.json) is empty. Installed as an ordinary app, it asks to be that one, and shows nothing until it is.

## Checking a change

```sh
./gradlew :phone:testDebugUnitTest :phone:verifyRoborazziDebug
./gradlew :phone:recordRoborazziDebug   # after changing what is drawn: look at the images
```

The tests make no call. On the emulator, with the app installed:

```sh
adb shell cmd role add-role-holder android.app.role.DIALER org.cobogos.phone
adb emu gsm call 5551234     # it rings; try it with the screen on, and off
adb emu gsm cancel 5551234   # the other side hangs up
```

Seen that way on 2027-01-01: a call arriving with the phone in use and locked, answering, hold, a second call, hanging up, leaving the screen with the call going on, and saving a number as a contact. Seen on 2027-01-02: Emergency over the lock screen, in the United States, Brazil, and Japan, the change of country with the screen open, a number refused, and a call to 911 made before the first unlock, which the simulated modem answers and no carrier receives. Not tried: a call on a real phone, an emergency call that reaches a carrier, two SIM cards, Bluetooth, and the proximity sensor. It is not released before calls and emergency calls are tested on a real phone ([ADR-0012](../docs/adr/0012-four-core-apps-rewritten-for-1-0.md)).
