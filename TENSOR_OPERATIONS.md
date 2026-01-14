# NativeNDArray Tensor Operations via OpenXLA

This document demonstrates how NativeNDArray integrates with OpenXLA for tensor computations.

## Overview

`NativeNDArray` provides off-heap, Arena-backed buffers that can be passed zero-copy to OpenXLA tensor operations. Currently, implementations use Java fallback (ready to call native OpenXLA C API once stabilized).

## Tensor Operations

### Element-wise Add
```java
NativeNDArray a = NativeNDArray.allocate(new int[]{4});
NativeNDArray b = NativeNDArray.allocate(new int[]{4});
NativeNDArray output = NativeNDArray.allocate(new int[]{4});

// Fill with data
a.set(0, 1.0f); a.set(1, 2.0f); a.set(2, 3.0f); a.set(3, 4.0f);
b.set(0, 10.0f); b.set(1, 20.0f); b.set(2, 30.0f); b.set(3, 40.0f);

// Call OpenXLA operation
OpenXLARuntime.elementwiseAdd(a.segment(), b.segment(), output.segment());

// Result: output = [11.0, 22.0, 33.0, 44.0]
```

### Element-wise Multiply
```java
OpenXLARuntime.elementwiseMultiply(a.segment(), b.segment(), output.segment());
```

### Matrix Multiplication
```java
NativeNDArray a = NativeNDArray.allocate(new int[]{2, 3});  // 2x3
NativeNDArray b = NativeNDArray.allocate(new int[]{3, 2});  // 3x2
NativeNDArray output = NativeNDArray.allocate(new int[]{2, 2});  // 2x2

// Fill matrices...

OpenXLARuntime.matmul(
    a.segment(), 2, 3,      // A (2x3)
    b.segment(), 2,         // B (3x2)
    output.segment()        // Output C (2x2)
);
```

## Zero-Copy Memory Model

### How It Works

1. **NativeNDArray** allocates off-heap `MemorySegment` using Arena API
2. **NativeNDArray.segment()** returns the underlying `MemorySegment`
3. **OpenXLARuntime** methods accept `MemorySegment` and operate directly on off-heap buffers
4. **Result:** No data copies between Java and native code

### Benefits

- **Nanosecond latency**: Direct native pointer passing (via Panama FFI)
- **Memory efficient**: Single allocation shared between Java and native
- **Composable**: Chain multiple operations without copying

## API Reference

```java
// Element-wise operations
public static void elementwiseAdd(MemorySegment a, MemorySegment b, MemorySegment output)
public static void elementwiseMultiply(MemorySegment a, MemorySegment b, MemorySegment output)

// Linear algebra
public static void matmul(MemorySegment a, int aRows, int aCols,
                          MemorySegment b, int bCols,
                          MemorySegment output)

// Compilation & execution (future)
public static MemorySegment compile(MemorySegment hloIR)
public static MemorySegment[] execute(MemorySegment executableHandle, MemorySegment[] inputs)
public static String[] enumerateDevices()
```

## Current Implementation

All operations have Java fallback implementations ready for testing. Once the OpenXLA C API is stabilized:

```c
// Will call these native functions:
void xla_elementwise_add(float* a, float* b, float* output, int num_elements);
void xla_elementwise_multiply(float* a, float* b, float* output, int num_elements);
void xla_matmul(float* a, int aRows, int aCols, float* b, int bCols, float* output);
```

## Testing

Run tests demonstrating NativeNDArray → OpenXLA interop:

```bash
./gradlew native-interop:test
```

Test cases:
- `testNativeNDArrayElementwiseAdd()` - Element-wise addition
- `testNativeNDArrayElementwiseMultiply()` - Element-wise multiplication
- `testNativeNDArrayMatmul()` - 2x3 @ 3x2 = 2x2 matrix multiplication
- `testZeroCopyWithNativeNDArray()` - Verify zero-copy buffering

All tests pass with current Java fallback, and will use native OpenXLA implementation once C API is exposed.

## Future Work

1. **Full HLO Module Compilation**: `xla::Compile()` via Panama FFI
2. **Device Support**: GPU/TPU execution with automatic data transfer
3. **Autodiff**: Gradient computation through compiled operations
4. **Higher-level APIs**: Tensor shape compatibility checking, broadcasting rules
5. **Benchmarking**: Compare Java vs. native execution times

## See Also

- [DEVELOPMENT.md](DEVELOPMENT.md) - Development setup and Gradle tasks
- [PANAMA_FFI_GUIDE.md](PANAMA_FFI_GUIDE.md) - Panama FFI integration details
- [native-interop](native-interop/) - Native interop module implementation
