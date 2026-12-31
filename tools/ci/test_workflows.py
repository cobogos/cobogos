"""Security rules for the workflows themselves. Run: python3 -m unittest discover tools/ci"""

import re
import unittest
from pathlib import Path

WORKFLOWS = sorted((Path(__file__).resolve().parents[2] / ".github" / "workflows").glob("*.y*ml"))


class WorkflowTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.workflows = {path.name: path.read_text(encoding="utf-8") for path in WORKFLOWS}
        assert cls.workflows, "no workflows found"

    def test_every_action_is_pinned_to_a_commit(self):
        for name, text in self.workflows.items():
            for action in re.findall(r"^\s*(?:- )?uses:\s*(\S+)", text, re.MULTILINE):
                self.assertRegex(action, r"^[\w./-]+@[0-9a-f]{40}$", f"{name}: a tag can be moved to other code")

    def test_permissions_are_read_only_unless_a_job_asks_for_more(self):
        for name, text in self.workflows.items():
            self.assertRegex(text, r"(?m)^permissions:\n  contents: read\n(?! )", name)

    def test_no_workflow_runs_with_secrets_on_code_from_a_fork(self):
        for name, text in self.workflows.items():
            self.assertNotRegex(text, r"\b(pull_request_target|workflow_run)\b", name)

    def test_no_script_is_built_from_an_event(self):
        """${{ }} inside run: would let a branch name or a title run as a command."""
        for name, text in self.workflows.items():
            for step in re.split(r"(?m)^\s+- ", text):
                script = re.search(r"(?ms)^\s*run:(.*?)(?=^\s*(?:env|with|if|name|shell|working-directory):|\Z)", step)
                self.assertNotIn("${{", script.group(1) if script else "", name)

    def test_checkout_does_not_leave_credentials_behind(self):
        for name, text in self.workflows.items():
            self.assertEqual(text.count("actions/checkout@"), text.count("persist-credentials: false"), name)


if __name__ == "__main__":
    unittest.main()
