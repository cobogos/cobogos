import contextlib
import io
import json
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import settings

CONFIG = {"organization": "o", "bypass": "someone", "repositories": {"a": {"branches": ["~DEFAULT_BRANCH"], "checks": ["Tests"]}}}


class FakeGitHub:
    """Keeps what it is given, as GitHub does."""

    def __init__(self, *names, private=False):
        self.kept = {"users/someone": {"id": 7}, "orgs/o/repos?per_page=100": [{"name": name} for name in names]}
        for name in names:
            self.kept[f"repos/o/{name}"] = {"private": private}
            self.kept[f"repos/o/{name}/rulesets?includes_parents=false"] = []
        self.writes = []

    def call(self, path, method="GET", body=None):
        if method == "GET":
            return self.kept.get(path, False)
        self.writes.append(path)
        if method == "POST":
            self.kept[f"{path}?includes_parents=false"].append({"id": 1, "name": body["name"]})
            path += "/1"
        self.kept[path] = {**(self.kept.get(path) or {}), **(body or {"enabled": True})}


def run(github, *arguments, config=CONFIG):
    said = io.StringIO()
    with contextlib.redirect_stdout(said):
        code = settings.main(list(arguments), github, config)
    return code, said.getvalue()


class SettingsTest(unittest.TestCase):
    def test_looking_changes_nothing(self):
        github = FakeGitHub("a")
        self.assertEqual(1, run(github)[0])
        self.assertEqual([], github.writes)

    def test_after_applying_nothing_differs(self):
        github = FakeGitHub("a")
        run(github, "--apply")
        self.assertEqual((0, "1 repositories, 0 differences\n"), run(github))

    def test_a_rule_changed_by_hand_is_found(self):
        github = FakeGitHub("a")
        run(github, "--apply")
        github.kept["repos/o/a/rulesets/1"]["bypass_actors"].append({"actor_id": 9, "actor_type": "User", "bypass_mode": "always"})
        self.assertIn("a: rules of its branches", run(github)[1])

    def test_a_new_repository_must_be_listed(self):
        github = FakeGitHub("a", "new")
        run(github, "--apply")
        code, said = run(github)
        self.assertEqual(1, code)
        self.assertIn("new: not in repositories.json", said)

    def test_it_never_changes_who_sees_a_repository(self):
        github = FakeGitHub("a", private=True)
        self.assertEqual(1, run(github, "--apply")[0])
        self.assertTrue(github.kept["repos/o/a"]["private"])

    def test_one_approval_and_every_check_and_one_person_who_may_bypass(self):
        rules = settings.ruleset(["~DEFAULT_BRANCH"], ["Tests"], 7)
        by_type = {rule["type"]: rule.get("parameters") for rule in rules["rules"]}
        self.assertEqual(1, by_type["pull_request"]["required_approving_review_count"])
        self.assertEqual(["Tests"], [check["context"] for check in by_type["required_status_checks"]["required_status_checks"]])
        self.assertEqual([7], [actor["actor_id"] for actor in rules["bypass_actors"]])

    def test_every_check_asked_of_this_repository_is_a_job_of_it(self):
        root = pathlib.Path(__file__).parents[2]
        workflows = "".join(path.read_text(encoding="utf-8") for path in (root / ".github/workflows").glob("*.yml"))
        checks = json.loads((root / "tools/github/repositories.json").read_text(encoding="utf-8"))["repositories"]["cobogos"]["checks"]
        for name in checks:
            self.assertIn(name.split(" (")[0], workflows)


if __name__ == "__main__":
    unittest.main()
