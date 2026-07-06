package io.github.dualuse.glow.scenes;

/**
 * One renderable scene: everything about <em>what</em> to draw, nothing about <em>where</em>.
 * <p>
 * Scenes are written purely against {@code glow-core} and the GLAM contract — no platform classes.
 * Thanks to Glow's deferred model they are constructed context-free (no "init on the GL thread"
 * ceremony); just call {@link #render} from whatever thread owns a current GL context. The desktop
 * shells in {@code glow-demo} (GLFW, Swing, SWT) and the Android {@code glow-app} draw the very
 * same scene classes over different glam providers.
 */
public interface Scene {

    /** Renders one frame at the given framebuffer size, {@code seconds} after the scene started. */
    void render(int width, int height, double seconds);
}