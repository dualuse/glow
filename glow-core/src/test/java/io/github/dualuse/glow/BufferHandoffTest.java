package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The handoff contract of {@code GLBuffer.bufferData(VertexSource/ElementSource, Usage)}:
 * bytes, layout, and counts are copied into the buffer's own staging space at the call, so the
 * recorder can be reset and refilled immediately without disturbing what the buffer (and a VAO
 * wired to it) will use at bind time — and steady-state handoffs allocate nothing. All CPU-side:
 * these tests run against the throwing glam-api backend.
 */
public class BufferHandoffTest {

    @Test
    public void handoffSurvivesRecorderResetAndRefill() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);
        VertexData triangle = new VertexData()
                .attrib2f(position, 1, 2).attrib3f(color, 1, 0, 0)
                .attrib2f(position, 3, 4).attrib3f(color, 0, 1, 0)
                .attrib2f(position, 5, 6).attrib3f(color, 0, 0, 1);

        GLBuffer vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);

        triangle.reset();                          // the recorder moves on...
        triangle.attrib2f(position, 9, 9);         // ...and is refilled with something else

        assertEquals(3, vbo.stagedVertexCount());  // ...but the buffer kept the handoff
        int[] attribsSeen = { 0 };
        vbo.layout((attrib, dim, type, norm, stride, offset) -> {
            attribsSeen[0]++;
            assertEquals("5 interleaved floats", 20, stride);
        });
        assertEquals(2, attribsSeen[0]);

        ByteBuffer staged = vbo.stagedData();      // the ORIGINAL bytes, decoupled from the recorder
        assertEquals(3 * 5 * Float.BYTES, staged.remaining());
        assertEquals(1f, staged.getFloat(), 0f);
        assertEquals(2f, staged.getFloat(), 0f);
    }

    @Test
    public void elementHandoffSurvivesRecorderReset() {
        ElementData faces = new ElementData().quad(0, 1, 2, 3);
        GLBuffer ebo = new GLBuffer().bufferData(faces, GLBuffer.Usage.STATIC_DRAW);

        faces.reset();

        assertEquals(6, ebo.stagedElementCount());
        assertEquals(GL_UNSIGNED_SHORT, ebo.stagedElementType());
        assertEquals(6 * Short.BYTES, ebo.stagedData().remaining());
    }

    @Test
    public void steadyStateHandoffsReuseTheStagingSpace() {
        GLAttrib position = new GLAttrib(0);
        VertexData frame = new VertexData();
        GLBuffer vbo = new GLBuffer();

        frame.attrib2f(position, 0, 0).attrib2f(position, 1, 0).attrib2f(position, 0, 1);
        vbo.bufferData(frame, GLBuffer.Usage.STREAM_DRAW);
        int capacity = vbo.stagedData().capacity();

        for (int i = 1; i <= 3; i++) {             // the per-frame streaming pattern
            frame.reset();
            frame.attrib2f(position, i, i).attrib2f(position, 1, 0).attrib2f(position, 0, 1);
            vbo.bufferData(frame, GLBuffer.Usage.STREAM_DRAW);
        }

        assertEquals("same-size handoffs must reuse the staging space, not allocate",
                capacity, vbo.stagedData().capacity());
        assertEquals("the staging holds the latest handoff", 3f, vbo.stagedData().getFloat(), 0f);
    }

    @Test
    public void deletedBufferForgetsTheHandoff() {
        GLAttrib position = new GLAttrib(0);
        GLBuffer vbo = new GLBuffer().bufferData(
                new VertexData().attrib2f(position, 0, 0), GLBuffer.Usage.STATIC_DRAW);

        vbo.delete();

        assertEquals(0, vbo.stagedAttribs());
        assertEquals(0, vbo.stagedVertexCount());
        assertEquals(0, vbo.stagedElementCount());
    }
}
