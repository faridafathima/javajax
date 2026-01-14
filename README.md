# JavaJax

A lightweight, JVM-first AI research stack built on **JDK 26 preview features** for **zero-copy native interop**.

> **Status:** ✅ Prototype complete. Core NDArray + Panama FFI working and tested.

## Quick Start

```bash
# Check OpenXLA installation
./gradlew checkOpenXLA

# Run all tests
./gradlew test

# Install OpenXLA (OS-aware)
./gradlew installOpenXLA
```

See **[DEVELOPMENT.md](DEVELOPMENT.md)** for full setup guide.

## Key Features

### 1. Zero-Copy Memory (Arena-Backed)

NativeNDArray uses JDK 26 Arena API for off-heap storage:

```java
try (NativeNDArray arr = NativeNDArray.allocate(new int[]{2, 3})) {
    arr.set(0, 42.0f);
    // Data lives off-heap (native memory), not in Java GC heap
    assertTrue(arr.segment().isNative());
}
```

### 2. Direct Native Calls via Panama FFI

Call OpenXLA C functions directly, no JNI wrapper:

```java
if (OpenXLARuntime.isAvailable()) {
    String[] devices = OpenXLARuntime.enumerateDevices();
    // MemorySegment[] results = OpenXLARuntime.execute(program, inputs);
}
```

**See [PANAMA_FFI_GUIDE.md](PANAMA_FFI_GUIDE.md) for full OpenXLA integration guide.**

### 3. Test-Driven Development

All modules include unit tests:

```bash
# NativeMemoryTest verifies Arena-backed off-heap allocation
./gradlew :core:test --tests NativeMemoryTest

# OpenXLAInteropTest shows zero-copy tensor → native interop
./gradlew :native-interop:test --tests OpenXLAInteropTest
```

## CI/CD

A GitHub Actions workflow at `.github/workflows/ci.yml` runs:
- `./gradlew build` (compile, test, lint)
- `./gradlew test` (full test suite)

For JDK 26 preview features in CI, self-hosted runners with JDK 26 may be needed (currently GH-hosted lacks JDK 26).

## Documentation

| Document | Purpose |
|----------|---------|
| **[DEVELOPMENT.md](DEVELOPMENT.md)** | Quick start, Gradle tasks, examples, troubleshooting |
| **[TENSOR_OPERATIONS.md](TENSOR_OPERATIONS.md)** | NativeNDArray tensor ops & OpenXLA integration |
| **[NATIVE_CODING_GUIDE.md](NATIVE_CODING_GUIDE.md)** | Panama FFI patterns for JVM developers new to native |
| **[JAVA_VS_PYTHON.md](JAVA_VS_PYTHON.md)** | Why Java Panama FFI is 10-100x faster than Python |
| **[SPECC.md](SPECC.md)** | Technical specification & design principles |
| **[TESTING.md](TESTING.md)** | Testing strategy & approach |
| **[DEPENDENCY_POLICY.md](DEPENDENCY_POLICY.md)** | Minimal dependency philosophy |
| **[RESEARCH.md](RESEARCH.md)** | Research backlog & open questions |

## Setup

**Prerequisites:** JDK 26, Gradle 9.3.0-rc-3 (pinned via wrapper)

```bash
# Verify setup
java -version       # Should be 26-ea+
./gradlew --version # Should be 9.3.0-rc-3
```

**Get started:**

```bash
# See [DEVELOPMENT.md](DEVELOPMENT.md) for full guide
./gradlew checkOpenXLA  # Verify OpenXLA
./gradlew test          # Run tests
```

## Architecture

```
┌─────────────────────────────────────┐
│  Java Code (core module)            │
│  └─ NativeNDArray (Arena-backed)    │
├─────────────────────────────────────┤
│  Panama FFI (native-interop)        │
│  └─ Direct function pointers        │
├─────────────────────────────────────┤
│  OpenXLA C Runtime (system-installed)
│  └─ HLO compiler + device execution │
└─────────────────────────────────────┘
```

## Next Steps

1. **Explore:** See [DEVELOPMENT.md](DEVELOPMENT.md) for tasks, examples, troubleshooting
2. **Understand:** Read [SPECC.md](SPECC.md) for design philosophy
3. **Extend:** Add operations to NativeNDArray or OpenXLA bindings
4. **Research:** Check [RESEARCH.md](RESEARCH.md) for open questions

---

**More Info:**
- Full development guide: [DEVELOPMENT.md](DEVELOPMENT.md)
- Technical spec: [SPECC.md](SPECC.md)

## Development

```bash
# Compile & build
./gradlew build

# Run tests
./gradlew test

# Run specific module
./gradlew :core:test
./gradlew :native-interop:test

# Clean
./gradlew clean
```

## Troubleshooting

**"error: class MemorySegment is not accessible from unnamed module"**
- Ensure JDK 26 is in use: `java -version`
- Ensure `--enable-preview` is set (done automatically in build.gradle)

**"OpenXLA library not found"**
- Tests gracefully skip if OpenXLA not installed
- To use OpenXLA: build/install from https://github.com/openxla/xla
- See [PANAMA_FFI_GUIDE.md](PANAMA_FFI_GUIDE.md) for details

---

**Status:** Early prototype. Modules and APIs subject to change.

## Community & Contributing

JavaJax is Apache 2.0 licensed and welcomes contributions aligned with our design principles:

- **Zero-copy first**: Avoid unnecessary allocations, especially in hot paths
- **Test-driven**: Write tests for new features
- **Performance matters**: Measure and document impact
- **Be respectful**: See [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)

**Interested in contributing?** See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines, code style, and how to report issues.

**License:** [Apache 2.0](LICENSE)
