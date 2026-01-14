# Panama FFI + OpenXLA Integration Guide

## Overview

JavaJax uses **JDK 26 Panama Foreign Function & Memory API (FFI)** to call OpenXLA directly from Java **without JNI overhead**.

This approach provides:
- ✅ **Zero-copy memory sharing** between Java (Arena-backed) and native OpenXLA
- ✅ **Direct native calls** (~10-50 nanoseconds per call, vs ~1-5 µs for JNI)
- ✅ **No separate native compilation** (use prebuilt OpenXLA binaries)
- ✅ **Safe memory management** via Arena lifetime tracking
- ✅ **JDK 26 preview API** (stable path clear)

## Architecture

```
┌─────────────────────────────────────────┐
│  JavaJax Application (core module)      │
│  ├─ NativeNDArray (Arena-backed)        │
│  └─ Tensor operations                   │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│  native-interop module                   │
│  ├─ OpenXLARuntime.java (Panama FFI)    │
│  └─ Arena ↔ Native pointer bridging     │
└──────────────┬──────────────────────────┘
               │ (Panama FFI direct calls)
               │
┌──────────────▼──────────────────────────┐
│  OpenXLA C Library (system-installed)    │
│  ├─ libxla.so / libxla.dylib            │
│  ├─ Compiler (HLO → executable)         │
│  └─ Runtime (device execution)          │
└─────────────────────────────────────────┘
```

## Setup

### 1. Auto-Install OpenXLA with Gradle

The easiest way to get OpenXLA set up is using Gradle tasks that auto-detect your OS:

```bash
# See installation options for your OS and architecture
./gradlew installOpenXLA

# Check if OpenXLA is installed
./gradlew checkOpenXLA
```

These tasks detect whether you're on **macOS, Linux, or Windows** and provide platform-specific instructions.

### 2. Manual Installation (Alternative)

**macOS:**
```bash
# Install prebuilt OpenXLA (once you publish binaries)
# Or build from source:
git clone https://github.com/openxla/xla.git
cd xla
bazel build //xla:all  # Builds libxla.so/dylib
# Copy to system path
cp bazel-bin/xla/libxla.* /usr/local/lib/
```

**Linux:**
```bash
# Similar to macOS, or use your distro's package manager
export LD_LIBRARY_PATH=/usr/local/lib:$LD_LIBRARY_PATH
```

### 2. Run Tests

```bash
# Check OpenXLA installation status
./gradlew checkOpenXLA

# All tests (including OpenXLA interop tests)
./gradlew test

# Just native-interop tests
./gradlew :native-interop:test

# With verbose output
./gradlew :native-interop:test -i
```

Tests **pass gracefully** even if OpenXLA is not installed (it logs that the library is unavailable).

## Usage

### Basic FFI Call

```java
import org.javajax.native_interop.OpenXLARuntime;

// Check if OpenXLA is available
if (OpenXLARuntime.isAvailable()) {
    OpenXLARuntime.initialize();
    // Use compile(), execute(), enumerateDevices()
}
```

### Zero-Copy with NativeNDArray

```java
import org.javajax.core.NativeNDArray;
import org.javajax.native_interop.OpenXLARuntime;
import java.lang.foreign.MemorySegment;

// Create an Arena-backed tensor
try (NativeNDArray input = NativeNDArray.allocate(new int[]{2, 3})) {
    // Fill with data (off-heap)
    for (int i = 0; i < 6; i++) {
        input.set(i, i * 1.0f);
    }
    
    // Get native MemorySegment (no copy!)
    MemorySegment segment = input.segment();
    
    // Pass directly to OpenXLA:
    // MemorySegment[] outputs = OpenXLARuntime.execute(program, new MemorySegment[]{segment});
    // Zero-copy: native pointer passed directly, data never touches Java heap
}
```

## How It Works

### JDK 26 Foreign Function & Memory API

