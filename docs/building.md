# Building the image

From the source to a CobogOS that starts. What has been done is an image for the emulator, on one machine. [What was not tried](#what-was-not-tried) is said at the end.

To change Home and see it, no image is needed: [home/README.md](../home/README.md) says how to run it on any phone.

## What the machine needs

| | Used here | Notes |
|---|---|---|
| System | Linux on x86-64 | Android builds on nothing else |
| Memory | 32 GB, and 8 GB of swap | Less was not tried. With 32 GB, [the steps for it](#with-32-gb-of-memory) are not optional. |
| Disk | 300 GB free, on an SSD | The source takes 133 GB and what is built from it as much again |
| Processor | 16 threads | Fewer take longer, and nothing else |

These programs, besides what Ubuntu 24.04 brings: `git`, `git-lfs`, `repo`, `flex`, `gperf`, `xsltproc`, and `ccache`, which is optional and makes a second build faster. Compiling Home needs a JDK 21 and an Android SDK. Running the image needs the SDK's emulator.

## The steps

### 1. Get the source

The commands are in the README of [manifest](https://github.com/cobogos/manifest). All that follows runs at the root of that tree.

### 2. Bring what is ours

```sh
python3 vendor/cobogos/tools/assemble.py cobogos
```

It compiles Home and writes the colors, corners, typeface, icons, and motions into `vendor/cobogos`. Run it again after any change in `cobogos`.

### 3. Build

```sh
vendor/cobogos/tools/build/build.sh lineage_sdk_cobogos_x86_64-cp2a-userdebug emu_img_zip
```

`build.sh` does what `lunch` and `m` do, with limits: it stops itself, and nothing else, when it asks for too much memory, and it stops before the disk is full. Its first lines name the limits and how to change them.

The image is `out/target/product/emu64x/sdk-repo-linux-system-images.zip`. Building it again after changing SystemUI, Settings, and Home took 53 minutes here.

### 4. Start it

Once, make a virtual device named `cobogos` in Android Studio: a Pixel 7, x86-64. Then:

```sh
unzip out/target/product/emu64x/sdk-repo-linux-system-images.zip -d image
GPU=host vendor/cobogos/tools/build/boot.sh image/x86_64
```

It has no window: `adb -s emulator-5580` reaches it, and `adb -s emulator-5580 exec-out screencap -p > screen.png` takes a picture of it. With `GPU=host` it started in 43 seconds. Drawing without the graphics card is so slow that Android takes parts of itself for dead and restarts them.

## With 32 GB of memory

The build first reads the whole tree, and that alone asks for more than 32 GB. Two things bring it down. Do both once, before the first build:

```sh
vendor/cobogos/tools/build/slim.sh
git -C build/blueprint apply "$PWD/vendor/cobogos/tools/build/blueprint-memory.patch"
```

- **`slim.sh`** hides the directories that an emulated phone does not use. It leaves a file named `.find-ignore` in each; deleting those files undoes it. **It is for the emulator only:** it hides the code of phones with Qualcomm, Samsung, and NXP parts.
- **The patch** makes the build give memory back more often. The reading takes longer.

What is hidden is left out of the image without a word, and the image may then not start. Two scripts ask before hours are spent:

| Script | Says | Expected |
|---|---|---|
| `hidden.sh <product>` | Which packages of the image are hidden | One line: the LineageOS fonts, which ours replace |
| `missing.sh <product without release> <target>` | Which modules the target needs and does not find. Run it after `build.sh <product> nothing`. | `nothing missing` |

Close the browser, the emulator, and Gradle (`./gradlew --stop`) while it builds. On a desktop with `systemd-oomd`, such as Ubuntu, a shortage of memory that lasts ends the whole desktop session and not the build: it looks as if the machine had restarted. `journalctl -b | grep oomd` says if that was it.

Reading the tree takes about 21 GB whatever `JOBS` is. Lowering `BUILD_MEMORY` below that does not help: it pushes the build into swap, which is what brings `systemd-oomd` in.

## Building one part

A change to one app does not need a whole image:

| Changed | Target |
|---|---|
| The Action Center, the status bar, the lock screen | `SystemUI` |
| Settings | `Settings` |
| An overlay | Its name, such as `CobogosOverlaySystemui` |
| A motion between screens, or a resource of the framework | Only the whole image: `emu_img_zip` |

Do not change the source while it builds: the build may take half of the change.

## Other images

**A phone.** Its own product file in `vendor/cobogos/products/`, which inherits the LineageOS product of that phone, and its repositories in the manifest. How to write one is in the README of [vendor_cobogos](https://github.com/cobogos/vendor_cobogos). The target of LineageOS for a phone is `bacon`.

**A Generic System Image.** One system for phones that support Treble. It has no product file yet.

## What was not tried

- Building for a phone, and a Generic System Image.
- Getting the source from the manifest to a finished image in one go, on a clean machine. The steps above were each run, on a tree that already existed.
- Another Linux, another processor, or another amount of memory.

Whoever tries one of these: please correct this page.
