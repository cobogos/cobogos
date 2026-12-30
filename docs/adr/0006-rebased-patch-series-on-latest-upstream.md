# Rebased patch series on the latest upstream

CobogOS tracks the current LineageOS branch (24.0, Android 17, at the time of writing) and keeps its changes to each forked repository as a small, identified series of commits rebased on top of the upstream branch. Merging upstream into the forks would scatter CobogOS's changes through history until nobody could say what belongs to the project; pinning to one Android version would turn every migration into a project of its own and delay security patches.

Three rules follow, and they are part of the contribution rules:

1. **New code lives in its own repository.** Everything that is CobogOS's own (Home, the Brise library, the tile service) lives in `org.cobogos.*` repositories with no upstream, and therefore no rebase.
   *Superseded by [ADR-0010](./0010-own-code-in-one-repository.md): it all lives in the `cobogos` repository.*
2. **Fork only when there is no alternative, and on a budget.** Each fork's patch count is tracked in CI; raising it requires justification in the pull request.
3. **Automatic weekly rebase.** A job attempts the rebase every week and reports breakage, so conflicts arrive one at a time.

## Consequences

- Each Android major-version change is a planned, dated milestone in the roadmap.
- Forks have rewritten history on their CobogOS branches; contributors must rebase, never merge, onto them.
- Starting on the newest branch means fewer accumulated upstream fixes, and GSI behavior on the first test phone's older vendor image is unverified.
