package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.DynamicColors;

/**
 * Mixed-source composition in a GLFW window (GL 2.1 compatibility context):
 * {@link DynamicColors} draws static VBO positions and per-frame client-memory colors through one
 * {@code GLVertexAttribPointers} — the GL 2.x drawing model, pointers reapplied each draw.
 */
public class DynamicColorsDemo {
    public static void main(String[] args) {
        DynamicColors scene = new DynamicColors();           // context-free construction
        GlfwHarness.window("Glow — Dynamic Colors (GL 2.1, mixed VBO + client)", 640, 480, 2.1, false, scene::render);
    }
}
