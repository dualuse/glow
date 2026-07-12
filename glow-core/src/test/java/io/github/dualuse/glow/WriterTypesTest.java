package io.github.dualuse.glow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The widened {@code VertexWriter} type surface — d/us/ui next to the original f/ub: typed
 * recording round-trips, inferred layouts (type, normalized flag, stride), and the declared
 * counterparts. Convention: f/d record as-is, the unsigned families ub/us/ui are normalized
 * (integers map to [0,1]).
 */
public class WriterTypesTest {

    static class Recorded {
        final int dim, type, stride, offset; final boolean norm;
        Recorded(int dim, int type, boolean norm, int stride, int offset) {
            this.dim = dim; this.type = type; this.norm = norm; this.stride = stride; this.offset = offset;
        }
    }

    static List<Recorded> layoutOf(VertexData data) {
        List<Recorded> layouts = new ArrayList<>();
        data.layout((a, dim, type, norm, stride, offset) -> layouts.add(new Recorded(dim, type, norm, stride, offset)));
        return layouts;
    }

    @Test
    public void doublesRecordAndRoundTrip() {
        GLAttrib position = new GLAttrib(0);
        VertexData mesh = new VertexData()
                .attrib2d(position, 0.25, 0.5)
                .attrib2d(position, -1.0, 2.0);

        assertEquals(2, mesh.count());
        Recorded layout = layoutOf(mesh).get(0);
        assertEquals(GL_DOUBLE, layout.type);
        assertFalse("d records as-is, like f", layout.norm);
        assertEquals(2 * Double.BYTES, layout.stride);
        assertEquals(0.25, mesh.data().getDouble(0), 0.0);
        assertEquals(2.0, mesh.data().getDouble(3 * Double.BYTES), 0.0);
    }

    @Test
    public void unsignedShortsAreNormalized() {
        GLAttrib weight = new GLAttrib(0);
        VertexData mesh = new VertexData()
                .attrib2us(weight, 0, 65535)
                .attrib2us(weight, 32768, 1);

        assertEquals(2, mesh.count());
        Recorded layout = layoutOf(mesh).get(0);
        assertEquals(GL_UNSIGNED_SHORT, layout.type);
        assertTrue("us maps 0..65535 to [0,1], like the ub family", layout.norm);
        assertEquals(65535, mesh.data().getShort(2) & 0xFFFF);
    }

    @Test
    public void unsignedIntsRecordInBulk() {
        GLAttrib id = new GLAttrib(0);
        VertexData mesh = new VertexData().attrib3uiv(id, 1, 2, 3, 4, 5, 6);

        assertEquals(2, mesh.count());
        Recorded layout = layoutOf(mesh).get(0);
        assertEquals(GL_UNSIGNED_INT, layout.type);
        assertTrue(layout.norm);
        assertEquals(6, mesh.data().getInt(5 * Integer.BYTES));
    }

    @Test
    public void mixedTypesInterleave() {
        GLAttrib position = new GLAttrib(0), weight = new GLAttrib(1);
        VertexData mesh = new VertexData()
                .attrib2d(position, 0.0, 0.0).attrib2us(weight, 1, 2)
                .attrib2d(position, 1.0, 1.0).attrib2us(weight, 3, 4);

        assertEquals(2, mesh.count());
        List<Recorded> layouts = layoutOf(mesh);
        assertEquals("2×8 double bytes + 2×2 ushort bytes", 20, layouts.get(0).stride);
        assertEquals("the ushorts sit after the doubles", 16, layouts.get(1).offset);
    }

    @Test
    public void declaredCounterpartsGrowThePattern() {
        GLAttrib position = new GLAttrib(0), weight = new GLAttrib(1), id = new GLAttrib(2);
        VertexData mesh = new VertexData(DeclaredLayoutTest.window(2 * 32))
                .attrib2d(position).attrib2us(weight).attrib3ui(id);

        assertEquals("64 window bytes / (16+4+12)-byte pattern", 2, mesh.count());
        List<Recorded> layouts = layoutOf(mesh);
        assertEquals(32, layouts.get(0).stride);
        assertEquals(GL_DOUBLE, layouts.get(0).type);
        assertEquals(16, layouts.get(1).offset);
        assertEquals(20, layouts.get(2).offset);
    }
}
