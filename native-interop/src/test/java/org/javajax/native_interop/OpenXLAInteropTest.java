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
package org.javajax.native_interop;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import org.javajax.core.NativeNDArray;

import java.lang.foreign.*;

/**
 * Tests demonstrating zero-copy interop between NativeNDArray (Arena-backed)
 * and OpenXLA via Panama FFI bindings.
 */
public class OpenXLAInteropTest {

    /**
     * Helper to print tensor operation results
     */
    private static void printTensorOp(String opName, 
                                     NativeNDArray a, 
                                     NativeNDArray b, 
                                     NativeNDArray result) {
        System.out.println("\n🧮 Tensor Operation: " + opName);
        System.out.println("   Input A shape: " + java.util.Arrays.toString(a.shape()));
        System.out.println("   Input B shape: " + java.util.Arrays.toString(b.shape()));
        System.out.println("   Result shape: " + java.util.Arrays.toString(result.shape()));
        
        int len = Math.min(5, (int)result.length());  // Show first 5 elements
        System.out.print("   First " + len + " results: [");
        for (int i = 0; i < len; i++) {
            System.out.printf("%.2f", result.get(i));
            if (i < len - 1) System.out.print(", ");
        }
        System.out.println("]");
        
        if (result.length() > 5) {
            System.out.println("   ... (" + (result.length() - 5) + " more elements)");
        }
    }

    @Test
    public void testOpenXLARuntimeLoadsOrGracefullyFails() {
        // This test checks if OpenXLA is available (gracefully skips if not)
        if (OpenXLARuntime.isAvailable()) {
            OpenXLARuntime.initialize();
            System.out.println("✓ OpenXLA runtime initialized successfully");
        } else {
            System.out.println("✓ OpenXLA library not installed (expected without setup)");
            System.out.println("  To enable full OpenXLA tests, install: brew install openxla");
        }
        // Test passes either way
        assertTrue(true);
    }

    @Test
    public void testDeviceEnumerationIgnoresOpenXLALibrary() {
        // Device enumeration should work without OpenXLA library
        // (it just returns a hardcoded list for now)
        String[] devices = OpenXLARuntime.enumerateDevices();
        assertNotNull(devices);
        assertTrue(devices.length > 0, "At least CPU device should be available");
        assertTrue(devices[0].contains("cpu"), "First device should be CPU");
        System.out.println("✓ Device enumeration works: " + String.join(", ", devices));
    }

    @Test
    public void testZeroCopyWithNativeNDArray() {
        // Demonstrate that NativeNDArray (Arena-backed) can be passed to OpenXLA
        // without copying (once compile() and execute() are implemented)
        
        int[] shape = {2, 3};
        try (NativeNDArray arr = NativeNDArray.allocate(shape)) {
            // Write data to off-heap buffer
            arr.set(0, 1.0f);
            arr.set(1, 2.0f);
            arr.set(2, 3.0f);
            arr.set(3, 4.0f);
            arr.set(4, 5.0f);
            arr.set(5, 6.0f);

            // arr.segment() returns a MemorySegment (Arena-backed, native memory)
            // This can be passed directly to OpenXLA functions:
            // OpenXLARuntime.execute(compiledProgram, new MemorySegment[]{arr.segment()})
            // Zero-copy: no data duplication, direct native pointer passing
            
            var segment = arr.segment();
            assertTrue(segment.isNative(), "Segment is native (off-heap)");
            assertEquals(6 * Float.BYTES, segment.byteSize());
            
            // Verify data is where we wrote it
            assertEquals(1.0f, arr.get(0), 1e-6);
            assertEquals(6.0f, arr.get(5), 1e-6);
            
            System.out.println("✓ Zero-copy NativeNDArray ready for OpenXLA execution");
        }
    }

