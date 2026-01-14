# DEPENDENCY_POLICY.md

Dependency policy for javajax
============================

Goal
----
Keep the runtime lightweight, auditable, and portable. Prefer standard JDK features and minimal native shims. External dependencies are allowed only when they provide substantial value and meet license and security requirements.

Allowed license types
---------------------
- Apache-2.0: preferred
- MIT/BSD: acceptable with documented justification
- LGPL: allowed only for isolated native tools that are packaged separately and not bundled in core runtime
- Avoid GPL/AGPL in core artifacts

Rules for adding a dependency
----------------------------
1. Minimality: Try to implement the needed functionality using the JDK or a tiny self-contained module.
2. Security & maintenance: Only add actively maintained libraries; check last release date and issue responsiveness.
3. License check: Confirm compatibility with Apache-2.0 and ensure no transitive deps introduce incompatible licenses.
4. Vetting: Create a short research card describing the need, alternatives, and acceptance criteria; add to `RESEARCH_BACKLOG.md` if non-trivial.
5. Ownership: Assign an owner for the dependency who will periodically review updates and vulnerabilities.

Native dependencies
-------------------
- Native components (OpenXLA runtime, vendor drivers) are allowed but must be clearly separated from Java artifacts and packaged per-OS.
- The `native-shim` should be as small as possible and only provide ABI-stable, well-documented entry points.

Examples of permitted small dependencies
--------------------------------------
- Logging: SLF4J API only (no heavy logging frameworks in core modules)
- Test helpers: small testing libraries for fuzzing or property-based testing (with approval)

Dependency lifecycle
--------------------
- Pin major native dependency versions in `SPECC.md` and provide an upgrade policy.
- For each dependency added, add a note in `DEPENDENCY_POLICY.md` with the justification and owner.

Automated checks
----------------
- CI must run dependency vulnerability scans and fail builds on critical issues.

Process to add a dependency (summary)
------------------------------------
1. Open a research card describing the need and alternatives.
2. Get approval from maintainers/owners.
3. Add the dependency to a feature branch, run CI and security scans.
4. Merge and add the dependency note to this document.

---
Created: January 13, 2026
