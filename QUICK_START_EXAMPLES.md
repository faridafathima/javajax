# Quick Start Examples

## Example 1: Check OpenXLA Installation

```bash
$ ./gradlew checkOpenXLA

╔════════════════════════════════════════════════════════════╗
║          Checking OpenXLA Installation                      ║
╚════════════════════════════════════════════════════════════╝

✅ Found OpenXLA at: /usr/local/lib/libxla.dylib
```

Or if not found:

```bash
$ ./gradlew checkOpenXLA

❌ OpenXLA library not found in standard paths:
   - /usr/local/lib
   - /opt/homebrew/lib
   - /Users/faridafathima/.openxla/lib

Run './gradlew installOpenXLA' to install.
Or set DYLD_LIBRARY_PATH to custom location:

   export DYLD_LIBRARY_PATH=/path/to/openxla/lib:$DYLD_LIBRARY_PATH
```

## Example 2: Get Installation Instructions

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
          This will install OpenXLA via Homebrew (once available).
          
          brew tap openxla/tap
          brew install openxla
        
        Option 2: Build from Source
          git clone https://github.com/openxla/xla.git
          cd xla
          bazel build //xla/service:xla_cc_lib
          
          Then copy the compiled library:
          cp bazel-bin/xla/service/libxla.* /usr/local/lib/
          export DYLD_LIBRARY_PATH=/usr/local/lib:$DYLD_LIBRARY_PATH
        
        Option 3: Download Prebuilt Binary
          (Waiting for OpenXLA to publish prebuilt macOS binaries)
        
        ──────────────────────────────────────────────────────────────
        
        After installation, verify with:
          ./gradlew checkOpenXLA
```

## Example 3: Run All Tests

```bash
$ ./gradlew test

> Task :core:compileJava UP-TO-DATE
> Task :core:processResources NO-SOURCE
> Task :core:classes UP-TO-DATE
> Task :core:jar UP-TO-DATE
> Task :core:compileTestJava UP-TO-DATE
> Task :core:processResources NO-SOURCE
> Task :core:testClasses UP-TO-DATE
> Task :core:test
> Task :native-interop:compileJava UP-TO-DATE
> Task :native-interop:processResources NO-SOURCE
> Task :native-interop:classes UP-TO-DATE
> Task :native-interop:compileTestJava UP-TO-DATE
> Task :native-interop:processResources NO-SOURCE
> Task :native-interop:testClasses UP-TO-DATE
> Task :native-interop:test

BUILD SUCCESSFUL in 4s
7 actionable tasks: 1 executed, 6 up-to-date
```

## Example 4: Test Native Memory (Off-Heap)

```bash
$ ./gradlew :core:test --tests NativeMemoryTest -i

...
> Task :core:test

NativeMemoryTest > testSegmentIsNative() PASSED
NativeMemoryTest > testSegmentIsNotHeapBacked() PASSED
NativeMemoryTest > testDataWriteReadOffHeap() PASSED
NativeMemoryTest > testShapeMetadataOffHeap() PASSED
NativeMemoryTest > testSegmentSizeMatches() PASSED
NativeMemoryTest > testArenaClosureFreesMemory() PASSED

BUILD SUCCESSFUL
```

## Example 5: Test OpenXLA Interop

```bash
$ ./gradlew :native-interop:test --tests OpenXLAInteropTest -i

...
> Task :native-interop:test

OpenXLAInteropTest > testOpenXLARuntimeLoadsOrGracefullyFails() PASSED
  ✓ OpenXLA library not installed (expected without setup)
    To enable full OpenXLA tests, install: brew install openxla

OpenXLAInteropTest > testDeviceEnumerationIgnoresOpenXLALibrary() PASSED
  ✓ Device enumeration works: cpu:0

OpenXLAInteropTest > testZeroCopyWithNativeNDArray() PASSED
  ✓ Zero-copy NativeNDArray ready for OpenXLA execution

OpenXLAInteropTest > testMemorySegmentInterop() PASSED
  ✓ Arena-wrapped buffers work for zero-copy results

BUILD SUCCESSFUL
```

## Example 6: Java Code Using Panama FFI

### Create an Off-Heap Tensor

```java
import org.javajax.core.NativeNDArray;
import java.lang.foreign.MemorySegment;

// Allocate a 2×3 tensor in native memory (off-heap)
try (NativeNDArray matrix = NativeNDArray.allocate(new int[]{2, 3})) {
    // Write data (stays off-heap, no GC)
    matrix.set(0, 1.0f);
    matrix.set(1, 2.0f);
    matrix.set(2, 3.0f);
    matrix.set(3, 4.0f);
    matrix.set(4, 5.0f);
    matrix.set(5, 6.0f);
    
    // Get native MemorySegment for passing to OpenXLA
    MemorySegment nativeBuffer = matrix.segment();
    
    // Verify it's native (off-heap), not heap-backed
    assert nativeBuffer.isNative() : "Should be native memory";
    assert nativeBuffer.heapBase().isEmpty() : "Should not have heap base";
    
    // Read back
    assert matrix.get(0) == 1.0f;
    assert matrix.get(5) == 6.0f;
}
// Arena closes, native memory freed automatically
```

### Call OpenXLA via Panama FFI

```java
import org.javajax.native_interop.OpenXLARuntime;

