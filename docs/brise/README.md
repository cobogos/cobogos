# Brise

Brise is the design language of CobogOS. It descends from Windows Phone 8.1 and Windows 10 Mobile and is modernized; it reuses none of their assets, typefaces, or names.

Every value here is a Brise Token: defined once, in [`brise/tokens/`](../../brise/tokens/README.md), and generated for each technology that consumes it (ADR-0007, ADR-0009). A color, radius, or type size that is not a token is an error.

Brise can be tried in the [prototype](../../prototype/README.md), where every chapter below is built and the user preferences are the real ones.

## What carries the identity

With rounded corners as the factory default, Brise's identity rests on four things, and none of them is optional:

- large, light typography as the primary element;
- flat color, with no shadows and no gradients, except the darkening of a picture behind text;
- the Tile Grid and its closed set of Tile Sizes;
- motion.

## The rules of a screen

What every screen of the system follows, from the Pivot to the icons, is in the [directives of the interface](./directives.md). Read them before drawing one.

## Little text

A screen is understood at a glance. Labels are one or two words. Long explanatory text is an exception that needs a justification. Large type is used for hierarchy, never as a reason to put more words on screen.

## Reference language

Mock-ups and the Brise prototype are written in English. Layouts must also hold in pt-BR and in longer languages.

## Chapters

| Chapter | Status |
|---|---|
| [Directives of the interface](./directives.md) | Decided |
| [Shape](./shape.md) | Decided |
| [Typography](./typography.md) | Decided |
| [Color](./color.md) | Decided |
| [Tile Grid](./tile-grid.md) | Decided |
| [Navigation](./navigation.md) | Decided |
| [Status bar, action center, and notifications](./status-and-actions.md) | Decided and built in the prototype; notification actions open |
| [Lock screen](./lock-screen.md) | Decided and built in the prototype; unlocking with a PIN, a pattern, a password, a fingerprint, or a face included; what is open is listed there |
| [First-run setup](./first-run.md) | Designed and built in the prototype; pages still missing are listed there |
| [Clock](./clock.md) | Built in the prototype and for Android; what is open is listed there |
| [Camera](./camera.md) | Designed and built in the prototype; what is open is listed there |
| [Phone](./phone.md) | Designed and built in the prototype; what is open is listed there |
| [Keyboard](./keyboard.md) | Decided; drawn on the phone only, the prototype has none. What is open is listed there |
| [Motion](./motion.md) | Decided; values accepted for the first version, to be tuned further on a real device |
| [Icons](./icons.md) | Decided |
| [Sound](./sound.md) | Decided, except the sounds themselves |
| [Components](./components.md) | As built in the prototype |
| [Explorations](./explorations.md) | The comparisons behind each decision, and what changed while the prototype was built |
