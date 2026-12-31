#!/usr/bin/env python3
"""Check that everything in the repository is documented, as docs/documentation.md asks.

    python3 tools/ci/check_docs.py

It fails when
- a directory that needs a page has no README.md;
- a page does not name something that sits beside it, so a new file or package arrives undescribed;
- a page cannot be reached by links from the README or from AGENTS.md, so nobody would find it.

It cannot tell whether what a page says is true. That is for whoever reviews the change.
"""

import subprocess
import sys
from pathlib import Path, PurePosixPath

sys.path.insert(0, str(Path(__file__).parent))
import check_links  # noqa: E402

REPO = Path(__file__).resolve().parents[2]
START = ("README.md", "AGENTS.md")

# Directories that explain themselves in docs/ or that a tool dictates.
NO_PAGE = {"docs", "gradle", ".github"}

# Each page, and the directory whose entries it names. An entry is a file or a directory.
NAMES = {
    "home/README.md": "home/src/main/kotlin/org/cobogos/home",
    "brise/README.md": "brise",
    "brise/library/README.md": "brise/library/src/main/kotlin/org/cobogos/brise",
    "tiles/README.md": "tiles",
    "tools/README.md": "tools",
    "tools/brand/README.md": "tools/brand",
    "platform/README.md": "platform",
    "surfaces/README.md": "surfaces",
    "brand/README.md": "brand",
}

# A test is described by what it tests, and a README does not name itself.
UNNAMED = ("README.md", "test_", "__init__")


def entries(files, folder):
    """What sits directly in a directory, given every file of the repository."""
    depth = len(PurePosixPath(folder).parts)
    inside = {PurePosixPath(f).parts for f in files if f.startswith(f"{folder}/")}
    return sorted({parts[depth] for parts in inside if not parts[depth].startswith(UNNAMED)})


def without_page(files):
    """The top directories that need a README.md and have none."""
    top = {PurePosixPath(f).parts[0] for f in files if "/" in f} - NO_PAGE
    return sorted(folder for folder in top if f"{folder}/README.md" not in files)


def unnamed(files, read, names):
    """Return (page, entry) for each entry its page does not mention. A page may leave out the extension."""
    found = []
    for page, folder in names.items():
        text = read(page)
        found += [(page, entry) for entry in entries(files, folder) if PurePosixPath(entry).stem not in text]
    return found


def unreachable(files, read, start):
    """The Markdown pages that no chain of links from the starting pages leads to."""
    pages = {f for f in files if f.endswith(".md") and not f.startswith(".github/")}
    seen, queue = set(), [page for page in start if page in pages]
    while queue:
        page = queue.pop()
        if page in seen:
            continue
        seen.add(page)
        for link in check_links.links(read(page)):
            target = check_links.resolve(page, link)
            # A link to a directory leads to its README, or to every page in it when it has none.
            inside = {f for f in pages if str(PurePosixPath(f).parent) == target}
            readme = f"{target}/README.md"
            queue += [target] if target in pages else [readme] if readme in pages else inside
    return sorted(pages - seen)


def main():
    listed = subprocess.run(["git", "ls-files", "-z"], cwd=REPO, check=True, capture_output=True, text=True)
    files = {name for name in listed.stdout.split("\0") if name and (REPO / name).exists()}

    def read(name):
        path = REPO / name
        return path.read_text(encoding="utf-8") if path.exists() else ""

    found = [f"{folder}/ has no README.md" for folder in without_page(files)]
    found += [f"{page} does not say what {entry} is" for page, entry in unnamed(files, read, NAMES)]
    found += [f"{page} is not linked from any page a reader can reach" for page in unreachable(files, read, START)]
    print("\n".join(found + [f"{len(found)} things undocumented"]))
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
