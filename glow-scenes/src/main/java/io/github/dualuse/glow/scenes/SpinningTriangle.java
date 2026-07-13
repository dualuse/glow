package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * The Glow hello-triangle — the README example as a runnable scene: a {@link GLProgram} built from
 * two {@link GLShader}s, handles via {@link GLProgram#getUniform}/{@link GLProgram#getAttrib}, and
 * a client-side {@link VertexData} recording drawn with plain {@code glDrawArrays} — animated by a
 * single float uniform. Build declaratively, draw imperatively.
 * <p>
 * The GLSL sticks to the ES2/GL2 common subset (the {@code GL_ES} define picks the precision
 * qualifier), so this identical class renders in the GLFW/Swing/SWT shells over
 * {@code glam-opengl-lwjgl} <em>and</em> in {@code glow-app}'s {@code GLSurfaceView} over
 * {@code glam-opengles-android}.
 */
public class SpinningTriangle implements Scene {
    /** A triangle, spinning — context-free; GL objects build lazily at first render. */
    public SpinningTriangle() { }


    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "uniform float angle;" +
                    "attribute vec2 position;" +
                    "attribute vec3 color;" +
                    "varying   vec3 v_color;" +
                    "void main() {" +
                    "  v_color = color;" +
                    "  float c = cos(angle), s = sin(angle);" +
                    "  gl_Position = vec4(mat2(c, s, -s, c) * position, 0.0, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#ifdef GL_ES\n" +
                    "precision mediump float;\n" +
                    "#endif\n" +
                    "varying vec3 v_color;" +
                    "void main() { gl_FragColor = vec4(v_color, 1.0); }")
    );

    final GLUniform angle   = program.getUniform("angle"); // handles; locations resolve on first use
    final GLAttrib position = program.getAttrib("position");
    final GLAttrib color    = program.getAttrib("color");

    final VertexData triangle = new VertexData()
            .attrib2f(position, -0.6, -0.5).attrib3f(color, 1, 0, 0)
            .attrib2f(position,  0.6, -0.5).attrib3f(color, 0, 1, 0)
            .attrib2f(position,  0.0,  0.7).attrib3f(color, 0, 0, 1);

    final GLVertexAttrib mesh = new GLVertexAttrib(triangle); // the drawer — VertexData holds no GL

    /** Clears the viewport and draws the triangle rotated by {@code seconds} radians. */
    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.12f, 0.12f, 0.14f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        program.useProgram();                    // lazily compiles, links, resolves locations
        angle.uniform1f((float) seconds);
        mesh.drawArrays(GL_TRIANGLES);           // enables pointers, glDrawArrays, disables
    }
}