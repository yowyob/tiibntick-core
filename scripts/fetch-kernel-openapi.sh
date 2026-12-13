#!/usr/bin/env bash
# Refreshes docs/kernel-api/openapi.json from the DEV Kernel (kernel-core-dev.yowyob.com; override with
# KERNEL_URL), then rebuilds docs/kernel-api/{endpoints,schemas}.md from it.
#
# The spec is downloaded to a temporary file, checked, and only then put in place: a slow or failed download (the
# Kernel has taken several minutes at times), an HTML error page or a truncated body never replaces the good
# openapi.json. Before replacing it, the script prints which operations the Kernel added or removed.
#
# Usage: scripts/fetch-kernel-openapi.sh
# Environment:
#   KERNEL_URL            Kernel base URL (default https://kernel-core-dev.yowyob.com/kernel-api)
#   KERNEL_FETCH_TIMEOUT  seconds allowed for one download attempt (default 300)
#   KERNEL_FETCH_TRIES    number of attempts (default 3)
set -euo pipefail

KERNEL_URL="${KERNEL_URL:-https://kernel-core-dev.yowyob.com/kernel-api}"
KERNEL_URL="${KERNEL_URL%/}"
TIMEOUT="${KERNEL_FETCH_TIMEOUT:-300}"
TRIES="${KERNEL_FETCH_TRIES:-3}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DOCS_DIR="$ROOT_DIR/docs/kernel-api"
SPEC="$DOCS_DIR/openapi.json"

TMP="$(mktemp "$DOCS_DIR/.openapi.XXXXXX.json")"
trap 'rm -f "$TMP"' EXIT

# Reads $1 (the downloaded spec) and, when it exists, the spec currently in place ($2).
# Exit 0: usable. Exit 1: not a usable OpenAPI document (the message says why).
check_and_compare() {
  python3 -I - "$1" "$2" <<'PY'
import json, sys

new_path, old_path = sys.argv[1], sys.argv[2]
try:
    new = json.load(open(new_path, encoding="utf-8"))
except Exception as e:
    sys.exit(f"the downloaded body is not JSON ({e})")
if not isinstance(new, dict) or "openapi" not in new or not isinstance(new.get("paths"), dict):
    sys.exit("the downloaded JSON is not an OpenAPI document (no 'openapi' / 'paths')")
METHODS = ("get", "post", "put", "patch", "delete")
ops = lambda d: {(m.upper(), p) for p, v in d["paths"].items() for m in v if m in METHODS}
new_ops = ops(new)
if len(new_ops) < 100:
    sys.exit(f"only {len(new_ops)} operations: the spec looks truncated or filtered")
try:
    old_ops = ops(json.load(open(old_path, encoding="utf-8")))
except Exception:
    old_ops = None
print(f"OpenAPI {new['openapi']}, {len(new_ops)} operations in {len(new['paths'])} paths")
if old_ops is not None:
    added, removed = sorted(new_ops - old_ops), sorted(old_ops - new_ops)
    print(f"since the version in place: {len(added)} added, {len(removed)} removed")
    for label, items in (("+", added), ("-", removed)):
        for m, p in items[:60]:
            print(f"  {label} {m} {p}")
        if len(items) > 60:
            print(f"  {label} ... and {len(items) - 60} more")
auth = [1 for m, p in new_ops if p.startswith("/api/auth/")]
print(f"/api/auth/* operations: {len(auth)} (the Core must expose each of them, "
      "see PlatformAuthControllerCoversKernelAuthTest)")
PY
}

echo "Fetching OpenAPI spec from ${KERNEL_URL}/v3/api-docs (up to ${TRIES} attempts of ${TIMEOUT}s) ..."
# --fail: an HTTP error status is an error, not a body to keep. --retry-all-errors: timeouts and resets are retried too.
curl --silent --show-error --fail \
     --retry "$((TRIES - 1))" --retry-delay 5 --retry-all-errors \
     --max-time "$TIMEOUT" \
     -H "Accept: application/json" \
     -o "$TMP" "${KERNEL_URL}/v3/api-docs"

if ! check_and_compare "$TMP" "$SPEC"; then
  echo "ERROR: the Kernel answered, but not with a usable OpenAPI spec. ${SPEC} was left untouched." >&2
  exit 1
fi

mv -f "$TMP" "$SPEC"
trap - EXIT

echo "Regenerating endpoints.md / schemas.md ..."
KERNEL_OPENAPI_JSON="$SPEC" \
KERNEL_API_DOCS_DIR="$DOCS_DIR" \
python3 -I "$ROOT_DIR/scripts/gen_kernel_api_docs.py"

echo "Done. Review the diff and commit docs/kernel-api/ if it changed."
