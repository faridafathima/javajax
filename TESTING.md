# TESTING.md

Testing-first guidelines for javajax
==================================

Purpose
-------
This document defines the project's testing philosophy, minimal test templates, CI patterns, and run guidance so testing is treated as a first-class requirement for every contribution.

Principles
----------
- Testing-first: New features, research experiments, and bugs should preferably be developed with tests first (TDD).
- Determinism: Tests must be deterministic by default. Use seeded RNGs and fixed dataset splits in tests.
- Layered testing: Unit tests → Module integration tests → Backend/hardware tests → End-to-end experiment tests.
- Fast CI: Provide simulated/backends to run most tests quickly in PRs. Reserve heavy GPU-backed runs for nightly or gated CI.
- Zero-copy verification: Include tests that exercise the zero-copy memory model where applicable; provide fallbacks for platforms where zero-copy is not possible.

Test types and conventions
-------------------------
- Unit tests
  - Fast (<100ms) tests that exercise single classes/functions.
  - Use JUnit 5.
  - Mock native/backends where appropriate.

- Module integration tests
  - Test interactions between modules (e.g., NDArray + ops, hlo + lowering pipeline).
  - Should run in <5s for common cases using simulated backends.

- Backend/Hardware tests
  - Tests that validate real hardware behavior (OpenXLA on GPU) and zero-copy paths.
  - Run in gated CI or nightly jobs.

- End-to-end experiment tests
  - Reproducible training runs or paper reproductions with deterministic assertions.
  - Typically long-running; run on-demand or as scheduled CI.

RNG and determinism
--------------------
- All tests that depend on randomness must accept an explicit RNG seed. Default seeds are allowed for local convenience, but CI must set explicit seeds.
- Document which tests are allowed to be non-deterministic (rare) and why.

Simulated and mock backends
---------------------------
- Provide an in-process simulated backend that mirrors OpenXLA semantics for functional correctness tests. This allows fast and deterministic PR checks.
- Provide mock device drivers (memory allocator mocks) for unit tests to exercise memory ownership and zero-copy logic.

CI pattern (recommended)
------------------------
- PR workflow
  - Run fast unit tests and module integration tests using simulated backends.
  - Static analysis and dependency checks.

- Nightly / Gated
  - Run hardware-in-the-loop tests (GPU-backed) that execute representative HLO lowers and small training jobs.
  - Run performance microbenchmarks to detect regressions.

- Release pipeline
  - Include sanity hardware tests and packaging checks (native-shim loaded correctly on target OS matrix).

Test templates (example)
------------------------

Unit test skeleton (JUnit 5)

```java
@Test
void addOperationProducesCorrectResult() {
    long seed = 12345L;
    NDArray a = NDArray.of(new int[]{2,2}, DType.FLOAT32, seedData(seed));
    NDArray b = NDArray.of(new int[]{2,2}, DType.FLOAT32, seedData(seed+1));
    NDArray r = Ops.add(a,b);
    assertEquals(expected, r.toArray());
}
```

Hardware-in-loop test (CI job config snippet)

```yaml
# job: hardware-tests
# runs-on: [self-hosted-gpu]
# steps: checkout, build, run gradle :tests:hardwareTest -Pbackend=openxla -Djvm.preview.flags
```

Flakiness and flaky test policy
-------------------------------
- Tag flaky tests with `@Flaky` and track them in `TESTING.md` with an owner and plan to fix.
- CI should allow a limited number of retries for flaky hardware tests, but persistent flakiness must be fixed.

Test data and dataset checksums
------------------------------
- Keep small synthetic test datasets in-repo under `tests/data/`.
- Larger datasets used for E2E experiments should be referenced by URL and checksum and downloaded on-demand in CI.

Debugging and developer tooling
------------------------------
- Provide `--dump-hlo` test flag to dump HLO IR for failing tests.
- Provide `--replay-seed` to replay failing E2E runs deterministically.

How to add tests
----------------
1. Add unit tests next to new classes in the module's `src/test/java`.
2. Add module-level integration tests in `src/integrationTest/java` if interactions cross module boundaries.
3. Mark hardware-dependent tests with an annotation and add them to the `hardwareTest` Gradle task.

---
Created: January 13, 2026
