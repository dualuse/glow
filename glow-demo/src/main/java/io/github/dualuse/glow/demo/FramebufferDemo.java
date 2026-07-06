package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.RenderToTexture;

/**
 * Render-to-texture in a GLFW window: {@link RenderToTexture} from {@code glow-scenes} draws the
 * spinning triangle into a 512x512 FBO texture each frame and shows it on a slowly rotating quad.
 */
public class FramebufferDemo {
    public static void main(String[] args) {
        RenderToTexture scene = new RenderToTexture();
        GlfwHarness.window("Glow — Framebuffer (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}