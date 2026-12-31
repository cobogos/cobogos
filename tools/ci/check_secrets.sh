#!/bin/bash
# Looks for passwords, keys, and tokens in every commit of the repository, with Gitleaks,
# pinned by checksum. First it checks that Gitleaks still finds a key planted for it.
#
#   tools/ci/check_secrets.sh
set -euo pipefail
VERSION=8.30.1
CHECKSUM=551f6fc83ea457d62a0d98237cbad105af8d557003051f41f3e7ca7b3f2470eb
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

curl -sSfL --retry 3 -o "$WORK/gitleaks.tar.gz" \
  "https://github.com/gitleaks/gitleaks/releases/download/v$VERSION/gitleaks_${VERSION}_linux_x64.tar.gz"
echo "$CHECKSUM  $WORK/gitleaks.tar.gz" | sha256sum --check --quiet
tar -xzf "$WORK/gitleaks.tar.gz" -C "$WORK" gitleaks

mkdir "$WORK/planted"
python3 -c 'import random, string
print("aws_key = \"AKIA" + "".join(random.choices(string.ascii_uppercase + "234567", k=16)) + "\"")' > "$WORK/planted/config.py"
if "$WORK/gitleaks" dir --no-banner --log-level error --redact "$WORK/planted" >/dev/null; then
  echo "Gitleaks did not find the planted key: the scan cannot be trusted"; exit 1
fi

"$WORK/gitleaks" git --no-banner --redact --verbose "$ROOT"
