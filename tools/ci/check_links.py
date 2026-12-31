#!/usr/bin/env python3
"""Check that every link between the repository's Markdown files leads somewhere.

Links to other websites are not followed: a check must not fail because of the network.

    python3 tools/ci/check_links.py
"""

import posixpath
import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import unquote

REPO = Path(__file__).resolve().parents[2]
FENCE = re.compile(r"^ {0,3}(```|~~~).*?^ {0,3}\1[^\n]*$", re.MULTILINE | re.DOTALL)
CODE = re.compile(r"`[^`\n]*`")
LINK = re.compile(r"\]\(<?([^)\s>]+)>?(?:\s+\"[^\"]*\")?\)")
HEADING = re.compile(r"^#{1,6}\s+(.+?)\s*#*$", re.MULTILINE)


def anchors(text):
    """The names GitHub gives the headings of a page."""
    seen, names = {}, set()
    for heading in HEADING.findall(FENCE.sub("", text)):
        heading = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", heading)
        name = re.sub(r"[^\w\- ]", "", heading.lower()).replace(" ", "-")
        count = seen.get(name, 0)
        seen[name] = count + 1
        names.add(f"{name}-{count}" if count else name)
    return names


def links(text):
    """The links of a page to other files of the repository, as they are written."""
    return [link for link in LINK.findall(CODE.sub("", FENCE.sub("", text))) if not re.match(r"[a-z][a-z0-9+.-]*:", link, re.IGNORECASE)]


def resolve(page, link):
    """The path a link leads to, from the root of the repository."""
    path = unquote(link).partition("#")[0]
    return posixpath.normpath(posixpath.join(posixpath.dirname(page), path)) if path else page


def broken(root, files):
    """Return 'file: link: reason' for every link that leads nowhere."""
    root = root.resolve()
    found = []
    for file in files:
        file = file.resolve()
        text = file.read_text(encoding="utf-8")
        for link in links(text):
            path, _, anchor = unquote(link).partition("#")
            target = (file.parent / path).resolve() if path else file
            if not target.is_relative_to(root) or target == root and path:
                reason = "leaves the repository"
            elif not target.exists():
                reason = "no such file"
            elif anchor and target.suffix == ".md" and anchor not in anchors(target.read_text(encoding="utf-8")):
                reason = "no such heading"
            else:
                continue
            found.append(f"{file.relative_to(root)}: {link}: {reason}")
    return found


def main():
    listed = subprocess.run(["git", "ls-files", "-z", "*.md"], cwd=REPO, check=True, capture_output=True, text=True)
    files = [REPO / name for name in listed.stdout.split("\0") if name]
    found = broken(REPO, files)
    print("\n".join(found + [f"{len(files)} files, {len(found)} broken links"]))
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
