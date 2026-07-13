package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;
import io.github.dualuse.glow.data.TextureDataRGBA;
import io.github.dualuse.glow.model.StorageType;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Render-to-texture: each frame the {@link SpinningTriangle} scene is drawn into a 512x512
 * {@link GLFramebuffer} color texture, then the default framebuffer is re-bound with plain
 * {@code glBindFramebuffer(GL_FRAMEBUFFER, 0)} — Glow does not hide that — and the rendered
 * texture is shown on a slowly spinning quad. Attachment and completeness check are deferred:
 * they run on the FBO's first bind, after the color texture's storage has been flushed.
 */
public class RenderToTexture implements Scene {
    /** Render-to-texture — context-free; GL objects build lazily at first render. */
    public RenderToTexture() { }

    static final int FBO_SIZE = 512;

    final SpinningTriangle scene = new SpinningTriangle();

    // the color target: blank 512x512 storage now, rendered into later
    final GLTexture color = new GLTexture()
            .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)
            .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            .texImage2D(0, StorageType.RGBA, // unsized RGBA — the ES2-legal internalformat
                    new TextureDataRGBA(FBO_SIZE, FBO_SIZE, new int[FBO_SIZE * FBO_SIZE], 0, FBO_SIZE));

    final GLFramebuffer fbo = new GLFramebuffer()
            .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0,
                    GLTexture.Target.TEXTURE_2D, color, 0)
            .requireComplete();                     // throws unless framebuffer-complete

    // the screen pass: the FBO texture on a spinning quad
    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "uniform float angle;" +
                    "attribute vec2 position;" +
                    "attribute vec2 texcoord;" +
                    "varying   vec2 v_uv;" +
                    "void main() {" +
                    "  v_uv = texcoord;" +
                    "  float c = cos(angle), s = sin(angle);" +
                    "  gl_Position = vec4(mat2(c, s, -s, c) * position, 0.0, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#ifdef GL_ES\n" +
                    "precision mediump float;\n" +
                    "#endif\n" +
                    "uniform sampler2D sampler;" +
                    "varying vec2 v_uv;" +
                    "void main() { gl_FragColor = texture2D(sampler, v_uv); }")
    );

    final GLUniform angle   = program.getUniform("angle");
    final GLUniform sampler = program.getUniform("sampler");
    final GLAttrib position = program.getAttrib("position");
    final GLAttrib texcoord = program.getAttrib("texcoord");

    final VertexData quad = new VertexData()
            .attrib2f(position, -0.7, -0.7).attrib2f(texcoord, 0, 0)
            .attrib2f(position,  0.7, -0.7).attrib2f(texcoord, 1, 0)
            .attrib2f(position, -0.7,  0.7).attrib2f(texcoord, 0, 1)
            .attrib2f(position,  0.7,  0.7).attrib2f(texcoord, 1, 1);

    final GLVertexAttrib mesh = new GLVertexAttrib(quad); // the drawer — VertexData holds no GL

    @Override
    public void render(int width, int height, double seconds) {
        // pass 1: the triangle scene into the FBO texture
        color.bindTexture(GLTexture.Target.TEXTURE_2D);        // flushes storage before the FBO needs it
        fbo.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER); // first bind: attach + completeness check
        scene.render(FBO_SIZE, FBO_SIZE, seconds);

        // pass 2: back to the window (plain GL), the rendered texture on a spinning quad
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.05f, 0.05f, 0.06f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        program.useProgram();
        angle.uniform1f((float) seconds * -0.3f);
        sampler.uniform1i(0);                                  // 'color' is still bound on unit 0
        mesh.drawArrays(GL_TRIANGLE_STRIP);
    }
}