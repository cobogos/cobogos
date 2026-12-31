#!/usr/bin/env python3
"""The Surface Inventory: checks it, sums it up, and captures every surface on a running CobogOS.

    surfaces.py check                      the file is well formed
    surfaces.py summary                    how many surfaces are Native, Adapted, and Leaks
    surfaces.py leaks                      the Leaks, one to a line; fails while there is one
    surfaces.py capture DIR [ID...]        opens each surface over adb and saves a screenshot
"""
import argparse
import collections
import json
import pathlib
import re
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parents[2]
INVENTORY = ROOT / "surfaces" / "inventory.json"
STATES = ("Native", "Adapted", "Leak")
# Drawn for Brise, from the base set, whatever upstream Android has, or no icons at all.
ICONS = ("Brise", "Base", "Upstream", "None")
REQUIRED = {"id", "name", "owner", "open", "state", "icons"}
OPTIONAL = {"note"}
SETTLE = 2.5


def load(path=INVENTORY):
    return json.loads(pathlib.Path(path).read_text(encoding="utf-8"))


def problems(inventory):
    found = []
    if inventory.get("version") != 1:
        found.append("the version is not 1")
    seen = collections.Counter(surface.get("id") for surface in inventory.get("surfaces", []))
    found += [f"{id}: listed {count} times" for id, count in seen.items() if count > 1]
    for surface in inventory.get("surfaces", []):
        id = surface.get("id", "(no id)")
        if missing := REQUIRED - surface.keys():
            found.append(f"{id}: no {', '.join(sorted(missing))}")
            continue
        if unknown := surface.keys() - REQUIRED - OPTIONAL:
            found.append(f"{id}: unknown {', '.join(sorted(unknown))}")
        if not re.fullmatch(r"[a-z0-9-]+\.[a-z0-9-]+", id):
            found.append(f"{id}: an id is group.name, in lower case")
        if surface["state"] not in STATES:
            found.append(f"{id}: the state is one of {', '.join(STATES)}")
        if surface["icons"] not in ICONS:
            found.append(f"{id}: icons is one of {', '.join(ICONS)}")
        if not surface["open"] or not all(isinstance(line, str) and line for line in surface["open"]):
            found.append(f"{id}: open is a list of shell commands")
        if surface["state"] == "Native" and surface["icons"] == "Upstream":
            found.append(f"{id}: a Native surface does not show upstream's icons")
    return found


def summary(inventory):
    states = collections.Counter(surface["state"] for surface in inventory["surfaces"])
    return ", ".join(f"{states[state]} {state}" for state in STATES)


def capture(inventory, folder, only, serial=None):
    adb = ["adb"] + (["-s", serial] if serial else [])
    folder = pathlib.Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    failed = []
    for surface in inventory["surfaces"]:
        if only and surface["id"] not in only:
            continue
        # Each surface starts from the same place: awake, unlocked, nothing open.
        for line in ("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard", "cmd statusbar collapse", "input keyevent KEYCODE_HOME"):
            subprocess.run(adb + ["shell", line], capture_output=True)
        time.sleep(1)
        said = ""
        for line in surface["open"]:
            result = subprocess.run(adb + ["shell", line], capture_output=True, text=True)
            said += result.stdout + result.stderr
        time.sleep(SETTLE)
        if "Error" in said or "Exception" in said:
            failed.append(surface["id"])
        image = subprocess.run(adb + ["exec-out", "screencap", "-p"], capture_output=True).stdout
        (folder / f"{surface['id']}.png").write_bytes(image)
    return failed


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["check", "summary", "leaks", "capture"])
    parser.add_argument("rest", nargs="*")
    parser.add_argument("--serial")
    args = parser.parse_args()
    inventory = load()
    if args.command == "check":
        found = problems(inventory)
        print("\n".join(found) or f"{len(inventory['surfaces'])} surfaces: {summary(inventory)}")
        return bool(found)
    if args.command == "summary":
        print(summary(inventory))
        return 0
    if args.command == "leaks":
        leaks = [surface["id"] for surface in inventory["surfaces"] if surface["state"] == "Leak"]
        print("\n".join(leaks))
        return bool(leaks)
    if not args.rest:
        parser.error("capture needs a folder")
    failed = capture(inventory, args.rest[0], set(args.rest[1:]), args.serial)
    print("\n".join(f"did not open: {id}" for id in failed) or "every surface opened")
    return bool(failed)


if __name__ == "__main__":
    sys.exit(main())
