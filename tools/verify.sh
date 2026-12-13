#!/usr/bin/env bash
#
# Runs the checks of the CI workflow .github/workflows/build.yml on a local checkout.
#
# Usage: tools/verify.sh [--only STEP[,STEP]] [--skip STEP[,STEP]]
#
# Steps in this order:
#   java-checkstyle   ./gradlew checkstyleAll
#   java-build        ./gradlew build (compiles every bundle and runs the JUnit tests)
#   java-resolve      ./gradlew resolve, then EdgeApp.bndrun and BackendApp.bndrun must be unchanged
#   ui-lint           npm run lint (ESLint and the i18n check)
#   ui-build          ng build -c "openems,openems-edge-prod,prod"
#   ui-test           Karma tests in ChromeHeadlessCI
#
# Needs a JDK in JAVA_HOME or on the PATH, Node.js with npm, and Chrome for ui-test. Set CHROME_BIN when
# Chrome is not found on its default path. The UI steps run "npm ci" first when ui/node_modules is missing.
#
# Code coverage reports and their upload are left out because they check nothing.
#
# Exit code 0 when every step that ran passed, 1 when a step failed, 2 when a tool is missing or an option
# is wrong.

set -uo pipefail

ROOT=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." &>/dev/null && pwd)
UI="$ROOT/ui"
STEPS=(java-checkstyle java-build java-resolve ui-lint ui-build ui-test)
BNDRUNS=(io.openems.edge.application/EdgeApp.bndrun io.openems.backend.application/BackendApp.bndrun)

only=()
skip=()
declare -A result
declare -A note

usage() {
	sed -n '3,/^$/{s/^# \{0,1\}//;p}' "${BASH_SOURCE[0]}"
}

split() {
	local IFS=,
	read -r -a parts <<<"$1"
	printf '%s\n' "${parts[@]}"
}

while [ $# -gt 0 ]; do
	case "$1" in
		--only) mapfile -t only < <(split "${2:-}"); shift 2 ;;
		--skip) mapfile -t skip < <(split "${2:-}"); shift 2 ;;
		-h|--help) usage; exit 0 ;;
		*) echo "Unknown option: $1" >&2; usage >&2; exit 2 ;;
	esac
done

for step in "${only[@]}" "${skip[@]}"; do
	if [[ ! " ${STEPS[*]} " =~ " $step " ]]; then
		echo "Unknown step: $step. Known steps: ${STEPS[*]}" >&2
		exit 2
	fi
done

selected() {
	local step=$1
	if [ ${#only[@]} -gt 0 ] && [[ ! " ${only[*]} " =~ " $step " ]]; then
		return 1
	fi
	[[ ! " ${skip[*]} " =~ " $step " ]]
}

gradle() {
	(cd "$ROOT" && ./gradlew "$@" --console=plain --warn)
}

find_chrome() {
	if [ -n "${CHROME_BIN:-}" ] && [ -x "$CHROME_BIN" ]; then
		echo "$CHROME_BIN"
		return
	fi
	local candidate
	for candidate in \
		/usr/bin/google-chrome-stable /usr/bin/google-chrome /usr/bin/chromium /usr/bin/chromium-browser \
		"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" \
		"${PROGRAMFILES:-/c/Program Files}/Google/Chrome/Application/chrome.exe" \
		"${LOCALAPPDATA:-}/Google/Chrome/Application/chrome.exe"; do
		if [ -x "$candidate" ]; then
			echo "$candidate"
			return
		fi
	done
}

# Prints a reason and succeeds when a tool that the step needs is missing.
missing_tool() {
	case "$1" in
		java-*)
			if [ -z "${JAVA_HOME:-}" ] && ! command -v java >/dev/null; then
				echo "no JDK in JAVA_HOME or on the PATH"
				return 0
			fi
			;;
		ui-*)
			if ! command -v npm >/dev/null; then
				echo "npm not found"
				return 0
			fi
			if [ "$1" = ui-test ] && [ -z "$(find_chrome)" ]; then
				echo "Chrome not found, set CHROME_BIN"
				return 0
			fi
			;;
	esac
	return 1
}

# Installs the UI dependencies once. A failed install leaves the UI steps not run instead of failed.
ui_state=unknown
prepare_ui() {
	if [ $ui_state = unknown ]; then
		ui_state=ready
		if [ ! -d "$UI/node_modules/.bin" ]; then
			(cd "$UI" && npm ci --no-audit --no-fund) || ui_state=broken
		fi
	fi
	[ $ui_state = ready ]
}

java_resolve() {
	local before after
	before=$(cd "$ROOT" && cat "${BNDRUNS[@]}" | git hash-object --stdin)
	gradle resolve || return 1
	after=$(cd "$ROOT" && cat "${BNDRUNS[@]}" | git hash-object --stdin)
	if [ "$before" != "$after" ]; then
		echo "resolve changed ${BNDRUNS[*]}. Commit the resolved files." >&2
		return 1
	fi
}

run_step() {
	case "$1" in
		java-checkstyle) gradle checkstyleAll ;;
		java-build) gradle build ;;
		java-resolve) java_resolve ;;
		ui-lint) (cd "$UI" && npm run lint) ;;
		ui-build) (cd "$UI" && node_modules/.bin/ng build -c "openems,openems-edge-prod,prod") ;;
		ui-test) (cd "$UI" && CHROME_BIN=$(find_chrome) npm run test -- --no-watch --no-progress --browsers=ChromeHeadlessCI) ;;
	esac
}

for step in "${STEPS[@]}"; do
	if ! selected "$step"; then
		result[$step]="not run"
		note[$step]="skipped"
		continue
	fi
	echo
	echo "=== $step"
	if reason=$(missing_tool "$step"); then
		result[$step]="not run"
		note[$step]="$reason"
		echo "Not run: $reason"
		continue
	fi
	if [[ $step == ui-* ]] && ! prepare_ui; then
		result[$step]="not run"
		note[$step]="npm ci failed"
		echo "Not run: npm ci failed"
		continue
	fi
	start=$SECONDS
	if run_step "$step"; then
		result[$step]="passed"
	else
		result[$step]="failed"
	fi
	note[$step]="$((SECONDS - start)) s"
	echo "$step ${result[$step]} after ${note[$step]}"
done

echo
echo "=== Summary"
failed=0
missing=0
for step in "${STEPS[@]}"; do
	printf '%-16s %-8s %s\n' "$step" "${result[$step]}" "${note[$step]}"
	case "${result[$step]}" in
		failed) failed=1 ;;
		"not run") [ "${note[$step]}" != skipped ] && missing=1 ;;
	esac
done

if [ $failed -ne 0 ]; then
	exit 1
elif [ $missing -ne 0 ]; then
	exit 2
fi
exit 0
