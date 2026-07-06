package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.VertexArrayTriangle;

/**
 * The triangle on a GL 3.2 <b>core</b> profile — VBO + true VAO, the modern path. The scene is
 * {@link VertexArrayTriangle} in {@code glow-scenes}; this class only supplies the core context
 * it requires.
 */
public class VertexArrayDemo {
    public static void main(String[] args) {
        VertexArrayTriangle scene = new VertexArrayTriangle();
        GlfwHarness.window("Glow — VBO + VAO (GL 3.2 core)", 640, 480, 3.2, true, scene::render);
    }
}