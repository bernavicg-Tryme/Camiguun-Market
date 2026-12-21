#!/usr/bin/env bash
# Check app/google-services.json before a build or a Play upload.
# Run from the project folder:  bash scripts/check-firebase-config.sh
set -u
cd "$(dirname "$0")/.." || exit 1

F="app/google-services.json"
fail=0

if [ ! -f "$F" ]; then
  echo "FAIL: $F is missing."
  echo "      Follow ../firebase-config-steps.md, then run this check again."
  exit 1
fi

if grep -Eq '"package_name"[[:space:]]*:[[:space:]]*"ph\.camiguin\.market"' "$F" \
   && ! grep -Eq 'REPLACE_WITH_YOUR_KEY|"project_number"[[:space:]]*:[[:space:]]*"0+"|camiguin-market-example|"project_number"[[:space:]]*:[[:space:]]*"000000000000"' "$F"; then
  echo "OK: $F looks like a real Firebase config for ph.camiguin.market."
else
  echo "FAIL: $F is a template, has placeholders, or has the wrong package name."
  echo "      Download google-services.json again for package ph.camiguin.market."
  fail=1
fi

if command -v python3 >/dev/null 2>&1; then
  python3 - <<'EOF'
import json
try:
    d = json.load(open("app/google-services.json"))
    info = d.get("project_info", {})
    app = d.get("client", [{}])[0]
    print("project_id    :", info.get("project_id"))
    print("project_number:", info.get("project_number"))
    print("package_name  :", app.get("client_info", {}).get("android_client_info", {}).get("package_name"))
    keys = app.get("api_key", [])
    print("api_key       :", "present" if keys and keys[0].get("current_key") else "MISSING")
except Exception as e:
    print("FAIL: cannot read JSON:", e)
    raise SystemExit(1)
EOF
  [ $? -eq 0 ] || fail=1
else
  echo "python3 not found; skipped the JSON field print."
fi

echo "Reminder: rebuild after adding or changing this file:  ./gradlew bundleRelease"
exit $fail
