# Settings is an app of its own, beside the one of LineageOS until 1.0

Settings in Brise is an app of CobogOS, `org.cobogos.settings`. It is in the image from its first category on, and the Settings of LineageOS stays behind it. A setting whose screen is not written yet opens the one of LineageOS. Each such screen is a Leak in the [Surface Inventory](../../surfaces/README.md), and 1.0 is not released while any of them can be reached from ours. Decided by the maintainer on 2027-01-02.

This supersedes one consequence of [ADR-0012](./0012-four-core-apps-rewritten-for-1-0.md): that a screen not rewritten yet "opens the Adapted one of LineageOS and is recorded as Adapted". The rest of it stands. The maintainer had since asked for no screen of Android to be a fallback, and the two could not both hold.

## Considered Options

- **Keep the Settings of LineageOS in the image until ours is complete**: rejected. Nobody would see the mix of the two, but it would be used late, and every problem would appear at the end.
- **Draw the screens inside the fork of Settings**: rejected. It is thousands of files that change with each Android, and every screen of ours would raise the patch count.

## Consequences

- During development the image shows two styles in Settings.
- 1.0 waits for more screens than ADR-0012 asked for. The ones the drawing does not cover, such as VPN and printing, have to be drawn.
- The Settings of LineageOS keeps answering what other apps ask of it through the intents of Android, until ours does. Whether it can leave the image is seen then.