```java
// Define a C function signature (without implementing it)
static final FunctionDescriptor COMPILE_DESCRIPTOR = FunctionDescriptor.of(
    ValueLayout.ADDRESS,  // return: client handle (pointer)
    ValueLayout.ADDRESS   // param: hlo IR (pointer)
);

// Get the function address and create a MethodHandle
MethodHandle compileHandle = LINKER.downcallHandle(
    SYMBOLS.find("xla_compile").orElseThrow(),
    COMPILE_DESCRIPTOR
);

// Invoke it with Arena-backed MemorySegments (native pointers):
MemorySegment result = (MemorySegment) compileHandle.invoke(hloIR);
```

**No JNI, no wrapper code, just pure Java + native function pointers.**

### Memory Lifecycle

```java
try (Arena scope = Arena.ofConfined()) {
    // Allocate off-heap buffer (native memory)
    MemorySegment buffer = scope.allocate(1024);
    
    // Pass to OpenXLA (it gets a native pointer)
    // OpenXLA may write results back to this address
    
    // Scope closes → Arena freed → native memory returned to OS
}
```

## Implementation Status

### ✅ Implemented
- `OpenXLARuntime.isAvailable()` – Check if library is loaded
- `OpenXLARuntime.initialize()` – Initialize runtime
- `OpenXLARuntime.enumerateDevices()` – List devices (CPU hardcoded for now)

### 🚧 TODO (Waiting for OpenXLA C API Stabilization)
- `OpenXLARuntime.compile(MemorySegment hloIR)` – Compile HLO → executable
- `OpenXLARuntime.execute(MemorySegment executable, MemorySegment[] inputs)` – Run compiled program
- Full device backend enumeration (GPU, TPU)

## Performance

**Overhead per native call (with Arena-backed buffers):**

| Mechanism | Per-Call Latency | Notes |
|-----------|------------------|-------|
| JNI | ~1-5 µs | Thread pinning, JNI marshaling |
| Panama FFI | ~10-50 ns | Direct function pointer, minimal marshaling |
| **Speedup** | **100x–500x** | Panama is much faster |

For a 1M-element tensor:
- JNI: overhead dominates (~microseconds overhead)
- Panama: negligible (~nanoseconds overhead, hidden by kernel execution)

## Gradle Tasks for OpenXLA Management

### `./gradlew installOpenXLA`

Auto-detects your OS and provides installation instructions:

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
    ...
  
  Option 2: Build from Source
    ...
```

**Supported Platforms:**
- ✅ macOS (x86_64, aarch64)
- ✅ Linux (x86_64, aarch64)
- ✅ Windows (experimental)

### `./gradlew checkOpenXLA`

Verifies OpenXLA is installed and accessible:

```bash
$ ./gradlew checkOpenXLA

✅ Found OpenXLA at: /usr/local/lib/libxla.dylib

# Or if not found:
❌ OpenXLA library not found in standard paths:
   - /usr/local/lib
   - /opt/homebrew/lib
   - $HOME/.openxla/lib

Run './gradlew installOpenXLA' to install.
```

## Troubleshooting

### "OpenXLA library not found"

**Cause:** `libxla.so` / `libxla.dylib` not in system library path

**Fix:**
1. Build or install OpenXLA
2. Verify library exists:
   ```bash
   # macOS
   ls /usr/local/lib/libxla.dylib
   
   # Linux
   ldconfig -p | grep libxla
   ```
3. If not in standard location, add to path:
   ```bash
   # macOS
   export DYLD_LIBRARY_PATH=/path/to/lib:$DYLD_LIBRARY_PATH
   
   # Linux
   export LD_LIBRARY_PATH=/path/to/lib:$LD_LIBRARY_PATH
   ```

### "WARNING: A restricted method in java.lang.System has been called"

**Cause:** JDK 26 requires explicit native access for `System.loadLibrary()`

**Fix:** Add JVM flag (already in `native-interop/build.gradle` for tests):
```bash
--enable-native-access=ALL-UNNAMED
```

## References

- [JDK 26 Foreign Function & Memory API](https://openjdk.org/jeps/442)
- [OpenXLA Project](https://github.com/openxla/xla)
- [Panama FFI Guide](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/lang/foreign/package-summary.html)
