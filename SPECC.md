## javajax — SPECC

Project vision
----------------
- All-in-one JVM AI stack: data loading, model definition, training, testing, and automated experiment validation — no Python middle layer.
- Near-native GPU execution using OpenXLA via Project Panama and JDK 26 preview features.
- Zero-copy memory model where possible: host↔device buffer sharing using the Foreign Memory API.
- BabyLyon-style HLO + value-object model for representing computations (HLO as first-class Java objects).
- Low/near-zero external dependencies and a permissive, compatible license (prefer Apache-2.0).

Hard constraints
----------------
- Target Java: JDK 26 (preview features may be required). CI must run with the necessary JVM flags.
- No TensorFlow as a middle layer — call OpenXLA runtime directly.
- Prefer zero-copy semantics and small native shim to limit complexity.
- Minimal dependencies; explicit dependency policy will be provided in `DEPENDENCY_POLICY.md`.

High-level goals
----------------
- Provide a white-box `NDArray`/`Tensor` interface with explicit memory backing and introspection.
- Autodiff/tracing system that lowers to HLO (BabyLyon model) and executes via OpenXLA.
- A Netty-like low-latency runtime to schedule and dispatch HLO to devices.
- Developer tooling for HLO inspection, tensor dumps, deterministic experiments, and reproducible tests for research papers.

Testing-first principles
------------------------
- Treat testing as a first-class requirement: every module and feature must include unit tests, module-level integration tests, and hardware/simulation tests where applicable.
- Tests must be deterministic by default: enforce reproducible RNG seeding, deterministic dataset shuffling, and CI checks to guard against flakiness.
- Test-driven development (TDD) is the preferred workflow for new features, research experiments, and paper reproductions.
- Provide mock/simulated backends and a fast simulated execution path so tests and experiments can run quickly in CI without GPUs.

Non-functional constraints (emphasized)
-------------------------------------
- Zero-copy memory model is required where feasible; designs and prototypes must demonstrate zero-copy host↔device buffer sharing.
- Very low external dependencies: prefer standard JDK features and small, well-vetted native shims. Add external libraries only when justified and approved per `DEPENDENCY_POLICY.md`.
- OpenXLA-driven execution: do not use TensorFlow as an intermediary layer; call OpenXLA runtime directly through Panama/native-shim.
- Test-driven research: treat each paper-reproduction as a test case with deterministic inputs, checkpoints, and automated assertions.

Module layout (proposed)
------------------------
- `core` — primitives, utilities, runtime core types
- `hlo` — HLO program/value-object model (BabyLyon-inspired)
- `value` — value objects and serialization
- `runtime` — scheduler, event loops, device pipelines (Netty-like)
- `openxla-interop` — Panama bindings and Java-facing API for OpenXLA
- `native-shim` — tiny C/C++ shim if needed to stabilize ABI
- `data` — dataset, prefetching, IO connectors
- `nn` — neural network module system (Flax-like APIs)
- `optim` — optimizer primitives (Optax-like)
- `experiments` — experiment runner, reproducibility harness
- `examples` — runnable examples and demos
- `tests` — unit/integration tests and experiment tests

Top-level timeline (MVP path)
-----------------------------
- Phase 0 (1 week): Confirm vision, write `VISION.md`/`SPECC.md`, confirm target hardware and licenses.
- Phase 1 (1–2 weeks): Gradle multi-module skeleton, JDK 26 preview flags in Gradle, CI skeleton.
- Phase 2 (2–3 weeks): Prototype HLO/value-object model and NDArray white-box API.
- Phase 3 (2–4 weeks): Zero-copy buffer demo and Panama→OpenXLA native interop prototype (no TF).
- Phase 4 (3–6 weeks): Autodiff/tracing lowering to HLO, basic ops lowering and dispatch.
- Phase 5 (ongoing): NN module, optimizers, data pipelines, benchmarks, docs, and research automation.

Acceptance criteria (MVP)
-------------------------
- Gradle project builds with JDK 26 preview flags and runs unit tests.
- Java program demonstrates calling OpenXLA runtime (device query or small HLO) via Panama/native-shim, without TensorFlow.
- NDArray API that can represent device-backed tensors with zero-copy semantics in a demo.
- Autodiff/tracing prototype that can lower a small compute graph to HLO and execute it via the interop.

Immediate next actions
----------------------
1. Create the Gradle JDK 26 multi-module skeleton and CI skeleton (recommended first step).
2. Prototype HLO/value-object model in Java and add tests.
3. Prototype zero-copy buffer demo using the Foreign Memory API.

Project todo (authoritative copy)
--------------------------------
- [ ] Confirm vision & constraints — `VISION.md`, scoped MVP list.
- [ ] Survey BabyLyon & HLO/value-objects approach — technical note and mapping strategy.
- [ ] Evaluate JDK 26 features & FFI options — JVM flags and CI config.
- [ ] Zero-copy memory & ownership model — API contract and examples.
- [ ] Define minimal-dependency policy & license plan — `DEPENDENCY_POLICY.md`.
- [ ] Repo skeleton for JDK 26 Gradle project — modules and docs skeletons.
- [ ] Design the runtime & scheduler (Netty-like) — architecture doc and API sketch.
- [ ] Prototype HLO/value-object Java model (BabyLyon) — serialization and inspection.
- [ ] Prototype zero-copy buffer demo — Foreign Memory API demonstrator.
- [ ] Panama→OpenXLA native interop (no TF) — native shim and Java bindings.
- [ ] NDArray / Tensor API (white-box) — explicit memory, device info, introspection.
- [ ] Auto-diff & tracing that lowers to HLO — JAX-style tracer and lowering.
- [ ] Core ops lowering & near-native dispatch — matmul, conv, reductions.
- [ ] Neural network module system (Flax-like) — module, init/apply semantics.
- [ ] Optax-like optimizer primitives — SGD, Adam, LR schedules.
- [ ] Data loading & prefetching (zero-copy where possible) — streaming, sharding.
- [ ] Training harness + test-driven experiments — declarative specs and deterministic runs.
- [ ] CI, native build matrix, and JDK 26 preview test support — GitHub Actions.
- [ ] Performance testing & profiling tools — micro + E2E benchmarks.
- [ ] Packaging & distribution strategy (minimal artifacts) — native binaries per platform.
- [ ] Developer tools & HLO inspector — HLO visualizer and tensor dump CLI.
- [ ] Security, supply-chain & dependency scanning — vulnerability scanning.
- [ ] Documentation, examples, and migration guides — JAX/Flax migration guide.
- [ ] Community, governance & contribution model — `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`.
- [ ] Long-term research automation & reproducibility farm — prototype for one paper class.

Notes
-----
- This SPECC is intentionally high-level — each todo will expand to a technical spec and an associated issue/MR when development begins.
- JDK 26 preview features may require CI runners to install or use preview JDK builds; we'll include explicit JVM flags in Gradle wrapper configuration.

---
Created: January 13, 2026
