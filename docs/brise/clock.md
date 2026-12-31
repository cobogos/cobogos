# Clock

Alarms, other cities, a timer, and a stopwatch, and the screen of an alarm that sounds. Designed and built in the prototype, on 2026-12-31. The image has the app of LineageOS until this one is built ([ADR-0012](../adr/0012-four-core-apps-rewritten-for-1-0.md)).

## The app

A Pivot of four sections.

| Section | Holds |
|---|---|
| Alarm | Each alarm: its time in the Display role, the days in words, and a switch. New alarm is in the command bar |
| World | Each city, how far ahead it is, and its time |
| Timer | Eight lengths as Small Tiles: one tap starts it |
| Stopwatch | The time, Start and Stop, Lap and Reset, and the laps, newest first |

- An alarm that is off is in the secondary text color, so the ones that will sound stand out.
- Tapping an alarm opens it. The hour and the minute are two columns turned with the finger, and the days are seven buttons with their sum in words above them.
- A running timer is one block of the Accent that empties from the top. How much is left reads from across the room, without the number.
- Numbers are tabular, so nothing moves as they change.

## An alarm that sounds

The whole screen is the Accent, as in a [call](./phone.md#a-call): what it is, the time, and two buttons, Stop and Snooze. For a timer, the second one is 1 more minute. Back does not leave it.

## Open

- Typing any length for the timer, and more than one timer at once.
- The sound, the volume, and the name of an alarm; how long snooze lasts.
- Adding and removing a city. The cities and the hours in the prototype are made up.
- The 12-hour format, and the first day of the week of each region.
- A timer that ends while the phone is in use takes the whole screen here. Android shows a notification instead.
