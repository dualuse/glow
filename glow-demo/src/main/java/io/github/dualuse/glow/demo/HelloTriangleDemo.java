package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.SpinningTriangle;

/**
 * The Glow hello-triangle in a GLFW window (GL 2.1 compatibility context). The interesting part —
 * the README example as living code — is {@link SpinningTriangle} in {@code glow-scenes}; this
 * class is nothing but the window around it.
 */
public class HelloTriangleDemo {
    public static void main(String[] args) {
        SpinningTriangle scene = new SpinningTriangle();     // context-free construction
        GlfwHarness.window("Glow — Hello Triangle (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}