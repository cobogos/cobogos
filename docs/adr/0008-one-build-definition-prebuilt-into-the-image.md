# One build definition, prebuilt into the image

CobogOS's own components have a single build definition, the ordinary Android app build. When the system image is assembled, a step builds the components from source with that build and includes the results already compiled; the image build signs them with its own keys. Keeping a second definition in the Android platform build system would mean two definitions that must stay identical forever, and would pin Compose to the version the platform ships.

## Considered Options

- **Two build definitions side by side**: rejected because the second one is debt from the first day, and because the binary tested in the app tier would not be the binary in the image.

## Rules

These exist so that the weak points of this approach never become problems.

1. **Privileged permissions have one source.** Each privileged component declares its system permissions in a file kept beside its code. The image's permission allowlist is generated from those files, never written by hand. A check on every pull request fails when a component requests a privileged permission that its file does not declare.
2. **The image must boot before anything else is judged.** The system-tier test (the image boots on the emulator and reaches Home) runs on every full build and gates every release. A missing permission stops the system from starting, and this test is what catches it.
3. **The prebuild is reproducible.** The toolchain and every dependency are pinned and verified, and the step is a single documented command that runs locally from source with no project-only infrastructure. CI runs that same command.
4. **The image records what it contains.** Each included component carries the commit it was built from, and the image exposes it, so any build can be traced back to source.
5. **Signing is verified.** A system-tier check confirms that each included component is signed with the image's keys and holds the permissions it declared.

## Consequences

- A full build has a step before the platform build. The build guide covers it, and a full local build remains possible for anyone.
- Layers 1 to 3 of the test strategy exercise exactly the binary that ships.
