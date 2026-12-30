# Next steps

Where the work stands and what to do next, in order. Read this first when picking the project up. It is the one page here that is expected to go stale: update it as steps are done, and delete a step once it is finished and recorded elsewhere.

## Where the work stands

Nothing is public. Two repositories exist, both private for now, in the `cobogos` organization on GitHub:

| Repository | Holds | Will be |
|---|---|---|
| `cobogos` | The specification, the Brise Tokens and their generator, the brand files, and the Brise prototype | Public |
| `website` | The single-page site for `cobogos.org` | Private |

The three steps that come before the first version number are done at working level (see [roadmap.md](./roadmap.md)): the brand identity, the Brise prototype, and the website. There is no Android code yet.

## What only the maintainer can do

These need the maintainer's own hands or judgment. An agent prepares them and stops.

1. **Tune the motions by eye.** Every motion value in [brise/motion.md](./brise/motion.md) is provisional. They were measured at frozen instants and never watched. Open `prototype/index.html` and the website, watch the Turnstile, the arrival of the Tiles, Shrink, Flip, the action center, and the mark assembling, and say what to change.
2. **Read the website's words.** They are in `js/site.js` of the website repository, in English and Portuguese.
3. **Decide the copyright holder** named in notices: the maintainer's name, or "the CobogOS contributors".
4. **Decide when to go public**, and make the `cobogos` repository public. Until then the website's GitHub button leads nowhere.
5. **Upload the organization's avatar** on GitHub, from `brand/avatar-512.png`. This cannot be done from the command line.
6. **Request the bootloader unlock** of the Redmi 12 once the phone is at hand. It must happen before milestone 0.5; the manufacturer's process can take weeks and wipes the phone.

## Next, in order

### 1. Close the prototype

The prototype is built but not closed. What is left is listed in [decisions.md](./decisions.md) under "Brise prototype, before it is closed":

- the gray steps for surfaces, borders, and secondary text, and the semantic colors for error, warning, and success;
- the options shown when a card is held in multitasking;
- how a notification's own actions are shown;
- the motion values, once the maintainer has watched them.

Each is a decision for the maintainer. Put the options and a recommendation, and show them: the maintainer decides best by seeing things side by side.

### 2. Put the website online

- Choose where to host it. The website repository is private, and on GitHub's free plan GitHub Pages publishes only from public repositories, as far as was known when this was written. Check the current plans of GitHub Pages, Cloudflare Pages, Netlify, and Vercel before recommending one.
- Point `cobogos.org` at it. The maintainer owns `cobogos.org` and `cobogos.dev`.
- The site's GitHub button points at `https://github.com/cobogos/cobogos`, which must be public by then.

### 3. Milestone 0.1, Foundation

See [roadmap.md](./roadmap.md) for what it delivers and when it is done. The first tasks:

- **The Compose and XML outputs of the token generator.** The source and the CSS output exist. Add the two outputs to `tools/tokens/brise_tokens.py`, test-first.
- **Confirm how the platform's recents service works** in the current LineageOS branch, to size Home providing multitasking ([brise/navigation.md](./brise/navigation.md) says what is known and how it was learned).
- **Read Lawnicons' license and usage policy** before it is bundled ([brise/icons.md](./brise/icons.md)).
- **Choose the base icon set**, by comparing candidates side by side.
- **The first full build:** an unmodified LineageOS 24 from a `manifest` repository, booted on the emulator. The workstation has 16 cores, about 30 GB of memory, and about 260 GB of free disk, which is short of what a full build needs; check before starting.
- **CI:** the commit-format check, the token tests, and the link check, on GitHub-hosted runners.

## How to check work here

| To check | Do |
|---|---|
| The token files and generator | `python3 -m unittest discover tools/tokens` |
| That the generated CSS is current | `python3 tools/tokens/brise_tokens.py build`, then the tests |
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
