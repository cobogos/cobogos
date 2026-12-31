#!/usr/bin/env python3
"""Check that Android accepts the generated XML: compile and link the resources, and
each overlay as a package of its own that replaces resources the first one has.

It needs the Android SDK, found through ANDROID_HOME.

    python3 tools/tokens/check_resources.py
"""

import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import brise_tokens as bt

BUILD_TOOLS, PLATFORM = "37.0.0", "android-37.0"
PACKAGE = "org.cobogos.check"
MANIFEST = ('<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{package}">'
            '<application android:hasCode="false"/>{overlay}</manifest>')


def build(name, resources, out, overlay=False):
    """Return the names of the resources in the linked package."""
    sdk = Path(os.environ["ANDROID_HOME"])
    aapt2 = sdk / "build-tools" / BUILD_TOOLS / "aapt2"
    manifest, compiled, package = (out / f"{name}.{kind}" for kind in ("xml", "zip", "apk"))
    manifest.write_text(MANIFEST.format(
        package=f"{PACKAGE}.{name}" if overlay else PACKAGE,
        overlay=f'<overlay android:targetPackage="{PACKAGE}"/>' if overlay else ""))
    subprocess.run([aapt2, "compile", "--dir", resources, "-o", compiled], check=True)
    subprocess.run([aapt2, "link", "-I", sdk / "platforms" / PLATFORM / "android.jar", "--manifest", manifest,
                    "--min-sdk-version", "34", "--target-sdk-version", "37", "-o", package, compiled], check=True)
    dump = subprocess.run([aapt2, "dump", "resources", package], check=True, capture_output=True, text=True).stdout
    return set(re.findall(r"^\s+resource 0x[0-9a-f]+ (\S+)", dump, re.MULTILINE))


def main():
    overlays = sorted(path for path in (bt.DEFAULT_XML / "overlays").iterdir() if path.is_dir())
    with tempfile.TemporaryDirectory() as folder, ThreadPoolExecutor() as pool:
        out = Path(folder)
        factory = build("factory", bt.DEFAULT_XML / "res", out)
        built = list(pool.map(lambda path: build(path.name, path / "res", out, overlay=True), overlays))
    problems = [f"{path.name}: replaces {name}, which the factory resources do not have"
                for path, names in zip(overlays, built) for name in sorted(names - factory)]
    problems += [f"{path.name}: replaces nothing" for path, names in zip(overlays, built) if not names]
    print("\n".join(problems + [f"{len(factory)} resources, {len(overlays)} overlays, {len(problems)} problems"]))
    return 1 if problems or not factory or not overlays else 0


if __name__ == "__main__":
    sys.exit(main())
