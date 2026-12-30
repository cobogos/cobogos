# Compose for new code, and a single source of Brise Tokens

CobogOS's own components are written in Kotlin with Jetpack Compose. Brise's values live in one definition file, and a generator produces from it both the Compose theme and the XML resources consumed by the forks, the Adapted apps, and the framework theme. Generated files are never edited by hand. Brise has to hold across three kinds of code (new Compose components, upstream forks that mix the classic view system with Compose, and XML-themed apps); values written by hand in each place diverge within weeks.

## Considered Options

- **Kotlin with the classic view system**: rejected because it is the end-of-line technology, and custom layouts and motion such as the Tile Grid cost far more in it.
- **Compose with Brise values copied into each place**: rejected because divergence is guaranteed.

## Consequences

- Any color, radius, or type size written by hand is detectable by static analysis and fails review, which makes Full Immersion machine-checkable.
- Corner Styles are sets of token values switched at runtime, and must resolve identically in Compose and in XML.
- The build gains a generation step.
- Compose scrolling performance on modest hardware is an acceptance criterion with a measured number, not an assumption.
