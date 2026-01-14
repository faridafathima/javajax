/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.javajax.core;

import java.util.Arrays;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.Arena;
import java.lang.foreign.ValueLayout;

/**
 * Off-heap NDArray using the Foreign Function & Memory API (JDK 26+ preview).
 *
 * This class intentionally keeps data off-heap in a MemorySegment so it can be
 * shared with native code (Panama / jextract) without allocating on the JVM heap.
 * 
 * Key Design Decisions:
 * 1. Uses Arena API for lifetime management - memory is freed when Arena closes
 * 2. Shape metadata stored off-heap to avoid heap allocations for metadata
 * 3. Direct MemorySegment access (no FloatBuffer wrappers) for zero GC overhead
 * 4. Supports Arena.ofConfined() for single-threaded access (safe and fast)
 * 
 * Memory Layout:
 * ┌─────────────────────────────────────────────┐
 * │ shapeSegment (off-heap)                     │
 * │ ┌─────┬─────┬─────┐                         │
 * │ │ 2   │ 3   │ pad │ Shape metadata (2x3)   │
 * │ └─────┴─────┴─────┘                         │
 * ├─────────────────────────────────────────────┤
 * │ segment (off-heap, MemorySegment)           │
 * │ ┌─────┬─────┬─────┬─────┬─────┬─────┐      │
 * │ │1.0f │2.0f │3.0f │4.0f │5.0f │6.0f │      │
 * │ └─────┴─────┴─────┴─────┴─────┴─────┘      │
 * │ Data stored as floats (4 bytes each)        │
 * └─────────────────────────────────────────────┘
 * 
 * This layout is directly compatible with C/C++ arrays via Panama FFI:
 * - No copying needed when passing to OpenXLA
 * - C code receives native pointers to our off-heap buffers
 */
public final class NativeNDArray implements AutoCloseable {
    // shape metadata stored off-heap to avoid heap allocations for metadata
    private final MemorySegment shapeSegment;
    private final int shapeLength;
    private final long length;
    private final Arena session;
    private final MemorySegment segment;
    private final Device device;

    public enum Device {
        CPU, GPU
    }

    /**
     * Private constructor. Use allocate() or wrap() to create instances.
     * 
     * @param shape the array dimensions (stored on heap for convenience)
     * @param shapeSegment off-heap shape metadata (owned by session)
     * @param session the Arena managing lifetime of both segments
     * @param segment off-heap data buffer (owned by session)
     * @param device target device (CPU or GPU)
     */
     private NativeNDArray(
            int[] shape,
            MemorySegment shapeSegment,
            Arena session,
            MemorySegment segment,
            Device device
    ) {
        this.shapeLength = shape.length;
        this.shapeSegment = shapeSegment;
        this.length = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        this.session = session;
        this.segment = segment;
        this.device = device;
    }

    /**
     * Allocate a new NativeNDArray with given shape.
     * 
     * Memory Allocation Strategy:
     * 1. Calculate total elements: prod(shape) → stored in this.length
     * 2. Calculate bytes needed: length * Float.BYTES (4 bytes per float)
     * 3. Create Arena.ofConfined() → auto-cleanup when try-with-resources closes
     * 4. Allocate two MemorySegments from the Arena:
     *    a) shapeSegment: stores shape metadata (shape.length * 4 bytes)
     *    b) segment: stores float data (length * 4 bytes)
     * 5. Write shape values using setAtIndex (zero allocation, direct write)
     * 
     * Why Arena.ofConfined()?
     * - Thread-confined scope (single-threaded, safe without locks)
     * - Automatic deallocation when Arena.close() is called
     * - Works with try-with-resources for automatic cleanup
     * 
     * Example:
     * try (var arr = NativeNDArray.allocate(new int[]{1000, 1000})) {
     *     // Use arr...
     * } // Memory freed automatically
     * 
     * @param shape array dimensions (e.g., [2, 3] for 2x3 matrix)
     * @return new NativeNDArray with off-heap storage
     * @throws OutOfMemoryError if allocation exceeds available memory
     */
    public static NativeNDArray allocate(int[] shape) {
        long len = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        long bytes = len * Float.BYTES;
        Arena session = Arena.ofConfined();
        MemorySegment seg = session.allocate(bytes);
        MemorySegment shapeSeg = session.allocate((long)shape.length * Integer.BYTES);
        
        // Write shape metadata directly to off-heap memory (no buffer allocation)
        for (int i = 0; i < shape.length; i++) {
            shapeSeg.setAtIndex(ValueLayout.JAVA_INT, i, shape[i]);
        }
        
        return new NativeNDArray(shape.clone(), shapeSeg, session, seg, Device.CPU);
    }

