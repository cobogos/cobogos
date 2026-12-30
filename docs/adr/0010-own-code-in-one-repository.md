# CobogOS's own code lives in one repository

Everything that is CobogOS's own (the Brise Tokens, the Brise library, Home, the tile service and its API) lives in the `cobogos` repository, under the package prefix `org.cobogos`. This supersedes rule 1 of [ADR-0006](./0006-rebased-patch-series-on-latest-upstream.md), which spoke of several `org.cobogos.*` repositories. The rest of ADR-0006 stands: the project's own code stays out of the forks, has no upstream, and is never rebased.

One repository lets a change that crosses a token, a component, and Home land in a single pull request, checked by a single CI run.

## Considered Options

- **One repository per component**: rejected because a change that crosses components would need coordinated pull requests, which weighs too much on a project that is just starting.

## Consequences

- The repository grows with the project, and moving a part out later takes work.
- The tile API may still move to a repository of its own, as [architecture.md](../architecture.md) says.
- The `manifest`, `vendor_cobogos`, and `website` repositories, and the forks, stay separate.
