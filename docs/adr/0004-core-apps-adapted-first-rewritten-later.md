# Core apps are adapted first and rewritten later

> Superseded for Phone, Settings, Camera, and Clock by [ADR-0012](./0012-four-core-apps-rewritten-for-1-0.md).

For the first version, the core apps (phone, messages, contacts, clock, calculator, files, camera, gallery, browser) are the LineageOS apps with Brise's colors, typography, Corner Style, and icons applied; their screen structure stays upstream's. Each is then rewritten in Brise, one at a time, in an order set by the roadmap. Rewriting all of them before a first release would delay it by years; shipping them unchanged would violate Full Immersion on the first tap.

To keep the directive honest, every System Surface is tracked in the Surface Inventory in one of three states: Native, Adapted, or Leak. Adapted is registered debt with a planned rewrite, not a bug. Leak is always a bug.

## First-version exit criteria

- Zero Leaks across the Surface Inventory.
- Native is required for Home, lock screen, status bar, notifications and quick controls, Settings, system dialogs, and the first-run setup.
- Adapted is accepted for the core apps.

## Consequences

- Full Immersion is verified per Corner Style, so each surface is checked in Classic, Soft, and Modern.
- Navigation inside Adapted apps will not match Brise until they are rewritten.
