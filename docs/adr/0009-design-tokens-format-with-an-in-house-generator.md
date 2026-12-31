# Design Tokens format, with an in-house generator

The Brise Token source is written in the Design Tokens format of the W3C Design Tokens Community Group, version 2025.10 (the Format, Color, and Resolver modules), and is read by a small generator of the project's own, written in Python with no dependencies outside the standard library. The format is what protects the project, not the tool: because the files follow an open standard, the generator can be replaced by a standard tool later, or the reverse, without touching the source.

## Considered Options

- **Style Dictionary**: rejected for now. It reads this format and would mean less code to write, but it brings Node and a dependency tree into the system build, and a major-version change of the tool can change generated names. Brise's token set is small and closed, so a general tool solves problems the project does not have.

## Consequences

- The generator implements only the part of the specification Brise uses: groups with inherited `$type`, curly-brace aliases, and a resolver document with sets and modifiers. Its tests validate the token files against those rules, so the files stay readable by other tools.
- Python is already present wherever Android is built, so no contributor installs anything for it.
- Each user preference that is a closed set is a modifier in the resolver document. Tile Transparency is a slider, so it is not a modifier: the source holds its factory value and the system changes it at runtime.
- The format allows lengths only in `px` or `rem`. Brise writes `px`, standing for dp on Android, and type sizes standing for sp.
- The Resolver module states its required `version` as two different dates in two places. The files use `2025-10-01` and the generator accepts both.
- Today the generator writes CSS custom properties, for the prototype. The Compose theme and the XML resources are two more outputs of the same generator.
