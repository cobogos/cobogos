# Clock

Alarms, other cities, a timer, and a stopwatch. In the image it takes the place of the app of LineageOS. How it looks and behaves is in [its chapter](../docs/brise/clock.md); this page says how it is built.

## How it works

```mermaid
flowchart LR
    screen["ClockScreen"] -->|"what the user did"| model["ClockModel"]
    other["Another app"] -->|"AlarmClock intents"| request["RequestActivity"] --> model
    model -->|"ClockState"| screen
    model <--> storage["Storage<br/>device-protected"]
    model -->|"the next alarm, and the timer"| wakeups["Wakeups<br/>AlarmManager"]
    wakeups -->|"on time"| receiver["RingReceiver"] --> service["RingService<br/>sound, vibration"]
    service --> ring["RingActivity<br/>or a notification"]
    ring -->|"Stop, Snooze"| service --> model
    model -->|"Glance"| tile["ClockTile<br/>the Tile on Home"]
    tile -->|"Pause, Resume"| model
    boot["The phone started,<br/>or its clock changed"] --> reschedule["RescheduleReceiver"] --> model
```

`ClockModel` is the only place where anything changes. Each change writes the state and sets the next wake-up again, so what is saved and what will sound cannot disagree. It knows nothing of Android: the storage, the time, and the wake-ups are interfaces, and the tests replace them.

- **On time.** Only the next alarm is given to `AlarmManager`, as an alarm clock, which Android never delays and shows in the status bar.
- **After a restart.** The state is in storage that can be read before the phone is unlocked, and the app starts then too, so an alarm sounds on a phone that restarted at night.
- **A timer** counts from when the phone started, and not from the hour, so changing the hour does not change it.
- **Two at once.** `ClockModel.due` says which of two sounds. An alarm takes the place of a timer or of an earlier alarm, which is put off. A timer never takes the place of an alarm: it comes back each minute until the alarm is answered.
- **Once.** A timer that has sounded does not wake the phone up again. What sounds follows the state, so canceling the timer or turning the alarm off in the app ends it.
- **On the Tile.** Each time the wake-ups are set, `ClockTile` says what the Tile shows, through the [tile API](../tiles/README.md). For a timer it says when it ends, and Home counts, so this app does nothing meanwhile. When Home starts to show the Tile it asks, in `SeenReceiver`.
- **On screen.** Android opens `RingActivity` over the lock screen when the phone is not in use, and shows a notification when it is.

## Where things are

Under `src/main/kotlin/org/cobogos/clock/`:

| File or package | Holds |
|---|---|
| `Alarms.kt`, `Countdown.kt` | What an alarm, a timer, and a stopwatch are, and when each sounds. No Android. |
| `ClockState.kt`, `ClockModel.kt` | Everything the app keeps, and everything that changes it |
| `ClockApplication.kt` | Makes the model once, with the storage, the time, and the wake-ups of Android |
| `Glance.kt`, `ClockTile.kt` | The one thing worth saying outside the app (no Android), and saying it on the Tile |
| `ClockActivity.kt` | The screen |
| `RequestActivity.kt` | What other apps ask for, by the intents of `android.provider.AlarmClock` |
| `ring/` | What sounds: the receivers, the service, its notifications, and the screen over the lock screen |
| `ui/` | What is drawn: the four sections, the pages that set an alarm, a length, and a city, and how hours and days are written in each language |

## What it costs

What counts on screen asks how long until it looks different (`nextChange` in `Countdown.kt`), and sleeps until then: a tenth of a second for the stopwatch, a second or one pixel of the block for the timer, a minute for the world clock. Out of sight nothing counts: neither with the app closed, nor in a section beside the one that shows.

Measured on the emulator on 2027-01-01, in 10 s, as the time of all the threads of the app. Nothing was measured on a phone.

| What | Frames before | Frames now | Processor before | Processor now |
|---|---|---|---|---|
| A timer of 5 minutes | 589 | 80 | 1572 ms | 150 ms |
| The stopwatch | 597 | 198 | 465 ms | 324 ms |
| Both running, with Home on screen | 0 | 0 | 0.3 ms | 0.3 ms |

## Permissions

It asks for nothing that only the system gives. [`permissions.json`](./permissions.json) has the one the image gives it from the start. As an ordinary app, it asks for that one when the first alarm is set.

## Checking a change

```sh
./gradlew :clock:testDebugUnitTest :clock:verifyRoborazziDebug
./gradlew :clock:recordRoborazziDebug   # after changing what is drawn: look at the images
./gradlew :clock:installDebug           # on a phone with Android 12 or later
```

No test makes a sound. After changing `ring/`, set an alarm for the next minute, turn the screen off, and wait for it. To see it after a restart, wait some 20 seconds after installing: until then Android has not saved that the app was opened, and does not start it with the phone.
