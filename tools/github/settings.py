#!/usr/bin/env python3
"""Compares the settings of every repository on GitHub with repositories.json, and applies them.

    python3 tools/github/settings.py            says what differs, and changes nothing
    python3 tools/github/settings.py --apply    makes GitHub follow the file

It needs the GitHub CLI, signed in as an administrator of the organization.
"""
import concurrent.futures
import json
import pathlib
import subprocess
import sys

HERE = pathlib.Path(__file__).parent
# The app each check comes from, so that another app cannot report one under the same name.
GITHUB_ACTIONS = 15368
APPS = {"CodeQL": 57789}  # It fails when the analysis finds a problem. The "Analyze" ones fail only when it does not run.

MERGING = {
    "delete_branch_on_merge": True,
    # A merge commit breaks the line of the history, and a squash loses the commits.
    "allow_merge_commit": False,
    "allow_squash_merge": False,
    "allow_rebase_merge": True,
}
SECURITY = {"secret_scanning": {"status": "enabled"}, "secret_scanning_push_protection": {"status": "enabled"}}


class GitHub:
    def call(self, path, method="GET", body=None):
        """The answer, None for an empty one, or False where GitHub says there is no such thing."""
        command = ["gh", "api", "-X", method, path] + (["--input", "-"] if body is not None else [])
        done = subprocess.run(command, input=None if body is None else json.dumps(body), capture_output=True, text=True)
        if done.returncode:
            if "HTTP 404" in done.stderr:
                return False
            raise SystemExit(f"{method} {path}: {done.stderr.strip()} {done.stdout.strip()}")
        return json.loads(done.stdout) if done.stdout.strip() else None


def ruleset(branches, checks, bypass):
    rules = [
        {"type": "deletion"},
        {"type": "non_fast_forward"},
        {"type": "required_linear_history"},
        {"type": "pull_request", "parameters": {
            "required_approving_review_count": 1,
            "dismiss_stale_reviews_on_push": True,
            "require_code_owner_review": False,
            "require_last_push_approval": True,
            "required_review_thread_resolution": True,
            "allowed_merge_methods": ["rebase"],
        }},
    ]
    if checks:
        rules.append({"type": "required_status_checks", "parameters": {
            "strict_required_status_checks_policy": True,
            "do_not_enforce_on_create": False,
            "required_status_checks": [{"context": name, "integration_id": APPS.get(name, GITHUB_ACTIONS)} for name in checks],
        }})
    return {
        "name": "main",
        "target": "branch",
        "enforcement": "active",
        "bypass_actors": [{"actor_id": bypass, "actor_type": "User", "bypass_mode": "always"}],
        "conditions": {"ref_name": {"include": branches, "exclude": []}},
        "rules": rules,
    }


def differs(wanted, found):
    """Whether something wanted is not so. What GitHub adds of its own does not count, and the order of a list does not either."""
    if isinstance(wanted, dict):
        return not isinstance(found, dict) or any(differs(value, found.get(key)) for key, value in wanted.items())
    if isinstance(wanted, list):
        return not isinstance(found, list) or len(wanted) != len(found) or any(all(differs(one, other) for other in found) for one in wanted)
    return wanted != found


def changes(github, config):
    """Each difference, as what it is and the call that settles it: (text, method, path, body)."""
    organization = config["organization"]
    bypass = github.call(f"users/{config['bypass']}")["id"]
    listed = config["repositories"]
    there = {repository["name"] for repository in github.call(f"orgs/{organization}/repos?per_page=100")}
    for name in sorted(there - set(listed)):
        yield f"{name}: not in repositories.json", None, None, None
    with concurrent.futures.ThreadPoolExecutor() as pool:
        for found in pool.map(lambda one: list(changes_of(github, organization, bypass, *one)), listed.items()):
            yield from found


def changes_of(github, organization, bypass, name, wanted):
    path = f"repos/{organization}/{name}"
    found = github.call(path)
    if not found:
        yield f"{name}: not on GitHub", None, None, None
        return
    if differs(MERGING, found):
        yield f"{name}: merging, and branches deleted after it", "PATCH", path, MERGING
    if found["private"] != wanted.get("private", False):
        yield f"{name}: is {'private' if found['private'] else 'public'}. Change it by hand, it cannot be undone", None, None, None
    token = {"default_workflow_permissions": "read", "can_approve_pull_request_reviews": False}
    if differs(token, github.call(f"{path}/actions/permissions/workflow")):
        yield f"{name}: workflows only read", "PUT", f"{path}/actions/permissions/workflow", token
    pinned = {"enabled": True, "allowed_actions": "all", "sha_pinning_required": True}
    if differs(pinned, github.call(f"{path}/actions/permissions")):
        yield f"{name}: actions pinned to a commit", "PUT", f"{path}/actions/permissions", pinned
    # What a fork depends on is for its upstream to change.
    if not wanted.get("fork") and github.call(f"{path}/vulnerability-alerts") is False:
        yield f"{name}: alerts of vulnerable dependencies", "PUT", f"{path}/vulnerability-alerts", None
    if not wanted.get("fork") and differs({"enabled": True}, github.call(f"{path}/automated-security-fixes") or {}):
        yield f"{name}: pull requests that fix them", "PUT", f"{path}/automated-security-fixes", None
    # The free plan gives the rest to public repositories only.
    if found["private"]:
        return
    if differs(SECURITY, found.get("security_and_analysis")):
        yield f"{name}: secrets found, and refused on a push", "PATCH", path, {"security_and_analysis": SECURITY}
    if differs({"enabled": True}, github.call(f"{path}/private-vulnerability-reporting")):
        yield f"{name}: vulnerabilities reported in private", "PUT", f"{path}/private-vulnerability-reporting", None
    outside = {"approval_policy": "all_external_contributors"}
    if differs(outside, github.call(f"{path}/actions/permissions/fork-pr-contributor-approval")):
        yield f"{name}: workflows from outside wait for a yes", "PUT", f"{path}/actions/permissions/fork-pr-contributor-approval", outside
    rules = ruleset(wanted["branches"], wanted["checks"], bypass)
    same = [one["id"] for one in github.call(f"{path}/rulesets?includes_parents=false") if one["name"] == rules["name"]]
    if not same:
        yield f"{name}: rules of its branches", "POST", f"{path}/rulesets", rules
    elif differs(rules, github.call(f"{path}/rulesets/{same[0]}")):
        yield f"{name}: rules of its branches", "PUT", f"{path}/rulesets/{same[0]}", rules


def main(arguments, github, config):
    left = 0
    for text, method, path, body in changes(github, config):
        if method and "--apply" in arguments:
            github.call(path, method, body)
            print(f"applied  {text}")
        else:
            left += 1
            print(f"differs  {text}")
    print(f"{len(config['repositories'])} repositories, {left} differences")
    return 1 if left else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:], GitHub(), json.loads((HERE / "repositories.json").read_text(encoding="utf-8"))))
