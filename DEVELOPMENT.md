# Development Guide

Quick reference for building, testing, and working with JavaJax.

## Table of Contents

1. [Quick Start](#quick-start)
2. [Gradle Tasks](#gradle-tasks)
3. [Panama FFI & OpenXLA](#panama-ffi--openxla)
4. [Testing](#testing)
5. [Examples](#examples)
6. [Troubleshooting](#troubleshooting)

---

## Quick Start

### Prerequisites

- **Java:** JDK 26 (with preview features)
  ```bash
  java -version  # Should show version 26-ea
  ```

- **Gradle:** 9.3.0-rc-3 (already pinned via wrapper)
  ```bash
  ./gradlew --version
  ```

### First-Time Setup

```bash
# 1. Check OpenXLA installation status
./gradlew checkOpenXLA

# 2. If not installed, see options
./gradlew installOpenXLA

# 3. Run all tests
./gradlew test
```

### Daily Workflow

```bash
# Run all tests
./gradlew test

# Run specific module
./gradlew :core:test
./gradlew :native-interop:test

# Run specific test class
./gradlew :core:test --tests NativeMemoryTest
./gradlew :native-interop:test --tests OpenXLAInteropTest

# Clean build
./gradlew clean build
```

---

## Gradle Tasks

### Build & Test Commands

```bash
# Build all modules
./gradlew build

# Run all tests
./gradlew test

# Run tests for specific module
./gradlew :core:test
./gradlew :native-interop:test

# Run specific test class
./gradlew :core:test --tests NativeMemoryTest

# Verbose test output
./gradlew :native-interop:test -i

# Clean
./gradlew clean
```

### OpenXLA Tasks

```bash
# See OS-specific installation options (auto-detects your OS)
./gradlew installOpenXLA

# Check if OpenXLA is installed and accessible
./gradlew checkOpenXLA

# List all tasks
./gradlew tasks

# List OpenXLA-specific tasks
./gradlew tasks --group openxla
```

### Task Groups

Gradle tasks are organized by group for easy discovery:

```bash
./gradlew tasks --group "Build"          # Compile, jar, build
./gradlew tasks --group "Verification"   # Test, check
./gradlew tasks --group "openxla"        # installOpenXLA, checkOpenXLA
./gradlew tasks --group "Documentation"  # javadoc
```

---

## Panama FFI & OpenXLA

### What is Panama FFI?

Panama (Foreign Function & Memory API) is a JDK 26 preview feature that allows direct calls to native C functions **without JNI overhead**.

**Performance:**
- **JNI:** ~1–5 microseconds per call
- **Panama FFI:** ~10–50 nanoseconds per call
- **Speedup:** 100x–500x faster

### Architecture

```
Java Code (NativeNDArray)
    ↓
Panama FFI (OpenXLARuntime)
    ↓
Direct function pointer (xla_compile, xla_execute)
    ↓
OpenXLA C Runtime (native compilation/execution)
```

### Setup OpenXLA

#### Option 1: Homebrew (macOS, once available)
```bash
./gradlew installOpenXLA
# Follow instructions for: brew install openxla
```

#### Option 2: Build from Source
```bash
git clone https://github.com/openxla/xla.git ~/xla
cd ~/xla
bazel build //xla/service:xla_cc_lib

# Copy to system path
cp bazel-bin/xla/service/libxla.* /usr/local/lib/

# Set library path (macOS)
export DYLD_LIBRARY_PATH=/usr/local/lib:$DYLD_LIBRARY_PATH

# Or (Linux)
export LD_LIBRARY_PATH=/usr/local/lib:$LD_LIBRARY_PATH
```

#### Option 3: Custom Path
If OpenXLA is installed elsewhere:

```bash
# macOS
export DYLD_LIBRARY_PATH=/path/to/custom/lib:$DYLD_LIBRARY_PATH

# Linux
export LD_LIBRARY_PATH=/path/to/custom/lib:$LD_LIBRARY_PATH

# Then run tests
./gradlew test
```

### Verify Installation

```bash
$ ./gradlew checkOpenXLA
✅ Found OpenXLA at: /usr/local/lib/libxla.dylib
```

Or if not found:
```bash
$ ./gradlew checkOpenXLA
❌ OpenXLA library not found in standard paths:
   - /usr/local/lib
   - /opt/homebrew/lib
   - $HOME/.openxla/lib

Run './gradlew installOpenXLA' to install.
```

### Java Code Using Panama FFI

```java
import org.javajax.native_interop.OpenXLARuntime;
import org.javajax.core.NativeNDArray;
import java.lang.foreign.MemorySegment;

if (OpenXLARuntime.isAvailable()) {
    OpenXLARuntime.initialize();
    
    // Create off-heap tensor (Arena-backed)
    try (NativeNDArray input = NativeNDArray.allocate(new int[]{2, 3})) {
        // Write data (stays off-heap, no GC)
        for (int i = 0; i < 6; i++) {
            input.set(i, i * 1.0f);
        }
        
        // Get native MemorySegment for passing to OpenXLA
        MemorySegment nativeBuffer = input.segment();
        
        // Zero-copy: direct native pointer, no data duplication
        // MemorySegment[] results = OpenXLARuntime.execute(program, new MemorySegment[]{nativeBuffer});
    }
}
```

---

## Testing

### Test Modules

**Core Module (`core/`)**
- `NDArrayTest` - Heap-backed tensor operations
- `NativeNDArrayTest` - Off-heap Arena-backed storage
- `NativeMemoryTest` - Verifies native memory usage
  - ✅ Segment is native (off-heap)
  - ✅ No heap base
  - ✅ Read/write off-heap
  - ✅ Shape metadata off-heap
  - ✅ Arena cleanup

**Native Interop Module (`native-interop/`)**
- `OpenXLAInteropTest` - Panama FFI integration
  - ✅ Runtime loads or gracefully fails
  - ✅ Device enumeration works
  - ✅ Zero-copy tensor ↔ native passing
  - ✅ Memory segment wrapping

### Run Tests

```bash
# All tests
./gradlew test

# Specific module
./gradlew :core:test
./gradlew :native-interop:test

# Specific test class
./gradlew :core:test --tests NativeMemoryTest
./gradlew :native-interop:test --tests OpenXLAInteropTest

# With details
./gradlew :core:test -i
./gradlew --scan  # View build scan
```

### Test Strategy

Tests **gracefully handle missing OpenXLA**:
- Core module (NativeNDArray) works without OpenXLA
- Interop tests skip expensive operations if library missing
- CI/CD can run tests without native setup

See [TESTING.md](TESTING.md) for detailed testing strategy.

---

## Examples

### Example 1: Check OpenXLA Status

```bash
$ ./gradlew checkOpenXLA

╔════════════════════════════════════════════════════════════╗
║          Checking OpenXLA Installation                      ║
╚════════════════════════════════════════════════════════════╝

✅ Found OpenXLA at: /usr/local/lib/libxla.dylib
```

### Example 2: Get Installation Instructions

```bash
$ ./gradlew installOpenXLA

╔════════════════════════════════════════════════════════════╗
║          Installing OpenXLA (Panama FFI)                    ║
╚════════════════════════════════════════════════════════════╝

Detected Environment:
  OS:       mac os x
  Arch:     x86_64
  Platform: macos-x86_64

Installation Options:

  Option 1: Using Homebrew (Recommended)
    brew tap openxla/tap
    brew install openxla
  
  Option 2: Build from Source
    git clone https://github.com/openxla/xla.git
    cd xla && bazel build //xla/service:xla_cc_lib
    cp bazel-bin/xla/service/libxla.* /usr/local/lib/
```

### Example 3: Run Memory Tests

```bash
$ ./gradlew :core:test --tests NativeMemoryTest

> Task :core:test
✓ testSegmentIsNative
✓ testSegmentIsNotHeapBacked
✓ testDataWriteReadOffHeap
✓ testShapeMetadataOffHeap
✓ testSegmentSizeMatches
✓ testArenaClosureFreesMemory

BUILD SUCCESSFUL
```

### Example 4: Create Off-Heap Tensor

```java
import org.javajax.core.NativeNDArray;

// Allocate 2×3 tensor in native memory
try (NativeNDArray matrix = NativeNDArray.allocate(new int[]{2, 3})) {
    // Write data (off-heap, no GC)
    matrix.set(0, 1.0f);
    matrix.set(1, 2.0f);
    // ...more data...
    
    // Verify it's native memory
    assert matrix.segment().isNative();
    
    // Read back
    assert matrix.get(0) == 1.0f;
}
// Arena closes, native memory freed
```

### Example 5: Full Development Workflow

```bash
# 1. Clone repo
git clone https://github.com/faridafathima/javajax.git
cd javajax

# 2. Check prerequisites
java -version       # JDK 26
./gradlew --version # 9.3.0-rc-3

# 3. Check OpenXLA
./gradlew checkOpenXLA

# 4. Install if needed
./gradlew installOpenXLA

# 5. Run tests
./gradlew test

# 6. Make changes...

# 7. Run specific tests
./gradlew :core:test --tests NativeMemoryTest

# 8. Build final artifacts
./gradlew build

# 9. Check results
ls -la build/libs/
```

---

## Troubleshooting

### "Could not find tools.jar"

**Cause:** Wrong Java version or not in PATH

**Fix:**
```bash
java -version  # Should be JDK 26
which java     # Should show JDK 26 path
export JAVA_HOME=/path/to/jdk26
```

### "OpenXLA library not found"

**Cause:** OpenXLA C library not in system library path

**Fix:**
```bash
# Check status
./gradlew checkOpenXLA

# Get install options
./gradlew installOpenXLA

# Or set custom path (macOS)
export DYLD_LIBRARY_PATH=/path/to/openxla/lib:$DYLD_LIBRARY_PATH
./gradlew test
```

### "Preview APIs are not enabled"

**Cause:** `--enable-preview` flag missing (shouldn't happen with our build.gradle)

**Fix:** This is automatically handled. If you see it, check Gradle configuration or Java version.

### Tests Fail with Preview Warnings

**Expected:** Gradle emits preview warnings for `--enable-preview` flag. Tests still run and pass.

**Not a problem:** These are informational, not errors.

### Gradle cache issues

**Cause:** Stale Gradle daemon or build cache

**Fix:**
```bash
./gradlew clean build
# Or clear daemon cache
./gradlew --stop
./gradlew build
```

---

## Environment Variables

### Library Paths

For non-standard OpenXLA installation locations:

```bash
# macOS
export DYLD_LIBRARY_PATH=/custom/path:$DYLD_LIBRARY_PATH

# Linux
export LD_LIBRARY_PATH=/custom/path:$LD_LIBRARY_PATH

# Windows
set PATH=C:\custom\path;%PATH%
```

### Java Path

```bash
# Use specific JDK 26
export JAVA_HOME=/path/to/jdk26
export PATH=$JAVA_HOME/bin:$PATH
```

### Gradle Options

```bash
# Increase heap for Gradle daemon
export GRADLE_OPTS="-Xmx2g"

# Run Gradle with specific Java
./gradlew -Dorg.gradle.java.home=/path/to/jdk26 build
```

---

## Project Structure

```
javajax/
├── gradle/
│   └── openxla.gradle              # Auto-install & check tasks
├── core/                           # NDArray implementation
│   ├── build.gradle
│   ├── src/main/java/org/javajax/core/
│   │   └── NativeNDArray.java      # Arena-backed off-heap
│   └── src/test/java/.../
│       └── NativeMemoryTest.java   # Memory verification
├── native-interop/                 # Panama FFI bindings
│   ├── build.gradle
│   ├── src/main/java/org/javajax/native_interop/
│   │   └── OpenXLARuntime.java     # Panama FFI to OpenXLA
│   └── src/test/java/.../
│       └── OpenXLAInteropTest.java # Interop tests
├── build.gradle                    # Root build config
├── settings.gradle                 # Module includes
├── README.md                        # Main entry point
├── DEVELOPMENT.md                  # This file
├── SPECC.md                         # Design & vision
├── TESTING.md                       # Test strategy
├── DEPENDENCY_POLICY.md             # Dependency guidelines
└── RESEARCH.md                      # Research backlog
```

---

## Related Documentation

- **[README.md](README.md)** – Project overview & key features
- **[SPECC.md](SPECC.md)** – Technical specification & design
- **[TESTING.md](TESTING.md)** – Detailed testing strategy
- **[DEPENDENCY_POLICY.md](DEPENDENCY_POLICY.md)** – Dependency guidelines
- **[RESEARCH.md](RESEARCH.md)** – Research backlog & open questions

---

## Next Steps

Once you're comfortable with the development workflow:

1. **Explore the codebase:**
   - `core/src/main/java/` – NDArray/Tensor implementation
   - `native-interop/src/main/java/` – Panama FFI bindings

2. **Understand the architecture:**
   - See "Panama FFI & OpenXLA" section above
   - Read [SPECC.md](SPECC.md) for design principles

3. **Extend functionality:**
   - Add new operations to NativeNDArray
   - Implement OpenXLA C function bindings
   - Add more integration tests

4. **Contribute:**
   - Follow the development workflow
   - Write tests for new features
   - Update relevant documentation

---

**Happy coding! 🚀**
