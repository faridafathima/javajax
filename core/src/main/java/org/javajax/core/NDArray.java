package org.javajax.core;

import java.util.Arrays;

public final class NDArray {
    private final int[] shape;
    private final float[] data;
    private final Device device;

    public enum Device {
        CPU, GPU
    }

    private NDArray(int[] shape, float[] data, Device device) {
        this.shape = shape;
        this.data = data;
        this.device = device;
    }

    public static NDArray of(int[] shape, float[] data) {
        if (Arrays.stream(shape).reduce(1, (a,b)->a*b) != data.length) {
            throw new IllegalArgumentException("Shape does not match data length");
        }
        return new NDArray(shape.clone(), data.clone(), Device.CPU);
    }

    public int[] shape() { return shape.clone(); }

    public float[] data() { return data.clone(); }

    public Device device() { return device; }

    public int size() { return data.length; }
}
