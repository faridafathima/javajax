package org.javajax.core;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.Arena;
import java.lang.foreign.ValueLayout;

/**
 * Off-heap NDArray using the Foreign Function & Memory API (JDK 26+ preview).
 *
 * This class intentionally keeps data off-heap in a MemorySegment so it can be
 * shared with native code (Panama / jextract) without allocating on the JVM heap.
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

    private NativeNDArray(int[] shape, MemorySegment shapeSegment, Arena session, MemorySegment segment, Device device) {
        this.shapeLength = shape.length;
        this.shapeSegment = shapeSegment;
        this.length = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        this.session = session;
        this.segment = segment;
        this.device = device;
    }

    public static NativeNDArray allocate(int[] shape) {
        long len = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        long bytes = len * Float.BYTES;
    Arena session = Arena.ofConfined();
    MemorySegment seg = session.allocate(bytes);
    MemorySegment shapeSeg = session.allocate((long)shape.length * Integer.BYTES);
        IntBuffer ib = shapeSeg.asByteBuffer().asIntBuffer();
        ib.put(shape);
        return new NativeNDArray(shape.clone(), shapeSeg, session, seg, Device.CPU);
    }

    public static NativeNDArray wrap(int[] shape, MemorySegment segment, Arena session) {
        MemorySegment shapeSeg = session.allocate((long)shape.length * Integer.BYTES);
        IntBuffer ib = shapeSeg.asByteBuffer().asIntBuffer();
        ib.put(shape);
        return new NativeNDArray(shape.clone(), shapeSeg, session, segment, Device.CPU);
    }

    public int[] shape() {
        int[] out = new int[shapeLength];
        IntBuffer ib = shapeSegment.asByteBuffer().asIntBuffer();
        ib.position(0);
        ib.get(out);
        return out;
    }

    public long length() { return length; }

    public Device device() { return device; }

    /**
     * Sets value at flat index.
     */
    public void set(long index, float value) {
        if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
        FloatBuffer fb = segment.asByteBuffer().asFloatBuffer();
        fb.put((int)index, value);
    }

    /**
     * Gets value at flat index.
     */
    public float get(long index) {
        if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
        FloatBuffer fb = segment.asByteBuffer().asFloatBuffer();
        return fb.get((int)index);
    }

    /**
     * Copies the off-heap contents into a new heap float[] array.
     */
    public float[] toArray() {
        float[] out = new float[(int)length];
        FloatBuffer fb = segment.asByteBuffer().asFloatBuffer();
        fb.position(0);
        fb.get(out);
        return out;
    }

    /**
     * Returns the underlying MemorySegment for native interop.
     * Callers must not close the returned session/segment; ownership remains with this object.
     */
    public MemorySegment segment() { return segment; }

    @Override
    public void close() {
        session.close();
    }
}
