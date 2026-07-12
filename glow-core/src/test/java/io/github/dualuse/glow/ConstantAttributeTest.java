package io.github.dualuse.glow;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * Constant attributes — GL's "all vertices share one value" mechanism (disabled array + current
 * generic attribute value): registration is pure CPU, re-registration updates in place, and the
 * values reach GL exactly at draw time.
 */
public class ConstantAttributeTest {

    @Test
    public void registeringConstantsTouchesNoGL() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        new GLVertexAttrib(new VertexData().attrib2f(position, 0f, 0f))
                .constant3f(color, 1, 0, 0)
                .constant1f(new GLAttrib(2), 0.5);
    }

    @Test
    public void reRegistrationUpdatesInPlace() {
        GLAttrib color = new GLAttrib(1);
        GLVertexAttrib mesh = new GLVertexAttrib();

        mesh.constant3f(color, 1, 0, 0);
        mesh.constant3f(color, 0, 1, 0);   // the per-frame dynamic-constant pattern
        mesh.constant4f(color, 0, 0, 1, 1);

        assertEquals("one slot per attribute, updated in place", 1, mesh.registeredConstants());
    }

    @Test
    public void constantsReachGLExactlyAtDraw() {
        GLAttrib color = new GLAttrib(1);
        GLVertexAttrib mesh = new GLVertexAttrib().constant3f(color, 1, 0, 0);

        assertThrows(MissingProviderException.class, () -> mesh.drawArrays(GL_TRIANGLES, 0, 3));
    }

    @Test
    public void theWholeFamilyRegistersLikeVertexWriter() {
        GLAttrib a = new GLAttrib(0), b = new GLAttrib(1), c = new GLAttrib(2), d = new GLAttrib(3);
        GLVertexAttrib mesh = new GLVertexAttrib()
                .constant2fv(a, 0.1f, 0.2f)                 // fv: copied at registration
                .constant3ub(b, 0, 128, 255)                // ub: normalized to [0,1]
                .constant4ubv(c, (byte) 255, (byte) 0, (byte) 0, (byte) 255)
                .constant1f(d, 0.5);

        assertEquals(4, mesh.registeredConstants());
    }

    @Test
    public void arrayFormsRejectTooFewComponents() {
        GLAttrib color = new GLAttrib(1);
        GLVertexAttrib mesh = new GLVertexAttrib();

        assertThrows(IllegalArgumentException.class, () -> mesh.constant3fv(color, 1f, 0f));
        assertThrows(IllegalArgumentException.class, () -> mesh.constant2ubv(color, (byte) 1));
    }

    @Test
    public void primitivesChainConstantsFluently() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        GLPrimitives gl = new GLPrimitives(new VertexData())
                .position(position)
                .constant3f(color, 1, 0, 0);   // the old-school "set the color once" feel

        assertEquals(1, gl.registeredConstants());
    }
}
