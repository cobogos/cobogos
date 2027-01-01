# Documentation

Everything in CobogOS is documented. A person who has never spoken to the maintainer must be able to find out what a thing is for, how it works, and how to change it. A change is not finished while its documentation says something else, or nothing.

This applies to every repository of the project, and to people and agents alike.

## One owner per fact

Each fact is written in one place, and every other page links to it. Two copies drift apart, and nobody can tell which is right.

| Fact | Its owner |
|---|---|
| What the project is, and its state | `README.md`, and `README.pt-BR.md` with the same content |
| What a word means | [CONTEXT.md](../CONTEXT.md) |
| How Brise looks, moves, and sounds | A chapter of [docs/brise/](./brise/README.md) |
| A value: a color, a size, a duration | The file in `brise/tokens/`. Pages give the token's name, not its number. |
| How the system is put together | [architecture.md](./architecture.md) |
| What each repository is, and what it depends on | [repositories.md](./repositories.md) |
| How to build an image, and what the machine needs | [building.md](./building.md) |
| How to install on a phone, and who tested it | [installing/](./installing/README.md), one page per phone |
| Which file to change for what | [changing.md](./changing.md) |
| How a directory works inside | The `README.md` in it |
| What a class, function, or script does | A comment on it, in the code |
| Why a choice was made, and what was rejected | An [ADR](./adr/) |
| What is undecided, postponed, or refused | [decisions.md](./decisions.md), [deferred.md](./deferred.md) |
| How things are verified | [testing.md](./testing.md) |
| The state of each System Surface | [The Surface Inventory](../surfaces/README.md) |
| Where an asset came from, and its license | A file beside the asset |
| Where the work stands | [next-steps.md](./next-steps.md) |

## What a README answers

1. What this is, in one or two sentences, for someone who has just arrived.
2. How it works: the parts, and what passes between them. A diagram when there are more than three parts.
3. Where each thing is.
4. The rules that are not visible in the code, each with its reason.
5. How to change it and how to test it, with the commands.

## What each change brings

| When you | Also update, in the same pull request |
|---|---|
| Add a directory, a package, or a script | The README that lists its neighbors |
| Change how something behaves | The page that owns that behavior |
| Change how a surface looks | The chapter of Brise, and the Surface Inventory |
| Add a preference, a permission, or a dependency | Its owner in the table above |
| Add a Tile Template, or change the tile API | [tiles/README.md](../tiles/README.md): other people build on it |
| Change a command, a file name, or a step | Every page that gives it. Search for the old one. |
| Choose between real alternatives | A new ADR. If it contradicts one, it supersedes it. |
| Postpone something | [deferred.md](./deferred.md), with what brings it back |
| Finish a feature or a screen | What it was measured at, as [the performance check](./testing.md#the-performance-check) says |
| Finish a step | [next-steps.md](./next-steps.md) |

## How to write

- **Only what is true today.** Plans go in the roadmap or in next steps, never in a page that describes the system.
- **A command goes in after it was run and worked.** If it could not be run, the page says so.
- **Say why.** The code shows what it does. A page is worth reading for the reason, the limit, and the mistake it avoids.
- **Do not copy code into a page** to explain it. It goes stale at the next change. Name the file and say what it does. Examples of how to use an API, and commands, are the exception.
- **Short sentences and common words.** Many readers have English as a second language. Terms come from [CONTEXT.md](../CONTEXT.md), spelled as they are there.
- **English**, except the main README and the install guide, which also exist in pt-BR and change together.
- **No private information:** no personal paths, addresses, or account names.

## What checks it

| Check | Fails when |
|---|---|
| `tools/ci/check_docs.py` | A directory has no README, a page does not name something beside it, or no link leads to a page |
| `tools/ci/check_links.py` | A link leads to a file or heading that does not exist |
| The tests of each generator | A generated file is out of date |

No check can tell whether a page is true. Whoever reviews a change reads its documentation against it.
