# XML follows the user's preferences through resource overlays

The XML output of the token generator is a set of Android resources holding the factory values, plus one resource overlay per other choice of Accent, Corner Style, Grid Density, and Motion Level. When the user changes a preference, the system enables the matching overlay. The theme needs no overlay: dark and light are Android's own night resources.

Settings, dialogs, and the Adapted apps are not written in Compose, and they have to change with a preference while the phone is running. Overlays do that for every app that reads the resources, with no code in any of them.

## Considered Options

- **Theme attributes, with one style per choice**: rejected because every app and every fork would need code that reads the preference and applies the style, and each place that lacked it would be a Leak.

## Consequences

- An overlay is a package of its own, so the image carries fifteen small packages for each package whose resources they change. The generator writes only their resources; the manifests come with the first component that uses them.
- An alias stays a reference in the factory resources, so it follows whichever overlay is enabled. Inside an overlay the value is written out, and the generator refuses one that would depend on another preference.
- Tile Transparency is a slider. Its resource holds the factory value, and the system sets another at runtime.
- The generated resources name the font as a system font family, `source-sans-3`, which the image has to register.
- Whether an overlay takes effect can only be tested on a running Android.
