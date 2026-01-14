package org.javajax.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class NDArrayTest {

    @Test
    public void testCreateAndShape() {
        int[] shape = {2,3};
        float[] data = new float[6];
        for (int i=0;i<6;i++) data[i] = i;
        NDArray a = NDArray.of(shape, data);
        assertArrayEquals(shape, a.shape());
        assertEquals(6, a.size());
    }
}