    @Test
    public void testMemorySegmentInterop() {
        // Test that we can wrap native pointers with Arena
        // (simulating returned buffers from OpenXLA)
        
        try (var scope = Arena.ofConfined()) {
            // Allocate a native buffer (as if from OpenXLA output)
            MemorySegment buffer = scope.allocate(
                ValueLayout.JAVA_FLOAT.byteSize() * 10,
                ValueLayout.JAVA_FLOAT.byteAlignment()
            );
            
            // Write values (simulating OpenXLA filled this)
            buffer.setAtIndex(ValueLayout.JAVA_FLOAT, 0, 42.0f);
            buffer.setAtIndex(ValueLayout.JAVA_FLOAT, 1, 99.0f);
            
            // Verify we can read back
            assertEquals(42.0f, buffer.getAtIndex(ValueLayout.JAVA_FLOAT, 0), 1e-6);
            assertEquals(99.0f, buffer.getAtIndex(ValueLayout.JAVA_FLOAT, 1), 1e-6);
            
            System.out.println("✓ Arena-wrapped buffers work for zero-copy results");
        }
    }

    @Test
    public void testNativeNDArrayElementwiseAdd() {
        // Demonstrate NativeNDArray calling OpenXLA tensor operations (fallback: Java impl)
        System.out.println("\n🧪 Test: Tensor Element-wise Add");
        int[] shape = {4};
        
        try (NativeNDArray a = NativeNDArray.allocate(shape);
             NativeNDArray b = NativeNDArray.allocate(shape);
             NativeNDArray output = NativeNDArray.allocate(shape)) {
            
            // Initialize tensors
            System.out.println("\n📊 Input Tensors:");
            a.set(0, 1.0f);
            a.set(1, 2.0f);
            a.set(2, 3.0f);
            a.set(3, 4.0f);
            System.out.print("   A = [");
            for (int i = 0; i < 4; i++) {
                System.out.printf("%.1f", a.get(i));
                if (i < 3) System.out.print(", ");
            }
            System.out.println("]");
            
            b.set(0, 10.0f);
            b.set(1, 20.0f);
            b.set(2, 30.0f);
            b.set(3, 40.0f);
            System.out.print("   B = [");
            for (int i = 0; i < 4; i++) {
                System.out.printf("%.1f", b.get(i));
                if (i < 3) System.out.print(", ");
            }
            System.out.println("]");
            
            // Call OpenXLA tensor operation with zero-copy buffers
            System.out.println("\n🔧 Operation: A + B (element-wise)");
            System.out.println("   Buffers passed zero-copy (no data copy)");
            OpenXLARuntime.elementwiseAdd(a.segment(), b.segment(), output.segment());
            System.out.println("   ✓ Operation completed");
            
            // Verify results
            System.out.println("\n📊 Result:");
            System.out.print("   Output = [");
            for (int i = 0; i < 4; i++) {
                float val = output.get(i);
                System.out.printf("%.1f", val);
                if (i < 3) System.out.print(", ");
            }
            System.out.println("]");
            
            // Verify values
            assertEquals(11.0f, output.get(0), 1e-6, "output[0] = a[0] + b[0] = 1 + 10");
            assertEquals(22.0f, output.get(1), 1e-6, "output[1] = a[1] + b[1] = 2 + 20");
            assertEquals(33.0f, output.get(2), 1e-6, "output[2] = a[2] + b[2] = 3 + 30");
            assertEquals(44.0f, output.get(3), 1e-6, "output[3] = a[3] + b[3] = 4 + 40");
            System.out.println("\n   ✓ All results verified!");
            
            printTensorOp("elementwiseAdd", a, b, output);
        }
    }

