package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ReadOnlyBufferException;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.*;

/**
 * The no-silent-failure guardrails: misuse must announce itself with a clear exception instead
 * of quietly producing invalid GL calls, corrupt layouts, or shared-state mutation. All of these
 * run against the throwing glam-api backend — every guard fires <em>before</em> any GL call.
 */
public class GuardrailsTest {

    @Test
    public void flushBeforeAnyBindThrowsInsteadOfReplayingIntoNowhere() {
        GLTexture texture = new GLTexture().texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR);

        assertThrows(IllegalStateException.class, texture::flush); // no bind target to replay against
    }

    @Test
    public void flushWithoutPendingUpdatesStaysHarmless() {
        assertTrue(new GLTexture().flush()); // nothing pending, nothing to complain about, no GL
    }

    @Test
    public void negativeIndicesAreRejectedWithoutMutatingTheRecording() {
        ElementData faces = new ElementData().quad(0, 1, 2, 3);

        assertThrows(IllegalArgumentException.class, () -> faces.index(4, -1, 5));
        assertEquals("a rejected call must leave the recording untouched", 6, faces.count());
    }

    @Test
    public void attachmentArithmeticStaysWithinColorAttachments() {
        assertEquals(GLFramebuffer.Attachment.COLOR_ATTACHMENT2, GLFramebuffer.Attachment.COLOR_ATTACHMENT0.plus(2));

        assertThrows(IllegalArgumentException.class, () -> GLFramebuffer.Attachment.COLOR_ATTACHMENT0.plus(8));  // would be DEPTH_ATTACHMENT
        assertThrows(IllegalArgumentException.class, () -> GLFramebuffer.Attachment.COLOR_ATTACHMENT0.plus(-1));
        assertThrows(IllegalArgumentException.class, () -> GLFramebuffer.Attachment.DEPTH_ATTACHMENT.plus(1));   // stepping is for colors only
    }

    @Test
    public void dataViewsAreReadOnlyAndKeepTheirContent() {
        GLAttrib position = new GLAttrib(0);
        ByteBuffer vertices = new VertexData().attrib2f(position, 0.5f, -1.5f).data();

        assertTrue(vertices.isReadOnly());
        assertThrows(ReadOnlyBufferException.class, () -> vertices.putFloat(0, 42f));
        assertEquals(0.5f, vertices.getFloat(), 0f);   // byte order survived the read-only view
        assertEquals(-1.5f, vertices.getFloat(), 0f);

        ByteBuffer elements = new ElementData().quad(0, 1, 2, 3).data();
        assertTrue(elements.isReadOnly());
        assertThrows(ReadOnlyBufferException.class, () -> elements.putShort(0, (short) 9));
    }

    @Test
    public void irregularRecordingIsRejectedAtTheBreakingWrite() {
        GLAttrib position = new GLAttrib(0), color = new GLAttrib(1);

        VertexData data = new VertexData()
                .attrib2f(position, 0, 0).attrib3f(color, 1, 0, 0)   // establishes the sequence
                .attrib2f(position, 1, 0);                           // regular so far

        assertThrows("a position written twice in a row breaks the established stride",
                IllegalStateException.class, () -> data.attrib2f(position, 2, 0));
    }

    @Test
    public void programHandlesAreCachedByName() {
        GLProgram program = new GLProgram(new GLShader(GL_VERTEX_SHADER, "void main(){}"));

        assertSame(program.getAttrib("position"), program.getAttrib("position"));
        assertSame(program.getUniform("transform"), program.getUniform("transform"));
        assertNotSame(program.getAttrib("position"), program.getAttrib("color"));
    }
}
