# Research Backlog

Open research questions and experiment cards for JavaJax.

## Overview

This file tracks small, actionable research tasks that require experiments or prototypes. Each card is sized for 1–2 day experiments and produces reproducible artifacts.

---

## Active Research Cards

### R-001: OpenXLA Zero-Copy Feasibility per Vendor

**Priority:** P0 (Blocks core design)

**Summary:** Determine whether OpenXLA and vendor backends (NVIDIA, AMD, Intel) support zero-copy host↔device buffer sharing.

**Background:** Our design assumes Arena-backed MemorySegments can be passed directly to OpenXLA without copying. This needs validation per vendor.

**Experiment Plan:**
1. Write small C/FFI demo for each vendor backend
2. Map buffer semantics and lifetime requirements
3. Measure actual copy counts in flight
4. Document restrictions per vendor

**Success Criteria:**
- Pass/fail per vendor with short report
- Code sample showing zero-copy for NVIDIA (minimum)
- Known limitations documented

**Owner:** TBD

---

### R-002: JDK 26 Preview Gaps for AI

**Priority:** P0 (Affects stability)

**Summary:** Enumerate missing features or API instabilities in JDK 26 that might block our intended designs.

**Background:** We rely on Foreign Memory API, Vector API, and other preview features. Need to identify gaps early.

**Areas to Investigate:**
- Foreign Memory API completeness (MemorySegment, Arena, ValueLayout)
- Vector API for SIMD operations
- Caller-managed object values
- JDK 26 specific test features

**Experiment Plan:**
1. Try each API pattern required by JavaJax
2. Document required JVM flags and behavior
3. Note any unstable or changed APIs between preview releases

**Success Criteria:**
- List of gaps with workarounds
- Recommended JVM flags for CI/dev
- Timeline for stabilization

**Owner:** TBD

---

### R-003: OpenXLA ABI & Minimal Native Shim Design

**Priority:** P0 (Affects maintainability)

**Summary:** Design minimal, stable C shim interface that shields Java from OpenXLA ABI churn.

**Background:** OpenXLA ABI may change. A thin shim layer will isolate our Java code from version coupling.

**Experiment Plan:**
1. Define minimal C interface (init, device list, compile, execute)
2. Implement shim wrapping OpenXLA C++ API
3. Test compilation across Linux/macOS
4. Document versioning strategy

**Success Criteria:**
- Working shim + tests
- Packaging notes (where shim lives, how to build)
- Example showing ABI stability benefits

**Owner:** TBD

---

### R-004: SIMD/Vector API Strategy for CPU Backend

**Priority:** P1 (Performance enhancement)

**Summary:** Evaluate JDK Vector API patterns for high-performance NDArray ops, plan fallback for non-supporting JVMs.

**Background:** Vector API can provide 10x+ speedup for tensor operations. Need practical patterns and fallbacks.

**Experiment Plan:**
1. Write Vector API matmul implementation
2. Benchmark against scalar loops
3. Measure correctness (bit-for-bit or numerical tolerance)
4. Design fallback path for older JVMs

**Success Criteria:**
- Microbench results (throughput, latency)
- Code patterns recommended
- Fallback strategy documented

**Owner:** TBD

---

### R-005: HLO Lowering & Autodiff Design

**Priority:** P1 (Core feature)

**Summary:** Design HLO lowering strategy and autodiff system that emits HLO IR from traced functions.

**Background:** Need to understand how to map Java operations → HLO, and how to implement gradient computation.

**Experiment Plan:**
1. Study HLO IR format and operations
2. Design small Java→HLO transpiler for basic ops (matmul, add, etc.)
3. Prototype autodiff tracer (JAX-style)
4. Test end-to-end for simple neural network

**Success Criteria:**
- Working transpiler for 5+ ops
- Autodiff producing correct gradients (verified against finite differences)
- Example training loop

**Owner:** TBD

---

## Completed Research

### R-0: JDK 26 Foreign Memory API Feasibility (COMPLETED)

✅ **Status:** DONE (Jan 13, 2026)

**Summary:** Validate that JDK 26 Foreign Memory API can support zero-copy off-heap NativeNDArray.

**Results:**
- Arena-backed MemorySegment proven working
- NativeMemoryTest validates off-heap allocation
- Panama FFI bindings compile and call native code
- Conclusion: **Ready for production design**

See [DEVELOPMENT.md](DEVELOPMENT.md) for setup and examples.

---

## Research Template

Copy this template for new cards:

```markdown
### R-NNN: Title

**Priority:** P0/P1/P2

**Summary:** 1–2 sentence description

**Background:** Why this matters and what it unblocks

**Experiment Plan:**
1. Step 1
2. Step 2
3. Step 3

**Success Criteria:**
- Criterion 1
- Criterion 2
- Criterion 3

**Owner:** TBD
```

---

## How to Add Cards

1. Copy the template above
2. Assign ID (next available R-NNN)
3. Fill in priority, summary, background, plan, criteria
4. Assign owner (or @TBD if unassigned)
5. Submit PR for discussion

---

## How to Work on Cards

1. **Pick a card** – Choose by priority or available time
2. **Set up experiment** – Follow the plan from the card
3. **Execute** – Run the experiment and collect results
4. **Document** – Write up results and update card status
5. **Share artifacts** – Link to code, benchmarks, reports
6. **Update status** – Mark DONE and link to PR/branch

---

## Priority Levels

- **P0 (Blocking)** – Must resolve before proceeding with that architectural component
- **P1 (Important)** – Affects performance, maintainability, or user experience; schedule for next sprint
- **P2 (Nice-to-have)** – Would be good to know; lower priority

---

## Related Documentation

- **[SPECC.md](SPECC.md)** – Technical specification (refers to research outcomes)
- **[DEVELOPMENT.md](DEVELOPMENT.md)** – Development workflow
- **[TESTING.md](TESTING.md)** – Testing strategy

---

**Last Updated:** January 13, 2026
