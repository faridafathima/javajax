#!/usr/bin/env bash
# helper: run tests locally using gradle wrapper if present, or system gradle, or try sdkman/brew
set -euo pipefail

echo "javajax: run local tests helper"

if [ -x ./gradlew ]; then
  echo "Found ./gradlew — running ./gradlew test"
  ./gradlew test
  exit $?
fi

if command -v gradle >/dev/null 2>&1; then
  echo "Found system 'gradle' — generating wrapper and running tests"
  gradle wrapper
  ./gradlew test
  exit $?
fi

echo "No gradle or gradlew found. Trying SDKMAN or Homebrew to install Gradle..."

if [ -n "${SDKMAN_DIR-}" ] || command -v sdk >/dev/null 2>&1; then
  echo "Installing gradle via sdkman (requires interactive approval)..."
  # try to source sdkman if present
  if [ -s "${SDKMAN_DIR-}/bin/sdkman-init.sh" ]; then
    source "${SDKMAN_DIR}/bin/sdkman-init.sh"
  elif [ -s "$HOME/.sdkman/bin/sdkman-init.sh" ]; then
    source "$HOME/.sdkman/bin/sdkman-init.sh"
  fi
  sdk install gradle || true
  gradle wrapper
  ./gradlew test
  exit $?
fi

if command -v brew >/dev/null 2>&1; then
  echo "Installing gradle via Homebrew (may ask for sudo)..."
  brew install gradle || true
  gradle wrapper
  ./gradlew test
  exit $?
fi

cat <<'EOF'
Could not find gradle or an installer (sdkman/brew). Please install Gradle or generate the wrapper locally:

  # if you have Gradle installed
  gradle wrapper
  ./gradlew test

Or install Gradle via SDKMAN (recommended on macOS/Linux):
  curl -s "https://get.sdkman.io" | bash
  source "$HOME/.sdkman/bin/sdkman-init.sh"
  sdk install gradle
  gradle wrapper
  ./gradlew test

Or install via Homebrew (macOS):
  brew install gradle

EOF

exit 2
