package io.github.dualuse.glow.scenes;

import io.github.dualuse.glow.*;

import static java.lang.Math.cos;
import static java.lang.Math.sin;
import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Indexed drawing: a rotating cube whose eight corners are recorded once into a {@link VertexData}
 * and whose six faces are {@link ElementData#quad quad()} calls on an {@link ElementData} — drawn
 * client-side with {@code corners.drawElements(GL_TRIANGLES, faces)}. The rotation is a
 * hand-written 4x4 matrix passed via {@code uniformMatrix4fv}.
 */
public class IndexedCube implements Scene {
    /** An indexed cube — context-free; GL objects build lazily at first render. */
    public IndexedCube() { }


    final GLProgram program = new GLProgram(
            new GLShader(GL_VERTEX_SHADER,
                    "uniform mat4 transform;" +
                    "attribute vec3 position;" +
                    "attribute vec3 color;" +
                    "varying   vec3 v_color;" +
                    "void main() {" +
                    "  v_color = color;" +
                    "  gl_Position = transform * vec4(position, 1.0);" +
                    "}"),
            new GLShader(GL_FRAGMENT_SHADER,
                    "#ifdef GL_ES\n" +
                    "precision mediump float;\n" +
                    "#endif\n" +
                    "varying vec3 v_color;" +
                    "void main() { gl_FragColor = vec4(v_color, 1.0); }")
    );

    final GLUniform transform = program.getUniform("transform");
    final GLAttrib position   = program.getAttrib("position");
    final GLAttrib color      = program.getAttrib("color");

    // the eight corners of a cube, colored by position (corner i = its coordinate bits)
    final VertexData corners = new VertexData();
    {
        for (int i = 0; i < 8; i++) {
            int x = (i & 1) * 2 - 1, y = (i >> 1 & 1) * 2 - 1, z = (i >> 2 & 1) * 2 - 1;
            corners.attrib3f(position, x, y, z)
                   .attrib3f(color, x * 0.5 + 0.5, y * 0.5 + 0.5, z * 0.5 + 0.5);
        }
    }

    // the six faces — each .quad() expands to two GL_TRIANGLES
    final ElementData faces = new ElementData()
            .quad(0, 2, 3, 1).quad(4, 5, 7, 6)   // back,   front
            .quad(0, 4, 6, 2).quad(1, 3, 7, 5)   // left,   right
            .quad(0, 1, 5, 4).quad(2, 6, 7, 3);  // bottom, top

    final GLVertexAttrib mesh = new GLVertexAttrib(corners); // the drawer — data holders hold no GL

    @Override
    public void render(int width, int height, double seconds) {
        glViewport(0, 0, width, height);
        glClearColor(0.12f, 0.12f, 0.14f, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);

        program.useProgram();

        // a tiny model matrix: spin around Y, tilt around X, scale to fit the viewport —
        // listed column by column with transpose=false, since ES 2.0 forbids transpose=true
        float c = (float) cos(seconds), s = (float) sin(seconds);
        float ca = (float) cos(0.6), sa = (float) sin(0.6);
        float k = 0.5f, kx = k * height / (float) width;   // aspect correction on x
        transform.uniformMatrix4fv(1, false,
                kx * c, k * s * sa,  -k * s * ca, 0f,      // column 0
                0f,     k * ca,      k * sa,      0f,      // column 1
                kx * s, -k * c * sa, k * c * ca,  0f,      // column 2
                0f,     0f,          0f,          1f);     // column 3

        mesh.drawElements(GL_TRIANGLES, faces);            // client-side indexed draw
    }
}