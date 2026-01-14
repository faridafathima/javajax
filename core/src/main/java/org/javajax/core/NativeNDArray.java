package org.javajax.core;

import java.nio.FloatBuffer;
import java.util.Arrays;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.MemorySession;
import java.lang.foreign.ValueLayout;

/**
 * Off-heap NDArray using the Foreign Function & Memory API (JDK 26+ preview).
 *
 * This class intentionally keeps data off-heap in a MemorySegment so it can be
 * shared with native code (Panama / jextract) without allocating on the JVM heap.
 */
public final class NativeNDArray implements AutoCloseable {
    private final int[] shape;
    private final long length;
    private final MemorySession session;
    private final MemorySegment segment;
    private final Device device;

    public enum Device {
        CPU, GPU
    }

    private NativeNDArray(int[] shape, MemorySession session, MemorySegment segment, Device device) {
        this.shape = shape;
        this.length = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        this.session = session;
        this.segment = segment;
        this.device = device;
    }

    public static NativeNDArray allocate(int[] shape) {
        long len = Arrays.stream(shape).asLongStream().reduce(1L, (a,b)->a*b);
        long bytes = len * Float.BYTES;
        MemorySession session = MemorySession.openConfined();
        MemorySegment seg = MemorySegment.allocateNative(bytes, session);
        return new NativeNDArray(shape.clone(), session, seg, Device.CPU);
    }

    public static NativeNDArray wrap(int[] shape, MemorySegment segment, MemorySession session) {
        return new NativeNDArray(shape.clone(), session, segment, Device.CPU);
    }

    public int[] shape() { return shape.clone(); }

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
