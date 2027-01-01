# CobogOS

An open Android distribution, based on LineageOS, whose every System Surface is presented in one design language, Brise.

## Start here

[docs/next-steps.md](./docs/next-steps.md) says where the work stands, what to do next, and how to check it.

## Full Immersion

Full Immersion is the directive every change is judged by: the user never sees a different system underneath. A System Surface outside Brise is a Leak, and a Leak is a bug.

Every screen follows the [directives of the interface](./docs/brise/directives.md): the Pivot, where actions go, how much a screen says, the block, and the icons.

A change to a System Surface is done when that surface is Native or Adapted in all three Corner Styles and both themes, and its entry in the Surface Inventory says so.

## Light and fast

CobogOS is light and fast, as Windows Phone was on modest phones ([ADR-0013](./docs/adr/0013-light-and-fast.md)). Of the ways to build something, take the one that costs the phone least in processor, GPU, memory, and battery, and not the one that is easiest to write. Measure it: harder code has to show the number that pays for it.

## Vocabulary

Name things with the terms in [CONTEXT.md](./CONTEXT.md), spelled exactly as they are there, in code, commits, and prose. Each term lists the words to avoid. A concept with no term there is a question for the maintainer.

## Where code goes

New code lives in the `cobogos` repository, under the package prefix `org.cobogos`. A patch to a forked upstream repository raises that fork's patch count, and is justified in its pull request.

## Commits

Conventional Commits with a scope, for example `feat(tile-grid): close gaps after a tile is removed`, signed off for the DCO (`git commit -s`). In a fork, one commit per logical change, so the patch series stays countable.

The human who makes a commit is its only author: commit messages and pull request descriptions carry the author's name and sign-off and nothing else.

A change that contradicts an ADR brings a new ADR that supersedes it.

## Privileged permissions

A component that needs a system permission declares it in the permissions file beside its code. The image's allowlist is generated from those files.

## Tests

New behavior arrives with a test; for logic, write the test first. A bug fix arrives with a regression test that fails before the fix. Where two components meet, cover the seam with an integration test. Put privileged platform features behind an interface with a test implementation.

## Documentation

Everything is documented: what it is for, how it works, and how to change it. Read [docs/documentation.md](./docs/documentation.md) before writing any.

- A change updates the page that owns what it changed, in the same commit or pull request. Without that it is not done.
- Each fact has one owner. Link to it; do not write it twice.
- A new directory, package, or script is named in the README beside it. A new directory at the root brings a README.
- Write only what is true today, and only commands you ran. Say what was not checked.
- After a change, search the documentation for the names, commands, and paths it made old.
- Run `python3 tools/ci/check_docs.py` and `python3 tools/ci/check_links.py`.

## Verifying a surface

After changing a System Surface, look at it: render it and read the screenshot. For the prototype, `tools/prototype/drive.sh` drives it in a headless browser and writes one. An assertion about its contents can pass while it is drawn in the wrong place. Say plainly what was looked at, what was only measured, and what was not checked. Motion cannot be verified from a screenshot; report it as untested by eye.

## The performance check

When a feature or a screen works, stop and check what it costs before starting the next one: processor, GPU, memory, and battery. The step is not done until [the check](./docs/testing.md#the-performance-check) passes and its result is written down. Before writing, ask what each way to build it costs.

## Brise Tokens

Every color, radius, type size, spacing, and duration comes from a Brise Token. The source is `brise/tokens/`; change a value there, then run `python3 tools/tokens/brise_tokens.py build` and `python3 -m unittest discover tools/tokens`. Generated files are regenerated, never edited.

## Decisions belong to the maintainer

Ask before deciding anything the documents leave open: put the options, a recommendation, and the trade-off to the maintainer, one question at a time. A fact that can be looked up is looked up instead.

When something is postponed, record it in [docs/deferred.md](./docs/deferred.md) at once, with the reason and what brings it back.

## Language

English everywhere in the repository. The README and the install guide also exist in pt-BR.

## Assets

Every typeface, icon, sound, and image is original or freely licensed for redistribution, with its origin recorded beside it. Windows Phone and Windows 10 Mobile are a reference for ideas only.

When a change touches a System Surface, replace that surface's base-set icons with Brise-drawn ones in the same change, or open a follow-up tracked against that surface.

## Read before acting

| Before | Read |
|---|---|
| Changing anything for the first time | [docs/changing.md](./docs/changing.md): which file holds it, and what to run after |
| Writing documentation, or adding a directory, package, or script | [docs/documentation.md](./docs/documentation.md) |
| Changing how any System Surface looks, moves, or sounds, or drawing an app | The [directives of the interface](./docs/brise/directives.md), the matching chapter under [docs/brise/](./docs/brise/), and how it is built in [prototype/](./prototype/README.md) |
| Proposing an approach to architecture, the base, tiles, core apps, Google services, or upstream tracking | [docs/adr/](./docs/adr/): the approach may already be decided, with its rejected alternatives |
| Writing or changing tests, adding a System Surface, or finishing a feature or a screen | [docs/testing.md](./docs/testing.md) |
| Proposing a feature | [docs/deferred.md](./docs/deferred.md): it may be deferred with a trigger, or out of scope |
| Picking up an undecided topic | [docs/decisions.md](./docs/decisions.md) |
| Building, or placing code in a repository | [docs/architecture.md](./docs/architecture.md) |
| Preparing or numbering a release | [docs/releases.md](./docs/releases.md) |
