package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;
import io.github.dualuse.glow.data.FlowControl;
import io.github.dualuse.glow.data.TextureDataRGBA;
import io.github.dualuse.glow.model.StorageType;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Bandwidth-throttled texture streaming — the one substantial behaviour Glow keeps from its
 * production heritage. A large 2048x2048 gradient (16 MB of pixels) is uploaded through a
 * {@link FlowControl.Bandwidth} budget of 2 MB/s: each per-frame {@code bindTexture} uploads only
 * the slice the budget allows and re-enqueues the remainder, so the quad renders immediately and
 * the image visibly sweeps in over ~8 seconds — without ever stalling the render loop.
 */
public class StreamingGradient implements Scene {
    /** A gradient re-uploaded every frame — the streaming/throttling path. — context-free; GL objects build lazily at first render. */
    public StreamingGradient() { }


    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "attribute vec2 position;" +
                    "attribute vec2 texcoord;" +
                    "varying   vec2 v_uv;" +
                    "void main() {" +
                    "  v_uv = texcoord;" +
                    "  gl_Position = vec4(position, 0.0, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#ifdef GL_ES\n" +
                    "precision mediump float;\n" +
                    "#endif\n" +
                    "uniform sampler2D sampler;" +
                    "varying vec2 v_uv;" +
                    "void main() { gl_FragColor = texture2D(sampler, v_uv); }")
    );

    final GLUniform sampler = program.getUniform("sampler");
    final GLAttrib position = program.getAttrib("position");
    final GLAttrib texcoord = program.getAttrib("texcoord");

    final VertexData quad = new VertexData()
            .attrib2f(position, -1, -1).attrib2f(texcoord, 0, 0)
            .attrib2f(position,  1, -1).attrib2f(texcoord, 1, 0)
            .attrib2f(position, -1,  1).attrib2f(texcoord, 0, 1)
            .attrib2f(position,  1,  1).attrib2f(texcoord, 1, 1);

    final GLVertexAttrib mesh = new GLVertexAttrib(quad); // the drawer — VertexData holds no GL

    final GLTexture gradient = new GLTexture()
            .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)
            .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            .setFlow(new FlowControl.Bandwidth(2 * 1024 * 1024))   // meter uploads to 2 MB/s
            .texImage2D(0, StorageType.RGBA, gradient(2048));      // unsized RGBA — the ES2-legal internalformat

    /** 16 MB of gradient pixels — far more than a 2 MB/s budget can move in one frame. */
    static TextureDataRGBA gradient(int size) {
        int[] rgba = new int[size * size];
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                int r = x * 255 / size, g = y * 255 / size, b = 255 - r;
                rgba[y * size + x] = 0xFF000000 | b << 16 | g << 8 | r; // 0xAABBGGRR, little-endian RGBA
            }
        return new TextureDataRGBA(size, size, rgba, 0, size);
    }

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.10f, 0.10f, 0.12f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        gradient.bindTexture(GLTexture.Target.TEXTURE_2D); // uploads this frame's slice, reschedules the rest
        program.useProgram();
        sampler.uniform1i(0);
        mesh.drawArrays(GL_TRIANGLE_STRIP);                                 // renders immediately, every frame
    }
}