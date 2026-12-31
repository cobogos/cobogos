#!/usr/bin/env python3
"""Check that BriseTokens.kt compiles against Compose and gives the values of the source.

Compiles the generated file with the Kotlin compiler and the Compose libraries, runs it
for every combination of preferences, and compares every token with the token files.
What it downloads is pinned by checksum and kept in ~/.cache/cobogos. It needs Java
and the Android SDK, found through ANDROID_HOME.

    python3 tools/tokens/check_compose.py
"""

import hashlib
import os
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

import brise_tokens as bt

CACHE = Path(os.environ.get("XDG_CACHE_HOME", Path.home() / ".cache")) / "cobogos"
PLATFORM = "android-37.0"
GOOGLE = "https://dl.google.com/android/maven2/"
CENTRAL = "https://repo.maven.apache.org/maven2/"
LIBRARIES = {
    GOOGLE + "androidx/compose/animation/animation-core-android/1.13.0/animation-core-android-1.13.0.aar":
        "2b8fc2beedd30bff72faeb44515110ad5c0b651304dcf5b25fc61f251d589b79",
    GOOGLE + "androidx/compose/runtime/runtime-android/1.13.0/runtime-android-1.13.0.aar":
        "39caa686185abd9b3366c04eb4691eb38828af9469d5df1cd6455b89d3b43bd3",
    GOOGLE + "androidx/compose/runtime/runtime-annotation-android/1.13.0/runtime-annotation-android-1.13.0.aar":
        "e2a54a464a34924dd824d54c4208cc69b3765adc981ad773bdc11297b1ce0781",
    GOOGLE + "androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0.aar":
        "b5d23c05886f9c441e3cb004f8ac4614f96e9c1901795742bd9ddb5b8bad1b61",
    GOOGLE + "androidx/compose/ui/ui-geometry-android/1.13.0/ui-geometry-android-1.13.0.aar":
        "d86f77f8f78b27c50755753d3e68bf4215c7071f9ee9ce6d3335f30b91eb0b18",
    GOOGLE + "androidx/compose/ui/ui-graphics-android/1.13.0/ui-graphics-android-1.13.0.aar":
        "4b0db977082ad677338f471a2b97776162e7fcbf578c74a55af712c843cc5917",
    GOOGLE + "androidx/compose/ui/ui-text-android/1.13.0/ui-text-android-1.13.0.aar":
        "da7a21ac01fde97c5377926719e8731ee4035e30a9bde77fae8ec56d1a09d115",
    GOOGLE + "androidx/compose/ui/ui-unit-android/1.13.0/ui-unit-android-1.13.0.aar":
        "51dbb2719c5ffca99fb96afc7531b22225a69d2c455677558a4c6a89f40fe70e",
    GOOGLE + "androidx/compose/ui/ui-util-android/1.13.0/ui-util-android-1.13.0.aar":
        "ef6862049e8eafc4e478e295aee38e015e11f6e35e3026c5ff45cdd626879f34",
    GOOGLE + "androidx/collection/collection-jvm/1.6.0/collection-jvm-1.6.0.jar":
        "839fcec147704611a222159fa84e3e062f68eee80caa549ddd1222d5210a13df",
    GOOGLE + "androidx/annotation/annotation-jvm/1.10.0/annotation-jvm-1.10.0.jar":
        "ddd072ddbb553178e205517ce777b2f05aa9e412982d9ecb4eedc74f1212f697",
    CENTRAL + "org/jetbrains/kotlin/kotlin-stdlib/2.3.21/kotlin-stdlib-2.3.21.jar":
        "6f64eac736db9434dd6925b4a518b9d1d17177652320c37916cf9ba3ce7d7d7a",
    CENTRAL + "org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.11.0/kotlinx-coroutines-core-jvm-1.11.0.jar":
        "d1d75aa01dffbb4d1c520e67e4c4e7f5f6174718e7cb4632412503f2f0e604fa",
}
# With the libraries above, what the compiler itself runs on.
COMPILER = {
    CENTRAL + "org/jetbrains/kotlin/kotlin-compiler-embeddable/2.3.21/kotlin-compiler-embeddable-2.3.21.jar":
        "d3e70fb011675e77ef00f1a68918d3cd91eed26058977d1e3ea2a37a293233af",
    CENTRAL + "org/jetbrains/kotlin/kotlin-script-runtime/2.3.21/kotlin-script-runtime-2.3.21.jar":
        "ec61bf1229c837fa9f4255f34ca69816138b73158e7ae9b8d964cf92ca6dfd2e",
    CENTRAL + "org/jetbrains/kotlin/kotlin-reflect/2.3.21/kotlin-reflect-2.3.21.jar":
        "33e37d9dfa86c7a29ab34e975b5f4a1287b458878611051f3485652220c1a2cb",
    CENTRAL + "org/jetbrains/kotlin/kotlin-daemon-embeddable/2.3.21/kotlin-daemon-embeddable-2.3.21.jar":
        "222fc10a3c22e74d30369bf8a0ca6c4f9372eac7d4a0081e290c256fa4d30fb2",
    CENTRAL + "org/jetbrains/annotations/24.0.1/annotations-24.0.1.jar":
        "61666dbce7e42e6c85b43c04fcfb8293a21dcb55b3c80e869270ce42c01a6b35",
}


