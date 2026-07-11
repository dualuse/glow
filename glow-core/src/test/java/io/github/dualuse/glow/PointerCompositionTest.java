package io.github.dualuse.glow;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The per-draw composition model of {@link GLVertexAttribPointer}: composing is pure CPU work
 * (all GL lives in the composition class — the data holders hold none), and misuse fails loud
 * before any GL call.
 */
public class PointerCompositionTest {

    @Test
    public void composingTouchesNoGL() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        GLBuffer corners = new GLBuffer().bufferData(
                new VertexData().attrib2f(position, 0f, 0f), GLBuffer.Usage.STATIC_DRAW);
        VertexData colors = new VertexData().attrib3f(color, 1f, 0f, 0f);

        new GLVertexAttribPointer(corners, colors)              // mixed VBO + client composition
                .elementArrayBuffer(new GLBuffer().bufferData(new ElementData().face(0, 1, 2), GLBuffer.Usage.STATIC_DRAW));
        new GLVertexArray(corners).elementArrayBuffer(new GLBuffer()); // the VAO commitment — still no GL
    }

    @Test
    public void anEmptyCompositionHasNothingToDraw() {
        assertEquals(0, new GLVertexAttribPointer().bindSources()); // no sources touch no GL
    }

    @Test
    public void bufferWithoutRecordedLayoutFailsLoudBeforeAnyGL() {
        GLBuffer raw = new GLBuffer().bufferData(64, GLBuffer.Usage.STATIC_DRAW);
        GLVertexAttribPointer mesh = new GLVertexAttribPointer(raw);

        assertThrows(IllegalStateException.class, () -> mesh.drawArrays(GL_TRIANGLES));
    }

    @Test
    public void drawElementsWithoutElementBufferFailsLoudBeforeAnyGL() {
        GLAttrib position = new GLAttrib(0);
        GLVertexAttribPointer mesh = new GLVertexAttribPointer(new VertexData().attrib2f(position, 0f, 0f));

        assertThrows(IllegalStateException.class, () -> mesh.drawElements(GL_TRIANGLES));
    }

    // Note: "client indices under a VAO" needs no runtime test anymore — GLVertexArray is a
    // GLDrawable sibling of GLVertexAttribPointer and simply has no drawElements(mode,
    // ElementSource): the type system rules the combination out at compile time.

    @Test
    public void drawingIsWhatTouchesGL() {
        GLAttrib position = new GLAttrib(0);
        VertexData triangle = new VertexData()
                .attrib2f(position, 0f, 0f).attrib2f(position, 1f, 0f).attrib2f(position, 0f, 1f);
        GLVertexAttribPointer mesh = new GLVertexAttribPointer(triangle);

        assertThrows(MissingProviderException.class, () -> mesh.drawArrays(GL_TRIANGLES));
        assertThrows(MissingProviderException.class,
                () -> mesh.drawElements(GL_TRIANGLES, new ElementData().face(0, 1, 2)));
    }
}
