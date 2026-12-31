# Next steps

Where the work stands and what to do next, in order. Read this first when picking the project up. It is the one page here that is expected to go stale: update it as steps are done, and delete a step once it is finished and recorded elsewhere.

## Where the work stands

Two repositories exist, in the `cobogos` organization on GitHub:

| Repository | Holds | Visibility |
|---|---|---|
| `cobogos` | The specification, the Brise Tokens and their generator, the brand files, and the Brise prototype | Public since 2026-12-30 |
| `website` | The single-page site for `cobogos.org` | Private |

The three steps that come before the first version number are done at working level (see [roadmap.md](./roadmap.md)): the brand identity, the Brise prototype, which the maintainer closed on 2026-12-30, and the website. There is no Android code yet.

## What only the maintainer can do

These need the maintainer's own hands or judgment. An agent prepares them and stops.

1. **Keep tuning the motions.** The maintainer watched the prototype and accepted the values in [brise/motion.md](./brise/motion.md) for the first version. They are adjusted little by little from here, and on a real device at 0.3 Home.
2. **Read the website's words.** They are in `js/site.js` of the website repository, in English and Portuguese.
3. **Upload the organization's avatar** on GitHub, from `brand/avatar-512.png`. This cannot be done from the command line.
4. **Request the bootloader unlock** of the Redmi 12 once the phone is at hand. It must happen before milestone 0.5; the manufacturer's process can take weeks and wipes the phone.

## Next, in order

### 1. Confirm the contact address

The website is online at `cobogos.org`. `cobogos.dev`, `www.cobogos.dev`, and `www.cobogos.org` redirect to it, and so does plain HTTP. Mail for `contato@cobogos.org`, the address the contribution files give, is routed by Cloudflare: send it a message from another account and confirm that it arrives.

### 2. Milestone 0.1, Foundation

See [roadmap.md](./roadmap.md) for what it delivers and when it is done. The first tasks:

- **Confirm how the platform's recents service works** in the current LineageOS branch, to size Home providing multitasking ([brise/navigation.md](./brise/navigation.md) says what is known and how it was learned).
- **The first full build:** an unmodified LineageOS 24 from a `manifest` repository, booted on the emulator. The workstation has 16 cores, about 30 GB of memory, and about 260 GB of free disk, which is short of what a full build needs; check before starting.

### 3. Document how to build and install

Asked for by the maintainer on 2026-12-31. The commands go in only after they were run and worked, so this waits for the first image to boot.

- **`docs/building.md`:** what the machine needs, getting the source, building the image, and building a specific one: for the emulator, a Generic System Image, or a phone. It includes what a machine with 32 GB of memory needs to finish the build.
- **`docs/installing/`**, in English and pt-BR: how to install an image. Images will be published as releases on GitHub; until then the guide starts from an image built at home. One page per phone, written by the people who own it, from a template that says what a page must hold and who tested it.
- **The README of each repository** says what it is, what it depends on, and where the build guide is.

[repositories.md](./repositories.md) is done: what each repository is and how they connect.

## How to check work here

| To check | Do |
|---|---|
| The token files and generator | `python3 -m unittest discover tools/tokens` |
| Commit messages, before a pull request | `python3 tools/ci/check_commits.py main..HEAD` |
| Links between the documents | `python3 tools/ci/check_links.py` |
| That the generated files are current | `python3 tools/tokens/brise_tokens.py build`, then the tests |
| The generated Kotlin and XML | `python3 tools/tokens/check_compose.py` and `python3 tools/tokens/check_resources.py`, with `ANDROID_HOME` set |
| The behavior of the prototype | `node --test tools/prototype/test/prototype.test.mjs` |
| Secrets in the history | `tools/ci/check_secrets.sh` |
| The icons | `python3 tools/icons/brise_icons.py`, then `python3 -m unittest discover tools/icons` |
| A surface of the prototype | `tools/prototype/drive.sh <name> '<javascript>'`, then look at the screenshot it writes |
| The website | In the website repository, `tools/realtime-shot.sh`, then look at the screenshot |

Three things learned while building the prototype, written into [testing.md](./testing.md):

- An assertion about a surface can pass while the surface is drawn in the wrong place. Look at the screenshot.
- Headless Chrome with virtual time does not advance animations reliably. Set `data-motion="reduced"` to see final states, or take the screenshot in real time.
- Motion cannot be verified from a screenshot. Say that it was not watched.

## Working with the maintainer

- Decisions are the maintainer's. Ask, one question at a time, with the options and a recommendation; never infer.
- Show before asking, when the decision is visual.
- Say what was verified, what was only measured, and what was not checked.
- Commits and pull requests carry only the author's name: no tool attribution anywhere in the repository.
- Publishing, making a repository public, and anything else that cannot be undone wait for an explicit yes.
