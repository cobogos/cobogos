"""Tests for the repository checks. Run: python3 -m unittest discover tools/ci"""

import tempfile
import unittest
from pathlib import Path

import check_docs
import check_links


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


class DocsTest(unittest.TestCase):
    def test_a_directory_without_a_page_is_found(self):
        self.assertEqual(check_docs.without_page({"home/a.kt", "tiles/README.md", "docs/x.md", "README.md"}), ["home"])

    def test_what_a_page_does_not_name_is_found(self):
        pages = {"home/README.md": "`grid/` and `HomeModel`"}
        files = {"home/README.md", "home/k/grid/A.kt", "home/k/HomeModel.kt", "home/k/tiles/B.kt", "home/k/test_x.py"}
        self.assertEqual(check_docs.unnamed(files, pages.get, {"home/README.md": "home/k"}), [("home/README.md", "tiles")])

    def test_a_page_nobody_links_to_is_found(self):
        pages = {"README.md": "[d](./docs/a.md) [adr](docs/adr/)", "docs/a.md": "[up](../README.md#x)", "docs/adr/1.md": "", "docs/lost.md": "[r](a.md)"}
        self.assertEqual(check_docs.unreachable(set(pages), pages.get, ["README.md"]), ["docs/lost.md"])

    def test_a_directory_with_a_readme_leads_only_to_it(self):
        pages = {"README.md": "[h](home)", "home/README.md": "", "home/other.md": ""}
        self.assertEqual(check_docs.unreachable(set(pages), pages.get, ["README.md"]), ["home/other.md"])


if __name__ == "__main__":
    unittest.main()
