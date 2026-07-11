package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.ImmediateTriangle;

/**
 * Immediate-mode painting in a GLFW window (GL 2.1 compatibility context) — the glBegin/glEnd
 * idiom: {@link ImmediateTriangle} respecifies its geometry every frame between
 * {@code painter.begin(GL_TRIANGLES)} and {@code end()}, which draws on the spot.
 */
public class ImmediateDemo {
    public static void main(String[] args) {
        ImmediateTriangle scene = new ImmediateTriangle();   // context-free construction
        GlfwHarness.window("Glow — Immediate Mode (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}
