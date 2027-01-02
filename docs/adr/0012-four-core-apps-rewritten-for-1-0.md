# Four core apps are rewritten in Brise for 1.0

Phone, Settings, Camera, and Clock are written in Brise, by CobogOS, before 1.0. The other core apps (messages, contacts, calculator, files, gallery, browser) are Adapted in 1.0 and rewritten after it, one at a time. This supersedes [ADR-0004](./0004-core-apps-adapted-first-rewritten-later.md) for those four; the rest of it stands, the three states of the Surface Inventory included.

**Every app of the system is redesigned for 1.0, the Adapted ones included.** Each is drawn in Brise in the prototype, with its page under `docs/brise/`, and the app of LineageOS is changed until it is as close to that drawing as it can be without being rewritten. None is left as LineageOS made it.

An Adapted app takes Brise's colors, type, corners, and icons, and may keep some of its own structure. What the maintainer values most in the prototype is the structure: a large title that shrinks and icons that leave as the content scrolls, and sections side by side, changed by dragging. These four are where it is seen most, and Phone and Clock interrupt whatever else is on screen.

Each is designed in the prototype first, and then built with the Brise library to match it.

## Considered Options

- **Every core app Adapted in 1.0**, as ADR-0004 had it: rejected because the screens used most would not look or move like the prototype.
- **Every core app rewritten before 1.0**: rejected because it delays the release by the length of six more apps.
- **Phone and Settings only**: proposed, and extended by the maintainer to Camera and Clock.

## Consequences

- 1.0 takes longer than under ADR-0004: six more apps are drawn, and changed past their resources where the drawing asks for it, which raises patch counts.
- Where an Adapted app differs from its drawing is written on its page, and is where its rewrite starts.
- Being the phone app means answering calls and emergency calls. It is not released before both are tested on a real phone.
- The screens of Settings are many. Its root and the categories used most come first; a screen not rewritten yet opens the Adapted one of LineageOS and is recorded as Adapted. Superseded by [ADR-0014](./0014-settings-beside-the-one-of-lineageos.md): it is a Leak, and none is left at 1.0.
- A rewritten app replaces the one of LineageOS in the image, so it has to cover what other apps ask of it through Android's intents.
