package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;
import io.github.dualuse.glow.data.TextureDataRGBA;
import io.github.dualuse.glow.model.StorageType;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Texturing: a procedural checkerboard {@code int[]} wrapped in a {@link TextureDataRGBA},
 * described once on a {@link GLTexture} (LINEAR filters + {@code texImage2D} are <em>recorded</em>,
 * not executed), and applied on the first {@code bindTexture} of the render loop — then sampled on
 * a fullscreen quad through a {@code sampler2D} uniform.
 */
public class CheckerboardTexture implements Scene {
    /** A procedural checkerboard, uploaded once and sampled. — context-free; GL objects build lazily at first render. */
    public CheckerboardTexture() { }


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

    final GLTexture checkerboard = new GLTexture()
            .texParameter(GL_TEXTURE_MIN_FILTER, GL_LINEAR)  // recorded, not executed
            .texParameter(GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            .texImage2D(0, StorageType.RGBA, checkerboard(256, 32)); // unsized RGBA — the ES2-legal internalformat

    /** A procedural checkerboard: one int per pixel, 0xAABBGGRR on little-endian (R in the low byte). */
    static TextureDataRGBA checkerboard(int size, int tile) {
        int[] rgba = new int[size * size];
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
                rgba[y * size + x] = (x / tile + y / tile) % 2 == 0 ? 0xFFB06030 : 0xFFF0F0F0;
        return new TextureDataRGBA(size, size, rgba, 0, size);
    }

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.10f, 0.10f, 0.12f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        checkerboard.bindTexture(GLTexture.Target.TEXTURE_2D); // binds, then flushes pending work
        program.useProgram();
        sampler.uniform1i(0);                                  // texture unit 0
        mesh.drawArrays(GL_TRIANGLE_STRIP);
    }
}