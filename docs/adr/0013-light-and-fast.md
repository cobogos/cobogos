# CobogOS is light and fast

Being light and fast is one of the two things every change is judged by, beside Full Immersion. Windows Phone was smooth on modest phones, and that was as much its character as the Tiles were. Decided by the maintainer on 2027-01-01.

**The way chosen to build something is the one that costs the phone least, and not the one that is easiest to write.** Cost is processor, GPU, memory, and battery. It is measured, as [the performance check](../testing.md#the-performance-check) says, and not supposed: code that is harder to follow has to show a number that pays for it.

It does not buy speed with what the system promises otherwise. Text stays legible, a screen reader keeps working, permissions stay as few as they are, and a motion of Brise is made cheaper before it is left out.

## Considered Options

- **Measure before each release only**, as [testing.md](../testing.md#performance) had it: rejected because by then the cost is spread over everything and is slow to find. The check before a release stays.
- **Measure when a feature is finished, and compare the ways to build it before writing**: chosen.

## Consequences

- Each feature and screen takes longer, and what was built before the rule is reviewed by it.
- A feature may be finished and not released until it is made lighter.
- A choice of the user that costs more says so, in one line under it.
