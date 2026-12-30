# Two official variants, and no integrity bypass

CobogOS ships two official variants from the same build: a vanilla image with nothing from Google, and one with Google apps. The vanilla variant is the reference: it is what the emulator and CI run, and where Full Immersion is verified. The Google variant exists because most people cannot use a phone day to day without Play Services.

The project does not ship or promise workarounds for Google's Play Integrity checks. On an unlocked bootloader some banking and payment apps fail those checks, and which ones fail changes without notice. Bypassing them is an arms race that would make the project depend on tricks that break monthly. Compatibility with such apps is a known limitation, out of scope.

## Considered Options

- **Vanilla only**: rejected because few people could use it daily.
- **microG built in**: rejected because compatibility is partial and it requires maintaining signature spoofing in the system.
- **Google apps only**: rejected because it drives away people who want a free system and makes the reference build depend on proprietary binaries.

## Consequences

- Release artifacts are doubled.
- Redistribution of Google's proprietary binaries in the Google variant is a legal gray area that the release process must address before the first public build.
