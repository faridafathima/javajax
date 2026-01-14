# javajax

Lightweight JVM-first AI research stack (prototype). This repo contains initial skeleton modules and tests.

Running tests locally
---------------------
The project expects Java 26 preview features for the Foreign Function & Memory API. To run tests locally you should:

1. Install a suitable JDK (JDK 26 preview) and Gradle (or generate the Gradle wrapper locally).
2. Run the helper script to run tests locally. It will prefer `./gradlew`, fall back to `gradle`, and try common installers (SDKMAN/Homebrew) if needed:

```bash
./scripts/run-tests-local.sh
```

If you prefer to add the Gradle wrapper to the repo yourself (recommended for consistent builds), run:

```bash
gradle wrapper
git add gradlew gradlew.bat gradle/wrapper/gradle-wrapper.jar gradle/wrapper/gradle-wrapper.properties
git commit -m "Add Gradle wrapper"
```

CI
--
A GitHub Actions workflow is included at `.github/workflows/ci.yml` which runs `gradle test` on push/PR. The workflow uses Java 21 as a fallback for CI; for JDK 26 preview features you may need to run tests locally or configure self-hosted runners with JDK 26.
