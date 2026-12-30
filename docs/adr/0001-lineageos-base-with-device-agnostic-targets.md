# LineageOS base with device-agnostic targets

CobogOS is built on LineageOS, and its primary build targets are the Android emulator and a Generic System Image (GSI) rather than any single phone. The project's work is the system UI layer, which is hardware-independent; the first test phone (Redmi 12 4G, `fire`, MediaTek) has no official LineageOS support, and owning a device port would put hardware bring-up ahead of the product. A GSI also lets people with different phones run the system, which the project needs to form a community.

## Considered Options

- **LineageOS fork with a `fire`-specific build**: rejected because it makes the project the maintainer of a MediaTek device port before any UI exists.
- **Pure AOSP with our own device bring-up**: rejected for the same reason, plus losing LineageOS's fixes, Google-free base apps, and security-patch merge process.

## Consequences

- The emulator is the reference environment for development, CI, and verifying Full Immersion.
- Hardware support on any given phone is only as good as that phone's stock vendor image; some hardware may misbehave under a GSI. This is untested on `fire`.
- A device-specific build remains possible later (community `fire` trees exist for Android 16) without changing the architecture.
