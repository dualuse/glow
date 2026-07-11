package io.github.dualuse.glow;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The glBegin/glEnd scope of {@link GLPrimitives}: painting only between {@code begin()} and
 * {@code end()}, the classic vocabulary maps through the configured roles (unmapped roles throw
 * at the write), and the draw fires exactly at {@code end()}. Recording is pure CPU work against
 * the glam-api backend; only the {@code end()} draw reaches GL.
 */
public class GLPrimitivesTest {

    @Test
    public void paintingOutsideBeginThrows() {
        GLPrimitives gl = new GLPrimitives(new VertexData()).position(new GLAttrib(0));

        PrimitivePainter stale = gl.begin(GL_TRIANGLES);
        try { stale.end(); } catch (MissingProviderException drawn) { } // closes the scope (the draw throws under glam-api)

        assertThrows("a painter outside its scope is dead until the next begin()",
                IllegalStateException.class, () -> stale.vertex2f(0, 0));
    }

    @Test
    public void beginWhilePaintingThrows() {
        GLPrimitives gl = new GLPrimitives(new VertexData());
        gl.begin(GL_TRIANGLES);

        assertThrows("a forgotten end() must announce itself",
                IllegalStateException.class, () -> gl.begin(GL_TRIANGLES));
    }

    @Test
    public void endWithoutBeginThrows() {
        GLPrimitives gl = new GLPrimitives(new VertexData());
        PrimitivePainter painter = gl.begin(GL_TRIANGLES);
        try { painter.end(); } catch (RuntimeException ignored) { } // closes the scope

        assertThrows(IllegalStateException.class, painter::end);
    }

    @Test
    public void unmappedClassicRolesThrowAtTheWrite() {
        GLPrimitives gl = new GLPrimitives(new VertexData()).position(new GLAttrib(0)); // color unmapped

        PrimitivePainter painter = gl.begin(GL_TRIANGLES).vertex2f(0, 0);               // mapped: fine
        assertThrows(IllegalStateException.class, () -> painter.color3f(1, 0, 0));      // unmapped: loud
    }

    @Test
    public void classicVocabularyRecordsThroughTheMappings() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1), extra = new GLAttrib(2);
        VertexData store = new VertexData();
        GLPrimitives gl = new GLPrimitives(store).position(position).color(color);

        gl.begin(GL_TRIANGLES)
                .vertex2f(0, 0).color3f(1, 0, 0).attrib1f(extra, 9)  // classic + generic mix
                .vertex2f(1, 0).color3f(0, 1, 0).attrib1f(extra, 9)
                .vertex2f(0, 1).color3f(0, 0, 1).attrib1f(extra, 9);

        assertEquals(3, store.count());
        int[] seen = { 0 };
        store.layout((attrib, dim, type, norm, stride, offset) -> seen[0]++);
        assertEquals("position, color, and the extra attribute", 3, seen[0]);
    }

    @Test
    public void endingMidVertexThrows() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);
        GLPrimitives gl = new GLPrimitives(new VertexData()).position(position).color(color);

        PrimitivePainter painter = gl.begin(GL_TRIANGLES)
                .vertex2f(0, 0).color3f(1, 0, 0)
                .vertex2f(1, 0);                                     // color missing: mid-vertex

        assertThrows(IllegalStateException.class, painter::end);
    }

    @Test
    public void endDrawsImmediately() {
        GLPrimitives gl = new GLPrimitives(new VertexData()).position(new GLAttrib(0));

        PrimitivePainter painter = gl.begin(GL_TRIANGLES)            // recording touches no GL...
                .vertex2f(0, 0).vertex2f(1, 0).vertex2f(0, 1);

        assertThrows("...end() is the draw — glEnd semantics",
                MissingProviderException.class, painter::end);
    }

    @Test
    public void thePainterIsPreAllocatedAndReused() {
        GLPrimitives gl = new GLPrimitives(new VertexData()).position(new GLAttrib(0));

        PrimitivePainter first = gl.begin(GL_TRIANGLES);
        try { first.vertex2f(0, 0).vertex2f(1, 0).vertex2f(0, 1).end(); } catch (RuntimeException ignored) { }

        assertSame("one painter per GLPrimitives, revalidated by each begin()", first, gl.begin(GL_LINES));
    }
}
