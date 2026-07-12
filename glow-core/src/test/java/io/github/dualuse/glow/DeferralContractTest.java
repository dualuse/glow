package io.github.dualuse.glow;

import io.github.dualuse.glow.data.FlowControl;
import io.github.dualuse.glow.data.TextureDataRGBA;
import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;
import io.github.dualuse.glow.model.StorageType;

import org.junit.Test;

import static io.github.dualuse.glow.GLConstants.*;
import static org.junit.Assert.assertThrows;

/**
 * The philosophy, as a test suite.
 * <p>
 * These tests run against {@code glam-api}, whose every GL entry point throws
 * {@link MissingProviderException}. That turns the runtime into a perfect tripwire for Glow's
 * central promise — <b>no hidden GL work</b>:
 * <ul>
 *   <li>Constructing and configuring any Glow object must be pure CPU work (no GL context needed,
 *       nothing thrown here).</li>
 *   <li>GL is touched at exactly one kind of moment: an explicit bind/use/draw — which against the
 *       contract must throw.</li>
 * </ul>
 * If someone ever sneaks eager GL calls into a configuration path, these tests go red.
 */
public class DeferralContractTest {

    static TextureDataRGBA someSource() {
        return new TextureDataRGBA(2, 2, new int[]{ 1, 2, 3, 4 }, 0, 2);
    }

    @Test
    public void textureConfigurationIsDeferred_bindTouchesGL() {
        GLTexture texture = new GLTexture()                          // no GL context anywhere near
                .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)
                .texParameter(GL_TEXTURE_MAG_FILTER, GL_NEAREST)
                .texImage2D(0, StorageType.RGBA8, someSource())
                .texImage2D(1, StorageType.RGBA8, 64, 64, PixelType.RGBA, ComponentType.UNSIGNED_BYTE)
                .setFlow(new FlowControl.Limit(1024))
                .generateMipmap();

        assertThrows(MissingProviderException.class, () -> texture.bindTexture(GLTexture.Target.TEXTURE_2D));
    }

    @Test
    public void bufferConfigurationIsDeferred_bindTouchesGL() {
        VertexData vertices = new VertexData();
        GLBuffer buffer = new GLBuffer()
                .bufferData(vertices, GLBuffer.Usage.STATIC_DRAW)
                .bufferData(1024, GLBuffer.Usage.DYNAMIC_DRAW);

        assertThrows(MissingProviderException.class, () -> buffer.bindBuffer(GLBuffer.Target.ARRAY_BUFFER));
    }

    @Test
    public void framebufferConfigurationIsDeferred_bindTouchesGL() {
        GLTexture color = new GLTexture().texImage2D(0, StorageType.RGBA8, 64, 64, PixelType.RGBA, ComponentType.UNSIGNED_BYTE);
        GLRenderbuffer depth = new GLRenderbuffer(StorageType.DEPTH_COMPONENT16, 64, 64);

        GLFramebuffer framebuffer = new GLFramebuffer()
                .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0, GLTexture.Target.TEXTURE_2D, color, 0)
                .framebufferRenderbuffer(GLFramebuffer.Attachment.DEPTH_ATTACHMENT, depth)
                .requireComplete();

        assertThrows(MissingProviderException.class, () -> framebuffer.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER));
    }

    @Test
    public void vertexArrayConfigurationIsDeferred_bindTouchesGL() {
        GLProgram program = new GLProgram(new GLShader(GL_VERTEX_SHADER, "void main(){}"));
        GLAttrib position = program.getAttrib("position");

        VertexData triangle = new VertexData()
                .attrib2f(position, 0f, 0f)
                .attrib2f(position, 1f, 0f)
                .attrib2f(position, 0f, 1f);

        GLBuffer vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
        GLVertexArray vao = new GLVertexArray(vbo)   // the vbo retained the layout at the handoff
                .elementArrayBuffer(new GLBuffer().bufferData(new ElementData().face(0, 1, 2), GLBuffer.Usage.STATIC_DRAW));

        assertThrows(MissingProviderException.class, vao::bindVertexArray);
    }

    @Test
    public void programConstructionIsDeferred_useTouchesGL() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER, "void main(){}"),
                new GLShader(GL_FRAGMENT_SHADER, "void main(){}"));

        program.getUniform("anything");   // handles register without GL
        program.getAttrib("anything");
        program.bindAttribLocation(0, "anything"); // pre-link bindings record without GL

        assertThrows(MissingProviderException.class, program::useProgram);
    }

    @Test
    public void recordersArePureCPU_drawTouchesGL() {
        GLAttrib position = new GLAttrib(0);

        VertexData vertices = new VertexData()
                .attrib2f(position, 0f, 0f)
                .attrib2f(position, 1f, 0f)
                .attrib2f(position, 0f, 1f);
        vertices.count();
        vertices.data();
        vertices.layout((a, dim, type, norm, stride, offset) -> { });

        ElementData elements = new ElementData().quad(0, 1, 2, 3);
        elements.count();
        elements.type();
        elements.data();

        // drawing is the composition classes' business — the data holders themselves have no GL
        assertThrows(MissingProviderException.class, () -> new GLVertexAttrib(vertices).drawArrays(GL_TRIANGLES));
        assertThrows(MissingProviderException.class, () -> new GLVertexAttrib(vertices).drawElements(GL_TRIANGLES, elements));
    }
}