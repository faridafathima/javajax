# javajax

Lightweight JVM-first AI research stack (prototype). This repo contains initial skeleton modules and tests.

Running tests locally
---------------------
The project expects Java 26 preview features for the Foreign Function & Memory API. To run tests locally you should:

1. Install a suitable JDK (JDK 26 preview) and Gradle (or generate the Gradle wrapper locally).
2. (Optional) Generate the Gradle wrapper locally so CI and other contributors can run `./gradlew`:

```bash
gradle wrapper
./gradlew test
```

CI
--
A GitHub Actions workflow is included at `.github/workflows/ci.yml` which runs `gradle test` on push/PR. The workflow uses Java 21 as a fallback for CI; for JDK 26 preview features you may need to run tests locally or configure self-hosted runners with JDK 26.