if (OpenXLARuntime.isAvailable()) {
    // Initialize runtime
    OpenXLARuntime.initialize();
    
    // Get available devices
    String[] devices = OpenXLARuntime.enumerateDevices();
    System.out.println("Devices: " + Arrays.toString(devices));  // Output: [cpu:0]
    
    // Compile HLO (once C bindings are complete)
    // MemorySegment compiledProgram = OpenXLARuntime.compile(hloIR);
    
    // Execute on device (zero-copy, native pointers)
    // MemorySegment[] results = OpenXLARuntime.execute(compiledProgram, inputs);
} else {
    System.out.println("OpenXLA not available. Install with: ./gradlew installOpenXLA");
}
```

## Example 7: List All Available Tasks

```bash
$ ./gradlew tasks

------------------------------------------------------------
Tasks runnable from root project 'javajax'
------------------------------------------------------------

Build tasks
-----------
assemble - Assemble main and test classes
build - Assemble and test this project
...

Verification tasks
------------------
check - Run all checks
test - Run the test suite
...

Openxla tasks
-------------
checkOpenXLA - Check if OpenXLA library is installed and accessible
installOpenXLA - Install OpenXLA library for the current OS and architecture
...

Other tasks
-----------
...
```

## Example 8: Custom OpenXLA Path

If OpenXLA is installed in a non-standard location:

```bash
# macOS
export DYLD_LIBRARY_PATH=/path/to/custom/openxla/lib:$DYLD_LIBRARY_PATH
./gradlew :native-interop:test

# Linux
export LD_LIBRARY_PATH=/path/to/custom/openxla/lib:$LD_LIBRARY_PATH
./gradlew :native-interop:test

# Windows
set PATH=C:\path\to\custom\openxla\lib;%PATH%
gradlew :native-interop:test
```

## Example 9: Build Across Platforms

### macOS (x86_64)
```bash
$ ./gradlew installOpenXLA
Detected Environment:
  OS:       mac os x
  Arch:     x86_64
  Platform: macos-x86_64
```

### macOS (Apple Silicon/aarch64)
```bash
$ ./gradlew installOpenXLA
Detected Environment:
  OS:       mac os x
  Arch:     aarch64
  Platform: macos-aarch64
```

### Linux (Ubuntu/Debian)
```bash
$ ./gradlew installOpenXLA
Detected Environment:
  OS:       linux
  Arch:     x86_64
  Platform: linux-x86_64
```

### Windows
```bash
$ gradlew installOpenXLA
Detected Environment:
  OS:       windows 10
  Arch:     x86_64
  Platform: windows-x86_64
```

## Example 10: Full Development Workflow

```bash
# 1. Clone and enter directory
git clone https://github.com/faridafathima/javajax.git
cd javajax

# 2. Check Java version (should be JDK 26)
java -version
# openjdk version "26-ea" 2025-09-16

# 3. Check Gradle version (should be 9.3.0-rc-3)
./gradlew --version
# Gradle 9.3.0-rc-3

# 4. Check OpenXLA installation
./gradlew checkOpenXLA
# ❌ Not found, need to install

# 5. Get installation instructions
./gradlew installOpenXLA
# Option 1: Homebrew, Option 2: Source, Option 3: Prebuilt

# 6. Install OpenXLA (example with source)
git clone https://github.com/openxla/xla.git ~/xla
cd ~/xla
bazel build //xla/service:xla_cc_lib
cp bazel-bin/xla/service/libxla.* /usr/local/lib/
export DYLD_LIBRARY_PATH=/usr/local/lib:$DYLD_LIBRARY_PATH

# 7. Verify installation
./gradlew checkOpenXLA
# ✅ Found OpenXLA at: /usr/local/lib/libxla.dylib

# 8. Run all tests
./gradlew test
# BUILD SUCCESSFUL

# 9. Make changes to code...

# 10. Run specific tests
./gradlew :core:test --tests NativeMemoryTest
./gradlew :native-interop:test --tests OpenXLAInteropTest

# 11. Build JAR artifacts
./gradlew build
# BUILD SUCCESSFUL
```

---

**Key Takeaway:** 
- ✅ Zero-copy memory (Arena-backed off-heap)
- ✅ Direct native calls (Panama FFI, no JNI)
- ✅ Auto-detecting OS support (macOS, Linux, Windows)
- ✅ Graceful error handling (tests pass without OpenXLA)
- ✅ Comprehensive documentation (guides, examples, quick ref)
