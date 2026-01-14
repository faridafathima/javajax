# Native Coding in the JVM: Panama FFI Patterns

A guide for developers new to JVM native interop using the Foreign Function & Memory API (Panama).

## Table of Contents

1. [Core Concepts](#core-concepts)
2. [Arena Lifetime Management](#arena-lifetime-management)
3. [Zero-Copy Memory Sharing](#zero-copy-memory-sharing)
4. [Common Patterns](#common-patterns)
5. [Pitfalls & Solutions](#pitfalls--solutions)

---

## Core Concepts

### Three Layers of Memory

```
┌─────────────────────────────────────────────────────────────┐
│                     Java Heap                               │
│  (Managed by GC, moves objects, compacts memory)           │
│  String s = "hello";  // ← GC-managed                      │
└─────────────────────────────────────────────────────────────┘

                           ↕ Arena / MemorySegment

┌─────────────────────────────────────────────────────────────┐
│                   Off-Heap Memory                           │
│  (Under JVM control, not moved, not compacted)              │
│  MemorySegment seg = arena.allocate(1024);  // ← off-heap  │
└─────────────────────────────────────────────────────────────┘

                        ↕ Native Pointers

┌─────────────────────────────────────────────────────────────┐
│                   Native C Memory                           │
│  (OS-managed, passed to C functions)                        │
│  void* ptr = malloc(1024);  // ← C code owns this          │
└─────────────────────────────────────────────────────────────┘
```

### Why Off-Heap?

| Layer | Advantage | Disadvantage |
|-------|-----------|--------------|
| Java Heap | Easy, garbage collected | GC pauses, compaction, size limited |
| Off-Heap (Arena) | No GC, large sizes, native-friendly | Manual lifetime, must close |
| Native C | Performance, system resources | No type safety, manual memory mgmt |

**JavaJax uses Off-Heap (Arena) because:**
- ✅ No GC pauses (even with 1GB+ arrays)
- ✅ Direct pointer passing to C code (zero copy)
- ✅ Lifetime explicitly managed (clear when memory is freed)

---

## Arena Lifetime Management

### Pattern 1: Try-With-Resources (Recommended)

```java
// Arena is auto-closed when exiting try block
try (var arena = Arena.ofConfined()) {
    MemorySegment buffer = arena.allocate(1024);
    // Use buffer...
} // ← Memory freed here automatically

// After this point, accessing buffer is undefined behavior
```

**Why this works:**
1. `Arena.ofConfined()` creates a scope object
2. Java's try-with-resources calls `.close()` automatically
3. `.close()` deallocates all segments in the arena

### Pattern 2: Manual Lifetime (Not Recommended)

```java
// ⚠️  DON'T DO THIS - hard to debug memory leaks

var arena = Arena.ofConfined();
MemorySegment buffer = arena.allocate(1024);

// Easy to forget close() → memory leak!
// arena.close();

// If you forget, memory stays allocated until GC finalizes the Arena
```

### Pattern 3: Function Scope

```java
public class TensorOps {
    
    /**
     * Process a single batch.
     * Memory is freed automatically at function exit.
     */
    static void processBatch(float[] inputData) {
        try (var scratch = Arena.ofConfined()) {
            // Allocate temporary buffers
            MemorySegment input = scratch.allocate(inputData.length * Float.BYTES);
            MemorySegment output = scratch.allocate(inputData.length * Float.BYTES);
            
            // Copy input to off-heap
            MemorySegment.copy(inputData, 0, input, ValueLayout.JAVA_FLOAT, 0, inputData.length);
            
            // Process
            OpenXLARuntime.elementwiseAdd(input, bias, output);
            
            // Copy result back
            MemorySegment.copy(output, ValueLayout.JAVA_FLOAT, 0, inputData, 0, inputData.length);
            
        } // ← Both input and output freed here
    }
}
```

### Thread Safety

```java
// ✅ CORRECT: Each thread has its own arena
void threadSafeProcess(float[] data) {
    try (var arena = Arena.ofConfined()) {  // Confined to this thread
        MemorySegment seg = arena.allocate(data.length * Float.BYTES);
        // Safe in this thread only
    }
}

// ❌ WRONG: Shared arena across threads
static Arena SHARED_ARENA = Arena.ofConfined();  // ← Dangerous!

void processInThread(float[] data) {
    // Two threads calling this simultaneously = undefined behavior
    MemorySegment seg = SHARED_ARENA.allocate(data.length * Float.BYTES);
}

// ✅ CORRECT: Thread-safe arena
static Arena SHARED_ARENA = Arena.ofAuto();  // ← Thread-safe

void processInThread(float[] data) {
    // Multiple threads can safely allocate
    try (MemorySegment seg = SHARED_ARENA.allocateArray(ValueLayout.JAVA_FLOAT, data.length)) {
        // Safe!
    }
}
```

---

## Zero-Copy Memory Sharing

### The Core Idea

```
Java Code                          Native Code
═════════════════════════════════════════════════════════════
MemorySegment buf = arena.         
  allocate(1024)  ────────→         void* buf_ptr = (void*)address
                                     // buf_ptr points to same memory!
                                     
buf.setAtIndex(                      buf_ptr[0] = 3.14f
  ValueLayout.JAVA_FLOAT,            // ↑ Native writes directly
  0,                                 // No copy needed
  3.14f)
                    
float val = buf.getAtIndex(  ←───── *buf_ptr = 2.71f
  ValueLayout.JAVA_FLOAT, 0)        // Java reads what native wrote
// val = 2.71f                      // No copy needed
```

### Memory Address Access

```java
MemorySegment buf = arena.allocate(1024);

// Get the native address (for passing to C functions)
long address = buf.address();
System.out.println("Buffer at: 0x" + Long.toHexString(address));

// In C code:
// float* ptr = (float*)0x7f1234567890;
// *ptr = 42.0f;  // Direct write to Java's buffer

// Back in Java:
float value = buf.getAtIndex(ValueLayout.JAVA_FLOAT, 0);
System.out.println(value);  // Prints: 42.0
```

### Real Example: OpenXLA Integration

```java
// Create tensor data off-heap
try (var arena = Arena.ofConfined()) {
    MemorySegment weights = arena.allocate(1000 * Float.BYTES);
    MemorySegment input = arena.allocate(1000 * Float.BYTES);
    MemorySegment output = arena.allocate(1000 * Float.BYTES);
    
    // Fill with data (Java side)
    for (int i = 0; i < 1000; i++) {
        weights.setAtIndex(ValueLayout.JAVA_FLOAT, i, 1.0f);
        input.setAtIndex(ValueLayout.JAVA_FLOAT, i, 2.0f);
    }
    
    // Pass to OpenXLA (no copying!)
    OpenXLARuntime.matmul(
        weights, 1000, 1,
        input, 1,
        output
    );
    // OpenXLA receives native pointers to our buffers
    // Reads weights and input, writes to output
    // All in-place, zero copy
    
    // Read results (no copy!)
    float result = output.getAtIndex(ValueLayout.JAVA_FLOAT, 0);
    System.out.println("Result: " + result);
}
```

---

## Common Patterns

### Pattern: Element-Wise Loop

```java
/**
 * Template for element-wise operations.
 * This pattern appears in almost all tensor libraries.
 */
static void elementwiseOp(
    MemorySegment a, 
    MemorySegment b, 
    MemorySegment out,
    FloatBinaryOperator op) {
    
    // Calculate number of elements
    int n = (int)(a.byteSize() / Float.BYTES);
    
    // Loop over elements
    for (int i = 0; i < n; i++) {
        float aVal = a.getAtIndex(ValueLayout.JAVA_FLOAT, i);
        float bVal = b.getAtIndex(ValueLayout.JAVA_FLOAT, i);
        float result = op.applyAsDouble(aVal, bVal);  // User provides operation
        out.setAtIndex(ValueLayout.JAVA_FLOAT, i, result);
    }
}

// Usage:
elementwiseOp(a, b, out, (x, y) -> x + y);      // Add
elementwiseOp(a, b, out, (x, y) -> x * y);      // Multiply
elementwiseOp(a, b, out, (x, y) -> Math.max(x, y)); // ReLU
```

### Pattern: 2D Matrix Operations

```java
/**
 * Generic 2D matrix operation.
 * Handles row-major layout (rows stored sequentially).
 */
static void matrix2DOp(
    MemorySegment matrix,
    int rows,
    int cols,
    FloatUnaryOperator op) {
    
    for (int r = 0; r < rows; r++) {
        for (int c = 0; c < cols; c++) {
            // Linear index = row * cols + col
            int index = r * cols + c;
            float val = matrix.getAtIndex(ValueLayout.JAVA_FLOAT, index);
            float result = op.applyAsFloat(val);
            matrix.setAtIndex(ValueLayout.JAVA_FLOAT, index, result);
        }
    }
}

// Usage:
matrix2DOp(m, 100, 100, x -> x * 2.0f);  // Double all values
matrix2DOp(m, 100, 100, x -> x > 0 ? x : 0.0f);  // ReLU
```

### Pattern: Copying Between Buffers

```java
// Copy from Java array to MemorySegment
float[] javaArray = {1.0f, 2.0f, 3.0f};
try (var arena = Arena.ofConfined()) {
    MemorySegment segment = arena.allocateArray(ValueLayout.JAVA_FLOAT, javaArray.length);
    
    // Method 1: Element-wise copy (slow, but explicit)
    for (int i = 0; i < javaArray.length; i++) {
        segment.setAtIndex(ValueLayout.JAVA_FLOAT, i, javaArray[i]);
    }
    
    // Method 2: Bulk copy (fast)
    MemorySegment.copy(javaArray, 0, segment, ValueLayout.JAVA_FLOAT, 0, javaArray.length);
}

// Copy from MemorySegment back to Java array
float[] result = new float[100];
MemorySegment.copy(segment, ValueLayout.JAVA_FLOAT, 0, result, 0, 100);
```

---

## Pitfalls & Solutions

### Pitfall 1: Accessing After Arena Closes

```java
// ❌ WRONG
MemorySegment dangling;
{
    var arena = Arena.ofConfined();
    dangling = arena.allocate(1024);
} // ← Arena closed, memory freed

dangling.setAtIndex(ValueLayout.JAVA_FLOAT, 0, 3.14f);  // ✗ Undefined!

// ✅ CORRECT
MemorySegment buffer;
try (var arena = Arena.ofConfined()) {
    buffer = arena.allocate(1024);
    // Use buffer within this scope
    buffer.setAtIndex(ValueLayout.JAVA_FLOAT, 0, 3.14f);
}
// Use buffer outside? NO - it's freed!
```

### Pitfall 2: Size Mismatch

```java
// ❌ WRONG
MemorySegment buf = arena.allocate(10 * Float.BYTES);  // 40 bytes
buf.setAtIndex(ValueLayout.JAVA_FLOAT, 20, 3.14f);     // ✗ Out of bounds!

// ✅ CORRECT
int numElements = (int)(buf.byteSize() / Float.BYTES);
if (index < 0 || index >= numElements) {
    throw new IndexOutOfBoundsException();
}
buf.setAtIndex(ValueLayout.JAVA_FLOAT, index, value);
```

### Pitfall 3: Type Mismatch

```java
// ❌ WRONG
MemorySegment buf = arena.allocate(10 * Integer.BYTES);  // Allocated for ints
buf.setAtIndex(ValueLayout.JAVA_FLOAT, 0, 3.14f);         // ✗ Reading as float!

// ✅ CORRECT
// If it's int data:
buf.setAtIndex(ValueLayout.JAVA_INT, 0, 42);
int val = buf.getAtIndex(ValueLayout.JAVA_INT, 0);

// If it's float data:
buf.setAtIndex(ValueLayout.JAVA_FLOAT, 0, 3.14f);
float val = buf.getAtIndex(ValueLayout.JAVA_FLOAT, 0);
```

### Pitfall 4: GC During Native Call

```java
// ❌ RISKY: Array might move during native call
int[] javaArray = new int[1000];
long arrayAddress = // ← Get address somehow
nativeFunction(arrayAddress);  // ← GC might move javaArray!

// ✅ SAFE: Off-heap memory stays put
try (var arena = Arena.ofConfined()) {
    MemorySegment buf = arena.allocateArray(ValueLayout.JAVA_INT, 1000);
    nativeFunction(buf.address());  // ← GC doesn't move off-heap
}
```

### Pitfall 5: Forgetting Arena Scope

```java
// ❌ COMMON MISTAKE
public class TensorProcessor {
    static void processData(float[] data) {
        // Arena created, but not closed in all paths
        var arena = Arena.ofConfined();
        MemorySegment buf = arena.allocate(data.length * Float.BYTES);
        
        // What if exception occurs here?
        // Arena never closes → memory leak
        
        if (data.length > 1_000_000) {
            throw new IllegalArgumentException("Too large");
            // ← Memory leaks here
        }
        
        // Forgot to call arena.close()
    }
}

// ✅ CORRECT: Try-with-resources ensures cleanup
public class TensorProcessor {
    static void processData(float[] data) {
        try (var arena = Arena.ofConfined()) {
            MemorySegment buf = arena.allocate(data.length * Float.BYTES);
            
            if (data.length > 1_000_000) {
                throw new IllegalArgumentException("Too large");
                // ← Memory freed automatically
            }
            
        } // ← Always called, even on exception
    }
}
```

---

## Best Practices Checklist

- ✅ Always use try-with-resources for Arena
- ✅ Use `Arena.ofConfined()` for single-threaded code
- ✅ Use `Arena.ofAuto()` for multi-threaded shared allocations
- ✅ Check buffer sizes before accessing
- ✅ Use `ValueLayout.JAVA_FLOAT` for consistency
- ✅ Document who owns each MemorySegment
- ✅ Test with -XX:+UnlockDiagnosticVMOptions -XX:NativeMemoryTracking=summary
- ✅ Profile memory usage for large-scale processing
- ✅ Add code comments explaining off-heap allocation decisions
- ❌ Don't access segments after Arena closes
- ❌ Don't mix ValueLayouts (don't read as float what you wrote as int)
- ❌ Don't forget try-with-resources

---

## Further Reading

- [JEP 454: Foreign Function & Memory API](https://openjdk.org/jeps/454)
- [OpenJDK Panama Project](https://github.com/openjdk/panama-foreign)
- [MemorySegment Javadoc](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/foreign/MemorySegment.html)
- [Arena Javadoc](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/foreign/Arena.html)
- [JavaJax Code Examples](./native-interop/src/test/java/org/javajax/native_interop/)
