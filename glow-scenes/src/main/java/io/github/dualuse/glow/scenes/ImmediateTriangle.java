package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;

import static java.lang.Math.cos;
import static java.lang.Math.sin;
import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * The full old-school glBegin/glEnd experience via {@link GLPrimitives}: the triangle is painted
 * fresh <em>every frame</em> in the classic vocabulary — {@code vertex2f}/{@code color3f} mapped
 * onto modern attributes — with the rotation applied CPU-side at specification time and the draw
 * firing at {@code end()}. One primitives object over an explicit store, reused across frames —
 * steady-state painting allocates nothing.
 */
public class ImmediateTriangle implements Scene {
    /** The glBegin/glEnd feel — context-free; GL objects build lazily at first render. */
    public ImmediateTriangle() { }


    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "attribute vec2 position;" +
                    "attribute vec3 color;" +
                    "varying   vec3 v_color;" +
                    "void main() {" +
                    "  v_color = color;" +
                    "  gl_Position = vec4(position, 0.0, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#ifdef GL_ES\n" +
                    "precision mediump float;\n" +
                    "#endif\n" +
                    "varying vec3 v_color;" +
                    "void main() { gl_FragColor = vec4(v_color, 1.0); }")
    );

    // the classic fixed-function roles, mapped onto this program's attributes
    final GLPrimitives gl = new GLPrimitives(new VertexData())
            .position(program.getAttrib("position"))
            .color(program.getAttrib("color"));

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.10f, 0.10f, 0.12f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        program.useProgram();          // locations must resolve before the painter's pointers

        double c = cos(seconds), s = sin(seconds);
        gl.begin(GL_TRIANGLES)         // glBegin: paint the rotated triangle fresh, every frame
                .vertex2f(-0.6*c + 0.5*s, -0.6*s - 0.5*c).color3f(1, 0, 0)
                .vertex2f( 0.6*c + 0.5*s,  0.6*s - 0.5*c).color3f(0, 1, 0)
                .vertex2f(-0.7*s,           0.7*c        ).color3f(0, 0, 1)
                .end();                // glEnd: draws NOW
    }
}
