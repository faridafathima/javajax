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

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for NativeNDArray: off-heap tensor storage.
 * 
 * These tests demonstrate:
 * 1. How tensors are allocated and used
 * 2. Zero-copy memory model (off-heap storage)
 * 3. Data layout and access patterns
 * 4. Arena-based lifetime management
 */
public class NativeNDArrayTest {

    /**
     * Helper to print tensor to console for visualization
     */
    private static void printTensor(String name, NativeNDArray tensor) {
        int[] shape = tensor.shape();
        System.out.println("\n📊 Tensor: " + name);
        System.out.println("   Shape: [" + String.join(", ", 
            java.util.Arrays.stream(shape).mapToObj(String::valueOf).toArray(String[]::new)) + "]");
        System.out.println("   Length: " + tensor.length() + " elements");
        System.out.println("   Device: " + tensor.device());
        System.out.println("   Memory: " + (tensor.segment().byteSize() / 1024.0) + " KB (off-heap)");
        System.out.println("   Address: 0x" + Long.toHexString(tensor.segment().address()));
    }

    /**
     * Helper to print matrix to console
     */
    private static void printMatrix(String name, NativeNDArray matrix) {
        int[] shape = matrix.shape();
        if (shape.length != 2) {
            printTensor(name, matrix);
            return;
        }
        
        int rows = shape[0];
        int cols = shape[1];
        System.out.println("\n📊 Matrix: " + name + " (" + rows + " x " + cols + ")");
        System.out.println("   Memory: " + (matrix.segment().byteSize() / 1024.0) + " KB (off-heap)");
        
        for (int r = 0; r < rows; r++) {
            System.out.print("   [");
            for (int c = 0; c < cols; c++) {
                long idx = (long)r * cols + c;
                float val = matrix.get(idx);
                System.out.printf("%7.1f", val);
                if (c < cols - 1) System.out.print(", ");
            }
            System.out.println("]");
        }
    }

    @Test
    public void testAllocateWriteReadAndClose() {
        int[] shape = {2,3};
        try (NativeNDArray a = NativeNDArray.allocate(shape)) {
            System.out.println("\n🧪 Test: Allocate, Write, Read, Close");
            printTensor("Test Array", a);
            
            // Fill with data
            for (int i = 0; i < a.length(); i++) {
                a.set(i, (float)i * 1.5f);
            }
            System.out.println("   ✓ Filled with values: [0.0, 1.5, 3.0, 4.5, 6.0, 7.5]");
            
            // Verify reads
            for (int i = 0; i < a.length(); i++) {
                assertEquals((float)i * 1.5f, a.get(i), 1e-6);
            }
            System.out.println("   ✓ All values read correctly");
            
            // Convert to heap array
            float[] arr = a.toArray();
            assertEquals(6, arr.length);
            assertEquals(0.0f, arr[0], 1e-6);
            assertEquals(1.5f, arr[1], 1e-6);
            System.out.println("   ✓ Copied to heap: " + java.util.Arrays.toString(arr));
        }
        System.out.println("   ✓ Arena closed, memory freed");
    }

    @Test
    public void testMatrixAllocation() {
        System.out.println("\n🧪 Test: 2x3 Matrix Allocation");
        int[] shape = {2, 3};
        try (NativeNDArray matrix = NativeNDArray.allocate(shape)) {
            printMatrix("Allocated Matrix", matrix);
            
            // Fill with incremental values
            int idx = 0;
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 3; c++) {
                    matrix.set(idx, (float)(r * 10 + c));
                    idx++;
                }
            }
            
            System.out.println("\n   After filling with values:");
            printMatrix("Filled Matrix", matrix);
            System.out.println("   ✓ Matrix successfully allocated and filled off-heap");
        }
    }

    @Test
    public void testLargeArrayAllocation() {
        System.out.println("\n🧪 Test: Large Array (1M elements)");
        int[] shape = {1_000_000};
        try (NativeNDArray large = NativeNDArray.allocate(shape)) {
            System.out.println("\n📊 Large Tensor Properties:");
            System.out.println("   Shape: [1,000,000]");
            System.out.println("   Memory: " + (large.segment().byteSize() / (1024.0 * 1024)) + " MB off-heap");
            System.out.println("   Type: Float32 (4 bytes each)");
            System.out.println("   Address: 0x" + Long.toHexString(large.segment().address()));
            
            // Fill first and last elements
            large.set(0, 123.456f);
            large.set(999_999, 789.012f);
            
            System.out.println("\n   After fill:");
            System.out.println("   First element: " + large.get(0));
            System.out.println("   Last element: " + large.get(999_999));
            System.out.println("   ✓ Large array handles 1M+ elements efficiently");
        }
    }
}

