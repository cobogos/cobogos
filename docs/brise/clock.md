# Clock

Alarms, other cities, a timer, and a stopwatch, and the screen of an alarm that sounds. Designed in the prototype on 2026-12-31, and built for Android on 2027-01-01 ([ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md)). The code, and how it is made to sound on time, are in [clock/](../../clock/README.md).

## The app

A Pivot of four sections.

| Section | Holds |
|---|---|
| Alarm | Each alarm: its time in the Display role, the days in words, and a switch. New alarm is in the command bar |
| World | Each city, how far ahead it is, and its time |
| Timer | Eight lengths as Small Tiles: one tap starts it |
| Stopwatch | The time, Start and Stop, Lap and Reset, and the laps, newest first |

- An alarm that is off is in the secondary text color, so the ones that will sound stand out.
- Tapping an alarm opens it. The hour and the minute are [wheels](./components.md#wheel), with a third one for the half of the day on a 12-hour phone. The days are seven buttons, from the day the week starts on in that region, with their sum in words above them. The sound is the one of the phone until another is chosen.
- An alarm that was snoozed says until when.
- A city is found by typing, with or without its accents. Tapping one offers to remove it.
- Other length, in the command bar of the timer, takes any length up to a day.
- A running timer is one block of the Accent that empties from the top. How much is left reads from across the room, without the number.
- A timer that ended shows the same two answers on its page as on the screen that sounds: Stop, and 1 more minute.
- Numbers are tabular, so nothing moves as they change.

## The Tile

It says one thing. While there is a timer, what is left of it, counting, with Pause or Resume where a button fits. With none, the next alarm and its day. With neither, it is the icon.

## An alarm that sounds

The whole screen is the Accent, as in a [call](./phone.md#a-call): what it is, the time, and two buttons, Stop and Snooze. For a timer, the second one is 1 more minute. Back does not leave it.

Snooze lasts 10 minutes. An alarm nobody answers stops after 10 minutes, and a notification says that it was missed. Two alarms of the same time sound as one. A timer that ends while an alarm sounds waits for it to be answered: nothing but the user silences an alarm, except a later alarm, which puts the first one off.

## Open

- Whether the 10 minutes of snooze, and the 10 until an alarm stops by itself, should be a choice.
- More than one timer at once.
- Naming an alarm. One that another app names shows that name.
- The volume of an alarm.
- An alarm while the phone is in use takes the whole screen in the prototype. Android shows a notification instead, and [a band](./status-and-actions.md#a-notification-arriving) is what Brise has for that.
- The cities and the hours in the prototype are made up.
- The app of LineageOS was also the screen saver of Android, which this one is not.
