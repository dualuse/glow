package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.CheckerboardTexture;

/**
 * Texturing in a GLFW window: the procedural {@link CheckerboardTexture} from {@code glow-scenes} —
 * deferred texture description, applied on the render loop's first bind.
 */
public class TextureDemo {
    public static void main(String[] args) {
        CheckerboardTexture scene = new CheckerboardTexture();
        GlfwHarness.window("Glow — Texture (GL 2.1)", 640, 480, 2.1, false, scene::render);
    }
}