def fetch(url, checksum):
    """Return the jar at url, or the one inside it when it is an Android library."""
    file = CACHE / f"{checksum[:16]}-{url.rsplit('/', 1)[1]}"
    if not file.exists():
        with urllib.request.urlopen(url, timeout=60) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != checksum:
            raise SystemExit(f"checksum mismatch: {url}")
        CACHE.mkdir(parents=True, exist_ok=True)
        partial = file.with_suffix(".partial")
        partial.write_bytes(data)
        partial.rename(file)
    elif hashlib.sha256(file.read_bytes()).hexdigest() != checksum:
        raise SystemExit(f"checksum mismatch in the cache: delete {file}")
    if file.suffix != ".aar":
        return file
    jar = file.with_suffix(".jar")
    with zipfile.ZipFile(file) as archive:
        jar.write_bytes(archive.read("classes.jar"))
    return jar


def matches(type_name, text, value):
    """Compare what Dump.kt printed for a token with its resolved value."""
    def near(found, expected):
        return abs(float(found) - expected) < 1e-4

    if type_name == "color":
        return text == f"{round(value.get('alpha', 1) * 255):02X}{bt.to_hex(value)[1:].upper()}"
    if type_name == "dimension":
        return near(text, value["value"])                       # a Dp is stored as its number
    if type_name == "duration":
        return int(text) == round(value["value"] * (1000 if value["unit"] == "s" else 1))
    if type_name == "number":
        return near(text, value)
    if type_name == "cubicBezier":
        parts = text.split(",")
        return len(parts) == 4 and all(near(part, point) for part, point in zip(parts, value))
    if type_name == "typography":
        size, size_sp, weight, spacing, spacing_sp, height, height_em, font = text.split(",")
        return (near(size, value["fontSize"]["value"]) and near(weight, value["fontWeight"])
                and near(spacing, value["letterSpacing"]["value"]) and near(height, value["lineHeight"])
                and {size_sp, spacing_sp, height_em, font} == {"true"})
    return False


def main():
    android = Path(os.environ["ANDROID_HOME"]) / "platforms" / PLATFORM / "android.jar"
    libraries = [fetch(*item) for item in LIBRARIES.items()]
    compiler = [fetch(*item) for item in COMPILER.items()]
    libraries_path = os.pathsep.join(map(str, [*libraries, android]))
    compiler_path = os.pathsep.join(map(str, [*compiler, *libraries[-2:]]))
    with tempfile.TemporaryDirectory() as out:
        subprocess.run(["java", "-cp", compiler_path, "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib",
                        "-no-reflect", "-jvm-target", "17", "-cp", libraries_path, "-d", out,
                        str(bt.DEFAULT_KOTLIN), str(Path(__file__).parent / "compose" / "Dump.kt")], check=True)
        dump = subprocess.run(["java", "-cp", os.pathsep.join([out, libraries_path]), "DumpKt"],
                              check=True, capture_output=True, text=True).stdout

    doc = bt.load(bt.DEFAULT_RESOLVER)
    options, _, type_of = bt.by_token(doc)
    found = {}
    for line in dump.splitlines():
        *choice, name, text = line.split("|")
        found.setdefault(tuple(choice), {})[name] = text
    compared, different = 0, []
    for choice, tokens in found.items():
        # Dump.kt goes through the preferences in this order.
        inputs = dict(zip(("accent", "theme", "corner", "density", "motion"), map(str.lower, choice)))
        for path, value in bt.resolve(doc, inputs).items():
            if type_of(path) == "fontFamily":                   # the caller gives the font
                continue
            compared += 1
            text = tokens.get(bt.kotlin_name(path))
            if text is None or not matches(type_of(path), text, value):
                different.append(f"{path} with {inputs}: Compose has {text}, the source has {value}")
    combinations = 1
    for modifier in doc.modifiers.values():
        combinations *= len(modifier.contexts)
    if len(found) != combinations:
        different.append(f"{len(found)} combinations of preferences instead of {combinations}")
    print("\n".join(different[:20] + [f"{len(found)} combinations, {compared} values compared, {len(different)} different"]))
    return 1 if different else 0


if __name__ == "__main__":
    sys.exit(main())
