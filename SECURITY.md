# Security

## Reporting a vulnerability

Use **Report a vulnerability**, in the Security tab of the repository, or write to contato@cobogos.org. Please do not open a public issue, so that the problem can be fixed before it is widely known.

Say what someone could do with it, how to reproduce it, and the version or commit. If you would like to be named when it is fixed, say how.

## What is in scope

- The code in the repositories of the `cobogos` organization: Home, the tile service and its API, the build configuration, and our patches to LineageOS.
- How the system image is put together: permissions given to a component, signing, and defaults.

A problem in LineageOS or in Android itself is best reported to [LineageOS](https://lineageos.org/) or to [Google](https://source.android.com/docs/security/overview/updates-resources), who can fix it for everyone. If you are not sure, write to us.

## Versions

There is no released version yet. Until there is, fixes go to the main branch. How security patches reach a released version is in [docs/releases.md](./docs/releases.md).

## What to know before using it

CobogOS runs on phones with an unlocked bootloader. Images signed with test keys, which is every image built from this source without keys of your own, are for development only: anyone can sign an update for them.
