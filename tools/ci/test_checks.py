"""Tests for the repository checks. Run: python3 -m unittest discover tools/ci"""

import tempfile
import unittest
from pathlib import Path

import check_commits
import check_links

SIGN_OFF = "Signed-off-by: Ana Lima <ana@example.org>"


class CommitTest(unittest.TestCase):
    def problems(self, message, author="Ana Lima <ana@example.org>"):
        return check_commits.problems(message, author)

    def test_conventional_commit_with_scope_and_sign_off_passes(self):
        for subject in ("feat(tile-grid): close gaps after a tile is removed", "fix(tokens)!: rename the radii"):
            with self.subTest(subject=subject):
                self.assertEqual(self.problems(f"{subject}\n\nWhy: it left holes.\n\n{SIGN_OFF}\n"), [])

    def test_subject_without_type_or_scope_fails(self):
        for subject in ("close gaps", "docs: fix a typo", "feat(): x", "feat(tile grid): x", "wow(tokens): x", "feat(tokens):x"):
            with self.subTest(subject=subject):
                self.assertEqual(len(self.problems(f"{subject}\n\n{SIGN_OFF}\n")), 1)

    def test_missing_sign_off_fails(self):
        self.assertEqual(len(self.problems("feat(tokens): x\n")), 1)

    def test_sign_off_by_someone_else_fails(self):
        self.assertEqual(len(self.problems(f"feat(tokens): x\n\n{SIGN_OFF}\n", "Bia <bia@example.org>")), 1)

    def test_any_other_trailer_fails(self):
        for line in ("Co-Authored-By: Tool <tool@example.org>", "Tool-Session: https://example.org/1"):
            with self.subTest(line=line):
                self.assertEqual(len(self.problems(f"feat(tokens): x\n\n{line}\n{SIGN_OFF}\n")), 1)

    def test_co_author_above_the_last_paragraph_fails(self):
        message = f"feat(tokens): x\n\nCo-authored-by: Tool <tool@example.org>\n\n{SIGN_OFF}\n"
        self.assertEqual(len(self.problems(message)), 1)

    def test_breaking_change_footer_passes(self):
        self.assertEqual(self.problems(f"feat(tokens)!: x\n\nBREAKING CHANGE: names changed\n{SIGN_OFF}\n"), [])


class LinkTest(unittest.TestCase):
    def broken(self, files):
        with tempfile.TemporaryDirectory() as folder:
            for name, text in files.items():
                path = Path(folder) / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text)
            return check_links.broken(Path(folder), [Path(folder) / n for n in files if n.endswith(".md")])

    def test_links_to_files_folders_and_headings_pass(self):
        self.assertEqual(self.broken({
            "a.md": "# One\n[b](./docs/b.md) [h](docs/b.md#the-second-part-x) [me](#one) [d](docs/) [w](https://example.org/x)",
            "docs/b.md": "## The `second` part: X\n[up](../a.md)"}), [])

    def test_missing_file_and_missing_heading_fail(self):
        self.assertEqual(len(self.broken({"a.md": "[x](b.md)\n[y](#nowhere)\n![z](z.png)"})), 3)

    def test_link_out_of_the_repository_fails(self):
        self.assertEqual(len(self.broken({"a.md": "[x](../)"})), 1)

    def test_code_is_not_a_link(self):
        self.assertEqual(self.broken({"a.md": "`[x](b.md)`\n```\n[y](c.md)\n# not a heading\n```\n"}), [])

    def test_repeated_heading_gets_a_number(self):
        self.assertEqual(self.broken({"a.md": "# Same\n# Same\n[x](#same-1)"}), [])


if __name__ == "__main__":
    unittest.main()
