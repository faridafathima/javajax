package org.javajax.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Using Arena-backed NativeNDArray; tests allocate via NativeNDArray.allocate()

public class NativeNDArrayTest {

    @Test
    public void testAllocateWriteReadAndClose() {
        int[] shape = {2,3};
        try (NativeNDArray a = NativeNDArray.allocate(shape)) {
            assertEquals(6, a.length());
            for (int i = 0; i < a.length(); i++) {
                a.set(i, (float)i * 1.5f);
            }
            for (int i = 0; i < a.length(); i++) {
                assertEquals((float)i * 1.5f, a.get(i), 1e-6);
            }
            float[] arr = a.toArray();
            assertEquals(6, arr.length);
            assertEquals(0.0f, arr[0], 1e-6);
            assertEquals(1.5f, arr[1], 1e-6);
        }
    }
}
