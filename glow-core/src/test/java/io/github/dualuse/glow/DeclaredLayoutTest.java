package io.github.dualuse.glow;

import org.junit.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * Declared layouts over wrapped external memory (the {@code FileChannel.map} use case): the
 * value-less {@code attrib*}/{@code pad} calls declare the per-vertex pattern, the window is
 * snapshotted at wrap time, and the vertex count is how many times the pattern fits the window.
 * All pure CPU — a wrapped {@code VertexData} stays a data holder with zero GL.
 */
public class DeclaredLayoutTest {

    static ByteBuffer window(int bytes) {
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
    }

    static class Recorded {
        final GLAttrib attrib; final int dim, type, stride, offset;
        Recorded(GLAttrib a, int dim, int type, int stride, int offset) {
            this.attrib = a; this.dim = dim; this.type = type; this.stride = stride; this.offset = offset;
        }
    }

    static List<Recorded> layoutOf(VertexData data) {
        List<Recorded> layouts = new ArrayList<>();
        data.layout((a, dim, type, norm, stride, offset) -> layouts.add(new Recorded(a, dim, type, stride, offset)));
        return layouts;
    }

    @Test
    public void declaredLayoutOverWrappedMemory() {
        GLAttrib position = new GLAttrib(0), normal = new GLAttrib(1), texCoord = new GLAttrib(2);

        VertexData mesh = new VertexData(window(3 * 32))         // 3 vertices of 32 bytes
                .attrib3f(position).attrib3f(normal).attrib2f(texCoord);

        assertEquals(3, mesh.count());

        List<Recorded> layouts = layoutOf(mesh);
        assertEquals(3, layouts.size());
        assertEquals(32, layouts.get(0).stride);                 // the full declared pattern
        assertEquals(0,  layouts.get(0).offset);                 // position
        assertEquals(12, layouts.get(1).offset);                 // normal
        assertEquals(24, layouts.get(2).offset);                 // texCoord
        assertEquals(GL_FLOAT, layouts.get(0).type);

        assertEquals(3 * 32, mesh.data().remaining());
        assertTrue(mesh.data().isReadOnly());
    }

    @Test
    public void theWindowIsSnapshottedAtWrapTime() {
        GLAttrib position = new GLAttrib(0), normal = new GLAttrib(1);
        int n = 4;
        ByteBuffer mapped = window(2 * n * 12);                  // n vec3 positions, then n vec3 normals

        // slice one mapping into two packed views by re-positioning it between wraps
        VertexData positions = new VertexData(mapped.position(0).limit(n * 12)).attrib3f(position);
        VertexData normals   = new VertexData(mapped.position(n * 12).limit(2 * n * 12)).attrib3f(normal);

        assertEquals(n, positions.count());
        assertEquals(n, normals.count());

        mapped.position(0).limit(4);                             // mutating the source afterwards changes nothing
        assertEquals(n, positions.count());
        assertEquals(n * 12, positions.data().remaining());
    }

    @Test
    public void padGrowsTheDeclaredStride() {
        GLAttrib position = new GLAttrib(0), texCoord = new GLAttrib(1);

        VertexData mesh = new VertexData(window(2 * 32))
                .attrib3f(position).pad(3 * Float.BYTES).attrib2f(texCoord);

        List<Recorded> layouts = layoutOf(mesh);
        assertEquals(32, layouts.get(0).stride);                 // 3f + 12 pad bytes + 2f
        assertEquals(24, layouts.get(1).offset);                 // texCoord sits after the padding
        assertEquals(2, mesh.count());
    }

    @Test
    public void countFloorsThePartialTail() {
        VertexData mesh = new VertexData(window(100)).attrib3f(new GLAttrib(0)).attrib3f(new GLAttrib(1)).attrib2f(new GLAttrib(2));

        assertEquals("100 bytes / 32-byte pattern", 3, mesh.count());
    }

    @Test
    public void wrappedBuffersRejectWrites() {
        VertexData mesh = new VertexData(window(64));

        assertThrows(IllegalStateException.class, () -> mesh.attrib3f(new GLAttrib(0), 1f, 2f, 3f));
    }

    @Test
    public void modesDoNotMix() {
        GLAttrib position = new GLAttrib(0);

        VertexData recorded = new VertexData().attrib2f(position, 1f, 2f);
        assertThrows("declare on a recording", IllegalStateException.class, () -> recorded.attrib3f(new GLAttrib(1)));

        VertexData declaredInternal = new VertexData().attrib3f(position);
        assertThrows("record on a declared layout", IllegalStateException.class, () -> declaredInternal.attrib3f(position, 1f, 2f, 3f));

        assertThrows("declaring twice", IllegalStateException.class, () -> new VertexData(window(64)).attrib3f(position).attrib3f(position));
    }

    @Test
    public void declaredOnInternalStorageIsZeroFilled() {
        VertexData zeros = new VertexData().attrib3f(new GLAttrib(0)); // the internal 64-byte buffer as the window

        assertEquals(64 / 12, zeros.count());
        assertEquals(0f, zeros.data().getFloat(), 0f);                 // direct buffers start zeroed
    }

    @Test
    public void resetMakesAWrappedViewRedeclarable() {
        GLAttrib position = new GLAttrib(0);
        VertexData mesh = new VertexData(window(3 * 12)).attrib3f(position);
        assertEquals(3, mesh.count());

        mesh.reset();
        assertEquals(0, mesh.count());
        mesh.attrib2f(position);                                       // redeclared with another pattern
        assertEquals((3 * 12) / 8, mesh.count());

        assertThrows("still declaration-only after reset", IllegalStateException.class,
                () -> mesh.reset().attrib2f(position, 1f, 2f));
    }

    @Test
    public void wrappedMemoryHandsOffToAVBOLikeAnyRecording() {
        GLAttrib position = new GLAttrib(0);
        ByteBuffer mapped = window(2 * 8);
        mapped.putFloat(1f).putFloat(2f).putFloat(3f).putFloat(4f).position(0);

        VertexData mesh = new VertexData(mapped).attrib2f(position);
        GLBuffer vbo = new GLBuffer().bufferData(mesh, GLBuffer.Usage.STATIC_DRAW);

        assertEquals(2, vbo.stagedVertexCount());
        assertEquals(1f, vbo.stagedData().getFloat(), 0f);             // the mapped bytes, staged
    }

    @Test
    public void drawingWrappedMemoryTouchesGLOnlyAtDraw() {
        VertexData mesh = new VertexData(window(3 * 12)).attrib3f(new GLAttrib(0));

        assertThrows(MissingProviderException.class,
                () -> new GLVertexAttrib(mesh).drawArrays(GL_TRIANGLES));
    }

    @Test
    public void memoryMappedFileEndToEnd() throws IOException {
        Path file = Files.createTempFile("glow-vertices", ".bin");
        try {
            ByteBuffer vertices = window(3 * 8);                       // 3 vec2 positions
            vertices.putFloat(-0.5f).putFloat(-0.5f).putFloat(0.5f).putFloat(-0.5f).putFloat(0f).putFloat(0.5f).flip();
            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
                channel.write(vertices);
            }

            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
                ByteBuffer mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
                        .order(ByteOrder.nativeOrder());               // the wrap preserves this order

                VertexData mesh = new VertexData(mapped).attrib2f(new GLAttrib(0));

                assertEquals(3, mesh.count());
                assertEquals(-0.5f, mesh.data().getFloat(), 0f);       // reading straight out of the file
                assertEquals(8, layoutOf(mesh).get(0).stride);
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
