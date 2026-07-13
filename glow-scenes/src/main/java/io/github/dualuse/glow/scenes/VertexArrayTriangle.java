package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * The same triangle, GL 3.2 <b>core</b> style: the {@link VertexData} recording is uploaded once
 * into a {@link GLBuffer} (VBO) and its inferred layout captured into a {@link GLVertexArray} — a
 * true VAO, which the core profile requires for any draw call. GLSL 150 with in/out — this scene
 * needs a desktop core-profile context (unlike its GLSL-100 sibling {@link SpinningTriangle}).
 * Note the ordering the GL rules impose: {@code program.useProgram()} resolves attribute locations
 * before the VAO's first bind captures the pointers.
 */
public class VertexArrayTriangle implements Scene {
    /** The core-profile way — context-free; GL objects build lazily at first render. */
    public VertexArrayTriangle() { }


    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "#version 150\n" +
                    "uniform float angle;" +
                    "in vec2 position;" +
                    "in vec3 color;" +
                    "out vec3 v_color;" +
                    "void main() {" +
                    "  v_color = color;" +
                    "  float c = cos(angle), s = sin(angle);" +
                    "  gl_Position = vec4(mat2(c, s, -s, c) * position, 0.0, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#version 150\n" +
                    "in vec3 v_color;" +
                    "out vec4 fragColor;" +
                    "void main() { fragColor = vec4(v_color, 1.0); }")
    );

    final GLUniform angle   = program.getUniform("angle");
    final GLAttrib position = program.getAttrib("position");
    final GLAttrib color    = program.getAttrib("color");

    final VertexData triangle = new VertexData()             // the same recorder as the 2.1 scene...
            .attrib2f(position, -0.6, -0.5).attrib3f(color, 1, 0, 0)
            .attrib2f(position,  0.6, -0.5).attrib3f(color, 0, 1, 0)
            .attrib2f(position,  0.0,  0.7).attrib3f(color, 0, 0, 1);

    final GLBuffer vbo      = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW); // ...handed off to a VBO
    final GLVertexArray vao = new GLVertexArray(vbo); // the vbo retained the layout + count at the handoff

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glDisable(GL_DEPTH_TEST);  // establish what this scene relies on - scenes share contexts (the app cycles them)
        glClearColor(0.12f, 0.12f, 0.14f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);

        program.useProgram();                 // must run before the VAO's first bind (locations!)
        angle.uniform1f((float) seconds);
        vao.drawArrays(GL_TRIANGLES);         // binds the VAO (flushing upload + pointers), draws
    }
}