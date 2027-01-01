# Contributing to CobogOS

Thank you for wanting to help. This page holds the rules; the reasons are in the documents it links to.

By taking part you agree to the [Code of Conduct](https://github.com/cobogos/.github/blob/main/CODE_OF_CONDUCT.md). To report a problem under it, write to contato@cobogos.org.

## Before you start

| You want to | Read first |
|---|---|
| Find which file to change, and what to run after | [How to change something](./docs/changing.md) |
| Understand how the system is put together | [Architecture](./docs/architecture.md) |
| Change how something looks, moves, or sounds, or draw a screen | The [directives of the interface](./docs/brise/directives.md) and the matching chapter of [Brise](./docs/brise/README.md) |
| Propose a feature | [Deferred and out of scope](./docs/deferred.md): it may already be planned, or decided against |
| Propose a different approach | The [decision records](./docs/adr/): it may already have been considered |
| Name anything | The [glossary](./CONTEXT.md) |

The project's language is English: code, commits, issues, pull requests, and documentation. The README and the install guide also exist in Brazilian Portuguese.

## Your first change

1. Fork the repository and create a branch.
2. Find the file in [How to change something](./docs/changing.md). Documentation, icons, and design values need only Python 3. Kotlin needs a JDK 21 and an Android SDK, and the tests run without a phone.
3. Make the change, and run the checks that page gives for it.
4. Commit with `git commit -s` and open a pull request. The template asks for what a review needs. A draft is welcome when you want an opinion first.

Found a security problem? Do not open an issue: see [SECURITY.md](https://github.com/cobogos/.github/blob/main/SECURITY.md).

## The rule every change is judged by

**Full Immersion**: the user never sees a different system underneath. Every System Surface is Native, Adapted, or a Leak, and a Leak is a bug.

A change to a System Surface is complete when:

- it is verified in the three Corner Styles (Classic, Soft, Modern) and both themes;
- its entry in the Surface Inventory is up to date;
- its base-set icons are replaced by Brise-drawn ones, or a follow-up is opened and tracked against that surface.

## Where code goes

- New code lives in the `cobogos` repository, under the package prefix `org.cobogos`.
- A patch to a fork of an upstream repository is a last resort. Each fork has a patch count tracked in CI, and raising it needs a justification in the pull request.
- Forks are rebased onto upstream every week. Rebase onto a fork's CobogOS branch; never merge into it.

## Brise Tokens

Every color, radius, type size, spacing, and duration comes from a Brise Token. A value written by hand fails the automated checks. Generated token files are regenerated from the single source, never edited.

## Commits

- [Conventional Commits](https://www.conventionalcommits.org/), with a scope: `feat(tile-grid): close gaps after a tile is removed`.
- In a fork, one commit per logical change, and its subject starts with `CobogOS:`, so that the patch series can be told from upstream and counted.
- Every commit is signed off under the [Developer Certificate of Origin](https://developercertificate.org/): `git commit -s`. There is no contributor license agreement.
- The human who makes a commit is its only author. Commit messages and pull request descriptions carry no tool attribution.

## Tests

- New behavior arrives with a test. For logic, the test is written first.
- A bug fix arrives with a regression test that fails before the fix.
- Where two components meet, the seam is covered by an integration test.
- A test depends on nothing outside itself: no network, no real clock, no device state.

The full strategy is in [docs/testing.md](./docs/testing.md).

## Documentation

A change comes with its documentation, in the same pull request. What belongs where, and how it is written, is in [docs/documentation.md](./docs/documentation.md). An automated check fails when something new is not described.

## Pull requests

- Everything lands by pull request. The main branch is protected: it takes only commits that passed the automated checks and that someone else approved, and its history is never rewritten ([the rules](./docs/repositories.md#settings-on-github)).
- A maintainer reviews and lands every pull request. Its commits enter the main branch as they are, by fast-forward, so their signatures stay valid: rebase onto the main branch if it has moved on.
- A pull request that contradicts a recorded decision brings a new decision record that supersedes the old one.
- When something is postponed, it is added to [docs/deferred.md](./docs/deferred.md) with the reason and what brings it back.

## Assets

Every typeface, icon, sound, and image is original or freely licensed for redistribution, with its origin and license recorded beside it. Nothing comes from Windows Phone or Windows 10 Mobile: they are a reference for ideas only.

## License

By contributing you agree that your code is licensed under the [Apache License 2.0](./LICENSE) and your documentation under [Creative Commons Attribution 4.0](https://creativecommons.org/licenses/by/4.0/). You keep the copyright to what you write; notices name "The CobogOS contributors". The name and mark are covered by the [trademark policy](./TRADEMARKS.md).
