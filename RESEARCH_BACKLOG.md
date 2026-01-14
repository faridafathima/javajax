# RESEARCH_BACKLOG.md

Research backlog and templates
==============================

Purpose
-------
This file captures short, actionable research tasks (cards) for open questions that require experiments or prototypes. Each card should be small, have clear acceptance criteria, and produce a reproducible artifact or test.

Card template
-------------
- Title: short
- ID: auto-increment or prefixed (e.g., R-001)
- Owner: @github-handle
- Priority: P0/P1/P2
- Summary: 1-2 lines
- Background: why this matters
- Hypothesis or question
- Small experiment plan (steps)
- Acceptance criteria: what success looks like (tests/prototypes)
- Artifacts: expected outputs (logs, small programs, benchmarks)

Initial cards
-------------

- Title: OpenXLA zero-copy feasibility per vendor
  - ID: R-001
  - Owner: @tbd
  - Priority: P0
  - Summary: Determine whether OpenXLA and vendor backends support zero-copy host↔device buffer sharing and what restrictions exist per vendor (NVIDIA, AMD, Intel).
  - Experiment plan: small C/FFI demo per vendor to map buffer semantics; automated test to validate data correctness and measure copy counts.
  - Acceptance: pass/fail per vendor with a short report and code sample.

- Title: JDK 26 preview gaps for AI (Panama/Vector API)
  - ID: R-002
  - Owner: @tbd
  - Priority: P0
  - Summary: Enumerate missing features or API instabilities in JDK 26 that block intended designs (Foreign Memory API, Vector API, caller-managed values, test features).
  - Experiment plan: small prototypes demonstrating required patterns and capture JVM flags and behavior.
  - Acceptance: list of gaps, recommended workarounds, and CI flags.

- Title: OpenXLA ABI & minimal native-shim design
  - ID: R-003
  - Owner: @tbd
  - Priority: P0
  - Summary: Design a minimal, stable C shim interface that shields Java code from OpenXLA ABI churn.
  - Experiment: implement a minimal shim that exports device enumeration and small HLO compile/execute; test across Linux/macOS.
  - Acceptance: shim + tests and packaging notes.

- Title: SIMD/Vector API strategy for CPU backend
  - ID: R-004
  - Owner: @tbd
  - Priority: P1
  - Summary: Evaluate Vector API patterns for high-performance NDArray ops and design a fallback strategy for non-supporting JVMs.
  - Experiment: microbench matmul using Vector API vs scalar loops; measure throughput and correctness.
  - Acceptance: benchmark results and recommended code patterns.

How to add cards
----------------
1. Copy the card template and create a new entry.
2. Assign an owner and priority.
3. Keep cards small (1-2 day prototypes where possible).

---
Created: January 13, 2026
