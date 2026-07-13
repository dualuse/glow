package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;

import static java.lang.Math.sin;
import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Mixed-source composition, the GL&nbsp;2.x / ES&nbsp;2.0 model: the corner <em>positions</em>
 * live in a VBO (handed off once — the recorder is discarded right in the constructor), the
 * corner <em>colors</em> are respecified every frame in client memory, and one
 * {@link GLVertexAttrib} composition draws both — pointers reapplied per draw, each
 * attribute independently sourced from its buffer or from live memory.
 */
public class DynamicColors implements Scene {
    /** Mixed sourcing — context-free; GL objects build lazily at first render. */
    public DynamicColors() { }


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

    final GLAttrib position = program.getAttrib("position");
    final GLAttrib color    = program.getAttrib("color");

    // static: handed off to the VBO once — bufferData copied bytes + layout, the recorder is gone
    final GLBuffer corners = new GLBuffer().bufferData(
            new VertexData()
                    .attrib2f(position, -0.6, -0.5)
                    .attrib2f(position,  0.6, -0.5)
                    .attrib2f(position,  0.0,  0.7),
            GLBuffer.Usage.STATIC_DRAW);

    // dynamic: re-recorded every frame, drawn straight from client memory
    final VertexData colors = new VertexData();

    final GLVertexAttrib mesh = new GLVertexAttrib(corners, colors);

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.10f, 0.10f, 0.12f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        program.useProgram();          // locations must resolve before the pointers

        double pulse = 0.5 + 0.5 * sin(seconds * 3);
        colors.reset()                 // the dynamic part: respecified in place, zero allocations
                .attrib3f(color, pulse, 0, 1 - pulse)
                .attrib3f(color, 1 - pulse, pulse, 0)
                .attrib3f(color, 0, 1 - pulse, pulse);

        mesh.drawArrays(GL_TRIANGLES); // static VBO corners + live client-memory colors
    }
}
