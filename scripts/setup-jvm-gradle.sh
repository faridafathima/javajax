#!/usr/bin/env bash
set -euo pipefail

echo "Setup script: install SDKMAN (if missing) and Gradle."

if [ -n "${SDKMAN_DIR-}" ] || command -v sdk >/dev/null 2>&1; then
  echo "SDKMAN appears installed. Sourcing..."
  if [ -s "${SDKMAN_DIR-}/bin/sdkman-init.sh" ]; then
    source "${SDKMAN_DIR}/bin/sdkman-init.sh"
  elif [ -s "$HOME/.sdkman/bin/sdkman-init.sh" ]; then
    source "$HOME/.sdkman/bin/sdkman-init.sh"
  fi
else
  echo "SDKMAN not found. Installing SDKMAN (requires curl)."
  if ! command -v curl >/dev/null 2>&1; then
    echo "curl not found. Please install curl or manually install JDK/Gradle." >&2
    exit 2
  fi
  curl -s "https://get.sdkman.io" | bash
  # shellcheck disable=SC1090
  source "$HOME/.sdkman/bin/sdkman-init.sh"
fi

echo "Installing latest Gradle via SDKMAN..."
sdk install gradle || echo "Gradle install via SDKMAN returned non-zero (maybe already installed)"

echo
echo "Gradle installed. You can now generate the Gradle wrapper and run tests:" 
echo "  gradle wrapper"
echo "  ./gradlew test"
echo
echo "JDK 26 preview / Foreign Memory API note:" 
echo "  - The project uses java.lang.foreign which is available in JDK 26 preview builds." 
echo "  - SDKMAN may not yet list JDK 26 preview builds. If 'sdk list java' does not show a 26.x candidate," 
echo "    download a JDK 26 preview (Temurin/Liberica/Oracle early access) and set JAVA_HOME." 
echo "  - Example (macOS) to set JAVA_HOME for a local SDK install path:"
echo "      export JAVA_HOME=/Library/Java/JavaVirtualMachines/<jdk-26>.jdk/Contents/Home"
echo
echo "To show SDKMAN java candidates run: sdk list java"
echo "If you want the script to attempt to install a java candidate automatically, re-run with --auto-java and a candidate string, e.g. --auto-java temurin-26"

if [ "${1-}" = "--auto-java" ] && [ -n "${2-}" ]; then
  CANDIDATE="$2"
  echo "Attempting to install Java candidate: $CANDIDATE"
  sdk install java "$CANDIDATE" || { echo "Failed to install $CANDIDATE via sdk"; exit 2; }
  echo "Installed $CANDIDATE. You may need to set it as default: sdk default java $CANDIDATE"
fi

echo "Done."