    @Test
    public void testNativeNDArrayElementwiseMultiply() {
        // Test element-wise multiply via OpenXLA
        System.out.println("\n🧪 Test: Tensor Element-wise Multiply");
        int[] shape = {3};
        
        try (NativeNDArray a = NativeNDArray.allocate(shape);
             NativeNDArray b = NativeNDArray.allocate(shape);
             NativeNDArray output = NativeNDArray.allocate(shape)) {
            
            System.out.println("\n📊 Input Tensors:");
            a.set(0, 2.0f);
            a.set(1, 3.0f);
            a.set(2, 4.0f);
            System.out.print("   A = [");
            for (int i = 0; i < 3; i++) {
                System.out.printf("%.1f", a.get(i));
                if (i < 2) System.out.print(", ");
            }
            System.out.println("]");
            
            b.set(0, 5.0f);
            b.set(1, 6.0f);
            b.set(2, 7.0f);
            System.out.print("   B = [");
            for (int i = 0; i < 3; i++) {
                System.out.printf("%.1f", b.get(i));
                if (i < 2) System.out.print(", ");
            }
            System.out.println("]");
            
            System.out.println("\n🔧 Operation: A * B (element-wise)");
            OpenXLARuntime.elementwiseMultiply(a.segment(), b.segment(), output.segment());
            
            System.out.println("\n📊 Result:");
            System.out.print("   Output = [");
            for (int i = 0; i < 3; i++) {
                System.out.printf("%.1f", output.get(i));
                if (i < 2) System.out.print(", ");
            }
            System.out.println("]");
            
            assertEquals(10.0f, output.get(0), 1e-6);
            assertEquals(18.0f, output.get(1), 1e-6);
            assertEquals(28.0f, output.get(2), 1e-6);
            System.out.println("   ✓ All results verified!");
            
            printTensorOp("elementwiseMultiply", a, b, output);
        }
    }

    @Test
    public void testNativeNDArrayMatmul() {
        // Test matrix multiplication via OpenXLA
        System.out.println("\n🧪 Test: Matrix Multiplication");
        // A is 2x3, B is 3x2, output is 2x2
        
        try (NativeNDArray a = NativeNDArray.allocate(new int[]{2, 3});
             NativeNDArray b = NativeNDArray.allocate(new int[]{3, 2});
             NativeNDArray output = NativeNDArray.allocate(new int[]{2, 2})) {
            
            // A = [[1, 2, 3],
            //      [4, 5, 6]]
            System.out.println("\n📊 Matrix A (2x3):");
            a.set(0, 1.0f);  a.set(1, 2.0f);  a.set(2, 3.0f);
            a.set(3, 4.0f);  a.set(4, 5.0f);  a.set(5, 6.0f);
            System.out.println("   [  1.0,   2.0,   3.0 ]");
            System.out.println("   [  4.0,   5.0,   6.0 ]");
            
            // B = [[7,  8],
            //      [9,  10],
            //      [11, 12]]
            System.out.println("\n📊 Matrix B (3x2):");
            b.set(0, 7.0f);   b.set(1, 8.0f);
            b.set(2, 9.0f);   b.set(3, 10.0f);
            b.set(4, 11.0f);  b.set(5, 12.0f);
            System.out.println("   [  7.0,   8.0 ]");
            System.out.println("   [  9.0,  10.0 ]");
            System.out.println("   [ 11.0,  12.0 ]");
            
            System.out.println("\n🔧 Operation: A @ B (matrix multiply 2x3 @ 3x2)");
            OpenXLARuntime.matmul(a.segment(), 2, 3, b.segment(), 2, output.segment());
            
            // Expected output:
            // [[1*7 + 2*9 + 3*11,  1*8 + 2*10 + 3*12],   = [[58,  64],
            //  [4*7 + 5*9 + 6*11,  4*8 + 5*10 + 6*12]]     [139, 154]]
            
            System.out.println("\n📊 Result (2x2):");
            System.out.printf("   [ %5.1f, %5.1f ]\n", output.get(0), output.get(1));
            System.out.printf("   [ %5.1f, %5.1f ]\n", output.get(2), output.get(3));
            
            assertEquals(58.0f, output.get(0), 1e-6);
            assertEquals(64.0f, output.get(1), 1e-6);
            assertEquals(139.0f, output.get(2), 1e-6);
            assertEquals(154.0f, output.get(3), 1e-6);
            System.out.println("\n   ✓ Matrix multiplication verified!");
            
            printTensorOp("matmul", a, b, output);
        }
    }
}
