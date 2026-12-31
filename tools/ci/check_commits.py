#!/usr/bin/env python3
"""Check that commits follow CONTRIBUTING.md: Conventional Commits with a scope,
signed off by their author, with no other trailer.

    python3 tools/ci/check_commits.py main..HEAD
"""

import re
import subprocess
import sys

TYPES = "build|chore|ci|docs|feat|fix|perf|refactor|revert|style|test"
SUBJECT = re.compile(rf"^(?:{TYPES})\([a-z0-9][a-z0-9_.-]*\)!?: \S")
TRAILER = re.compile(r"^([A-Za-z][A-Za-z0-9-]*): (.+)$")


def problems(message, author):
    """Return what is wrong with one commit message, whose author is 'Name <email>'."""
    lines = message.strip().splitlines()
    found = []
    if not lines or not SUBJECT.match(lines[0]):
        found.append("the subject is not a Conventional Commit with a scope, such as 'fix(tokens): round the radii'")
    last_paragraph = message.strip().split("\n\n")[-1].splitlines() if len(lines) > 1 else []
    trailers = [match.groups() for match in map(TRAILER.match, last_paragraph) if match]
    if ("signed-off-by", author) not in [(key.lower(), value.strip()) for key, value in trailers]:
        found.append("it is not signed off by its author: use git commit -s")
    signed = any(key.lower() == "signed-off-by" for key, _ in trailers)
    others = {key for key, _ in trailers if key.lower() != "signed-off-by"} if signed else set()
    others |= {line.split(":")[0] for line in lines if line.lower().startswith("co-authored-by:")}
    if others:
        found.append(f"it carries {', '.join(sorted(others))}: only the author's sign-off belongs there")
    return found


def git(*arguments):
    return subprocess.run(["git", *arguments], check=True, capture_output=True, text=True).stdout


def main(arguments):
    if len(arguments) != 1:
        print(__doc__, file=sys.stderr)
        return 2
    commits = git("rev-list", "--reverse", "--no-merges", "--end-of-options", arguments[0]).split()
    failed = 0
    for commit in commits:
        author, message = git("show", "-s", "--format=%an <%ae>%n%B", commit).split("\n", 1)
        for problem in problems(message, author):
            failed += 1
            print(f"{commit[:9]} {message.splitlines()[0]!r}: {problem}")
    print(f"{len(commits)} commits, {failed} problems")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
