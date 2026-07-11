package io.github.dualuse.glow;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The per-draw composition model of {@link GLVertexAttribPointers}: composing is pure CPU work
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

        new GLVertexAttribPointers(corners, colors)              // mixed VBO + client composition
                .elementArrayBuffer(new GLBuffer().bufferData(new ElementData().face(0, 1, 2), GLBuffer.Usage.STATIC_DRAW));
        new GLVertexArray(corners).elementArrayBuffer(new GLBuffer()); // the VAO commitment — still no GL
    }

    @Test
    public void anEmptyCompositionHasNothingToDraw() {
        assertEquals(0, new GLVertexAttribPointers().bindSources()); // no sources touch no GL
    }

    @Test
    public void bufferWithoutRecordedLayoutFailsLoudBeforeAnyGL() {
        GLBuffer raw = new GLBuffer().bufferData(64, GLBuffer.Usage.STATIC_DRAW);
        GLVertexAttribPointers mesh = new GLVertexAttribPointers(raw);

        assertThrows(IllegalStateException.class, () -> mesh.drawArrays(GL_TRIANGLES));
    }

    @Test
    public void drawElementsWithoutElementBufferFailsLoudBeforeAnyGL() {
        GLAttrib position = new GLAttrib(0);
        GLVertexAttribPointers mesh = new GLVertexAttribPointers(new VertexData().attrib2f(position, 0f, 0f));

        assertThrows(IllegalStateException.class, () -> mesh.drawElements(GL_TRIANGLES));
    }

    @Test
    public void clientIndicesUnderAVAOFailLoud() {
        GLBuffer vbo = new GLBuffer().bufferData(
                new VertexData().attrib2f(new GLAttrib(0), 0f, 0f), GLBuffer.Usage.STATIC_DRAW);

        assertThrows("a bound VAO would capture the element-buffer unbind",
                IllegalStateException.class,
                () -> new GLVertexArray(vbo).drawElements(GL_TRIANGLES, new ElementData().face(0, 1, 2)));
    }

    @Test
    public void drawingIsWhatTouchesGL() {
        GLAttrib position = new GLAttrib(0);
        VertexData triangle = new VertexData()
                .attrib2f(position, 0f, 0f).attrib2f(position, 1f, 0f).attrib2f(position, 0f, 1f);
        GLVertexAttribPointers mesh = new GLVertexAttribPointers(triangle);

        assertThrows(MissingProviderException.class, () -> mesh.drawArrays(GL_TRIANGLES));
        assertThrows(MissingProviderException.class,
                () -> mesh.drawElements(GL_TRIANGLES, new ElementData().face(0, 1, 2)));
    }
}
