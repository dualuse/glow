package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/** Verifies {@link VertexData}'s automatic layout inference — stride, offset, type, and count. */
public class VertexDataTest {

    static class Recorded {
        final GLAttrib attrib; final int dim, type, stride, offset; final boolean norm;
        Recorded(GLAttrib a, int dim, int type, boolean norm, int stride, int offset) {
            this.attrib = a; this.dim = dim; this.type = type; this.norm = norm; this.stride = stride; this.offset = offset;
        }
    }

    static List<Recorded> layoutOf(VertexData data) {
        List<Recorded> layouts = new ArrayList<>();
        data.layout((a, dim, type, norm, stride, offset) -> layouts.add(new Recorded(a, dim, type, norm, stride, offset)));
        return layouts;
    }

    @Test
    public void interleavedLayoutIsInferred() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        VertexData data = new VertexData()
                .attrib2f(position, 0f, 0f).attrib3f(color, 1f, 0f, 0f)
                .attrib2f(position, 1f, 0f).attrib3f(color, 0f, 1f, 0f)
                .attrib2f(position, 0f, 1f).attrib3f(color, 0f, 0f, 1f);

        assertEquals(3, data.count());
        assertEquals(3 * (2 + 3) * Float.BYTES, data.data().remaining()); // 3 vertices x 5 floats

        List<Recorded> layouts = layoutOf(data);
        assertEquals(2, layouts.size());

        Recorded pos = layouts.get(0), col = layouts.get(1);
        assertSame(position, pos.attrib);
        assertEquals(2, pos.dim);
        assertEquals(GL_FLOAT, pos.type);
        assertEquals(20, pos.stride);   // 5 floats between successive position writes
        assertEquals(0, pos.offset);

        assertSame(color, col.attrib);
        assertEquals(3, col.dim);
        assertEquals(20, col.stride);
        assertEquals(8, col.offset);    // colors start after the 2 position floats
    }

    @Test
    public void bulkWritesArePacked() {
        GLAttrib position = new GLAttrib(0);

        VertexData data = new VertexData()
                .attrib2fv(position, 0f,0f,  1f,0f,  0f,1f);   // one bulk write, 3 vertices

        assertEquals(3, data.count());

        Recorded pos = layoutOf(data).get(0);
        assertEquals(8, pos.stride);    // tightly packed vec2fs
        assertEquals(0, pos.offset);
    }

    @Test
    public void bulkFloatWritesLandInTheirSlots() {
        GLAttrib position = new GLAttrib(0);

        VertexData data = new VertexData().attrib2fv(position, 1f, 2f, 3f, 4f, 5f, 6f);

        assertEquals(3, data.count());
        ByteBuffer bytes = data.data();          // the bytes, not just the layout
        for (float expected : new float[]{1, 2, 3, 4, 5, 6})
            assertEquals(expected, bytes.getFloat(), 0f);
    }

    @Test
    public void bulkWriteExactlyFillingTheInitialCapacityDoesNotOverflow() {
        GLAttrib position = new GLAttrib(0);
        float[] sixteen = new float[16];         // 64 bytes — exactly the recorder's initial capacity
        for (int i = 0; i < sixteen.length; i++) sixteen[i] = i;

        VertexData data = new VertexData().attrib1fv(position, sixteen);

        assertEquals(16, data.count());
        ByteBuffer bytes = data.data();
        for (int i = 0; i < sixteen.length; i++)
            assertEquals(i, bytes.getFloat(), 0f);
    }

    @Test
    public void bulkAndSingleWritesInterleaveConsistently() {
        GLAttrib position = new GLAttrib(0);

        VertexData bulk = new VertexData().attrib2fv(position, 7f, 8f, 9f, 10f);
        VertexData singles = new VertexData().attrib2f(position, 7f, 8f).attrib2f(position, 9f, 10f);

        assertEquals(singles.data(), bulk.data()); // same bytes either way
    }

    @Test
    public void countIsTheCompleteVertexCount() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        VertexData data = new VertexData()
                .attrib2f(position, 0f, 0f).attrib3f(color, 1f, 0f, 0f)
                .attrib2f(position, 1f, 0f);                    // second vertex misses its color

        assertEquals(1, data.count());
    }

    @Test
    public void recordedBytesRoundTrip() {
        GLAttrib position = new GLAttrib(0);

        VertexData data = new VertexData().attrib2f(position, 0.5f, -1.5f);

        ByteBuffer bytes = data.data();
        assertEquals(0.5f, bytes.getFloat(), 0f);
        assertEquals(-1.5f, bytes.getFloat(), 0f);
    }

    @Test
    public void resetClearsDataAndLayout() {
        GLAttrib position = new GLAttrib(0);

        VertexData data = new VertexData().attrib2f(position, 1f, 2f);
        data.reset();

        assertEquals(0, data.count());
        assertEquals(0, data.data().remaining());
        assertTrue(layoutOf(data).isEmpty());
    }

    @Test
    public void growthPreservesRecordedData() {
        GLAttrib position = new GLAttrib(0);

        VertexData data = new VertexData();
        for (int i = 0; i < 1000; i++)                         // far beyond the initial capacity
            data.attrib2f(position, i, -i);

        assertEquals(1000, data.count());
        ByteBuffer bytes = data.data();
        for (int i = 0; i < 1000; i++) {
            assertEquals(i, bytes.getFloat(), 0f);
            assertEquals(-i, bytes.getFloat(), 0f);
        }
    }
}