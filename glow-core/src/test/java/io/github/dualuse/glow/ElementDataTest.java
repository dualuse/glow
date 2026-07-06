package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/** Verifies {@link ElementData}'s face sugar and automatic index-type selection. */
public class ElementDataTest {

    static int[] unpack(ElementData elements) {
        ByteBuffer data = elements.data();
        int[] indices = new int[elements.count()];
        for (int i = 0; i < indices.length; i++)
            indices[i] = elements.type() == GL_UNSIGNED_SHORT ? data.getShort() & 0xFFFF : data.getInt();
        return indices;
    }

    @Test
    public void quadExpandsToTwoTriangles() {
        ElementData elements = new ElementData().quad(0, 1, 2, 3);

        assertEquals(6, elements.count());
        assertArrayEquals(new int[]{ 0,1,2,  0,2,3 }, unpack(elements));
    }

    @Test
    public void polygonExpandsToTriangleFan() {
        ElementData elements = new ElementData().polygon(7, 8, 9, 10, 11);

        assertArrayEquals(new int[]{ 7,8,9,  7,9,10,  7,10,11 }, unpack(elements));
    }

    @Test
    public void faceAndRawIndicesAppendVerbatim() {
        ElementData elements = new ElementData().face(1, 2, 3).index(4, 5);

        assertEquals(5, elements.count());
        assertArrayEquals(new int[]{ 1,2,3,4,5 }, unpack(elements));
    }

    @Test
    public void indexTypeIsUnsignedShortWhileItFits() {
        assertEquals(GL_UNSIGNED_SHORT, new ElementData().face(0, 1, 0xFFFF).type());
    }

    @Test
    public void indexTypePromotesToUnsignedInt() {
        ElementData elements = new ElementData().face(0, 1, 0x10000);

        assertEquals(GL_UNSIGNED_INT, elements.type());
        assertArrayEquals(new int[]{ 0, 1, 0x10000 }, unpack(elements));
    }

    @Test
    public void packedBytesMatchTypeSize() {
        assertEquals(3 * Short.BYTES, new ElementData().face(0, 1, 2).data().remaining());
        assertEquals(3 * Integer.BYTES, new ElementData().face(0, 1, 0x10000).data().remaining());
    }

    @Test
    public void resetClearsEverything() {
        ElementData elements = new ElementData().quad(0, 1, 2, 0x10000).reset();

        assertEquals(0, elements.count());
        assertEquals(GL_UNSIGNED_SHORT, elements.type());  // promotion resets too
        assertEquals(0, elements.data().remaining());
    }

    @Test
    public void growthPreservesIndices() {
        ElementData elements = new ElementData();
        for (int i = 0; i < 1000; i++)
            elements.face(i, i + 1, i + 2);

        assertEquals(3000, elements.count());
        int[] unpacked = unpack(elements);
        assertEquals(0, unpacked[0]);
        assertEquals(999, unpacked[2997]);
        assertEquals(1001, unpacked[2999]);
    }
}