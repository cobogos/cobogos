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
    boot["The phone started,<br/>or its clock changed"] --> reschedule["RescheduleReceiver"] --> model
```

`ClockModel` is the only place where anything changes. Each change writes the state and sets the next wake-up again, so what is saved and what will sound cannot disagree. It knows nothing of Android: the storage, the time, and the wake-ups are interfaces, and the tests replace them.

- **On time.** Only the next alarm is given to `AlarmManager`, as an alarm clock, which Android never delays and shows in the status bar.
- **After a restart.** The state is in storage that can be read before the phone is unlocked, and the app starts then too, so an alarm sounds on a phone that restarted at night.
- **A timer** counts from when the phone started, and not from the hour, so changing the hour does not change it.
- **On screen.** Android opens `RingActivity` over the lock screen when the phone is not in use, and shows a notification when it is.

## Where things are

Under `src/main/kotlin/org/cobogos/clock/`:

| File or package | Holds |
|---|---|
| `Alarms.kt`, `Countdown.kt` | What an alarm, a timer, and a stopwatch are, and when each sounds. No Android. |
| `ClockState.kt`, `ClockModel.kt` | Everything the app keeps, and everything that changes it |
| `ClockApplication.kt` | Makes the model once, with the storage, the time, and the wake-ups of Android |
| `ClockActivity.kt` | The screen |
| `RequestActivity.kt` | What other apps ask for, by the intents of `android.provider.AlarmClock` |
| `ring/` | What sounds: the receivers, the service, its notifications, and the screen over the lock screen |
| `ui/` | What is drawn: the four sections, the pages that set an alarm, a length, and a city, and how hours and days are written in each language |

## Permissions

It asks for nothing that only the system gives. [`permissions.json`](./permissions.json) has the one the image gives it from the start. As an ordinary app, it asks for that one when the first alarm is set.

## Checking a change

```sh
./gradlew :clock:testDebugUnitTest :clock:verifyRoborazziDebug
./gradlew :clock:recordRoborazziDebug   # after changing what is drawn: look at the images
./gradlew :clock:installDebug           # on a phone with Android 12 or later
```

No test makes a sound. After changing `ring/`, set an alarm for the next minute, turn the screen off, and wait for it. To see it after a restart, wait some 20 seconds after installing: until then Android has not saved that the app was opened, and does not start it with the phone.