    public static NativeNDArray wrap(int[] shape, MemorySegment segment, Arena session) {
        MemorySegment shapeSeg = session.allocate((long)shape.length * Integer.BYTES);
        
        // Write shape metadata directly to off-heap memory (no buffer allocation)
        for (int i = 0; i < shape.length; i++) {
            shapeSeg.setAtIndex(ValueLayout.JAVA_INT, i, shape[i]);
        }
        
        return new NativeNDArray(shape.clone(), shapeSeg, session, segment, Device.CPU);
    }

    public int[] shape() {
        int[] out = new int[shapeLength];
        for (int i = 0; i < shapeLength; i++) {
            out[i] = shapeSegment.getAtIndex(ValueLayout.JAVA_INT, i);
        }
        return out;
    }

    public long length() { return length; }

    public Device device() { return device; }

    /**
     * Sets value at flat index (zero-copy, no GC allocation).
     * 
     * Direct Memory Access:
     * - segment.setAtIndex(ValueLayout.JAVA_FLOAT, index, value)
     * - Writes directly to off-heap memory at byte offset: index * Float.BYTES
     * - No wrapper allocation (compare to FloatBuffer approach which allocated on heap)
     * - Safe because MemorySegment checks bounds and alignment
     * 
     * Why not use FloatBuffer?
     * FloatBuffer fb = segment.asByteBuffer().asFloatBuffer();  // ← allocates wrapper
     * fb.put(index, value);
     * This creates TWO heap objects (ByteBuffer + FloatBuffer) per operation!
     * 
     * With direct access:
     * segment.setAtIndex(ValueLayout.JAVA_FLOAT, index, value);  // ← no allocation
     * Single CPU instruction, no GC pressure
     * 
     * @param index position in flat array (0 to length-1)
     * @param value float value to store
     * @throws IndexOutOfBoundsException if index < 0 or index >= length
     */
    public void set(long index, float value) {
        if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
        segment.setAtIndex(ValueLayout.JAVA_FLOAT, index, value);
    }

    /**
     * Gets value at flat index (zero-copy, no GC allocation).
     * 
     * Direct Memory Read:
     * - segment.getAtIndex(ValueLayout.JAVA_FLOAT, index)
     * - Reads directly from off-heap memory at byte offset: index * Float.BYTES
     * - No intermediate objects created
     * - Extremely fast for bulk operations (loops can be optimized by JIT)
     * 
     * Performance Characteristics:
     * - Time: ~1-2 nanoseconds (direct CPU memory load)
     * - GC Cost: 0 (no allocations)
     * - Scalability: Linear, no GC pauses even with 1B+ element arrays
     * 
     * @param index position in flat array (0 to length-1)
     * @return float value at index
     * @throws IndexOutOfBoundsException if index < 0 or index >= length
     */
    public float get(long index) {
        if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
        return segment.getAtIndex(ValueLayout.JAVA_FLOAT, index);
    }

    /**
     * Copies the off-heap contents into a new heap float[] array.
     */
    public float[] toArray() {
        float[] out = new float[(int)length];
        for (int i = 0; i < length; i++) {
            out[i] = segment.getAtIndex(ValueLayout.JAVA_FLOAT, i);
        }
        return out;
    }

    /**
     * Returns the underlying MemorySegment for native interop.
     * 
     * Zero-Copy Memory Sharing with Native Code:
     * When you need to pass this array to native C/C++ code (e.g., OpenXLA):
     * 
     *   MemorySegment seg = arr.segment();
     *   // Pass seg to OpenXLARuntime.execute(program, new MemorySegment[]{seg})
     * 
     * The C code receives a native pointer to arr's data:
     *   void* data_ptr = (float*)seg.address();
     *   float value = data_ptr[0];  // ← direct access, no copy
     * 
     * This is the fundamental advantage of Arena-backed MemorySegments:
     * - No serialization/deserialization overhead
     * - No data copying between Java and C
     * - C code can read/write directly to Java's off-heap buffers
     * - Typical C binding overhead: ~50-100ns (vs JNI: 500ns-1us)
     * 
     * Caller Responsibility:
     * - The returned MemorySegment is still owned by this NativeNDArray
     * - Do NOT close the session while holding references to segment()
     * - If you need independent ownership, use toArray() to copy to heap
     * 
     * @return the underlying MemorySegment (off-heap buffer)
     */
    public MemorySegment segment() { return segment; }

    @Override
    public void close() {
        session.close();
    }
}
