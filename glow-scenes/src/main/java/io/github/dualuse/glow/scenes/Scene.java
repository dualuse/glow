package io.github.dualuse.glow.scenes;

/**
 * One renderable scene: everything about <em>what</em> to draw, nothing about <em>where</em>.
 * <p>
 * Scenes are written purely against {@code glow-core} and the GLAM contract — no platform classes.
 * Thanks to Glow's deferred model they are constructed context-free (no "init on the GL thread"
 * ceremony); just call {@link #render} from whatever thread owns a current GL context. The desktop
 * shells in {@code glow-demo} (GLFW, Swing, SWT) and the Android {@code glow-app} draw the very
 * same scene classes over different glam providers.
 * <p>
 * Scenes <b>share a context</b> (the Android app cycles through them on one surface; the
 * verifier chains them), so each scene establishes the pipeline state it relies on every frame —
 * e.g. {@code IndexedCube} enables the depth test, everything else disables it. Never assume the
 * previous frame was yours.
 */
public interface Scene {

    /**
     * Renders one frame.
     *
     * @param width   the current framebuffer width in pixels (not window units — Retina differs)
     * @param height  the current framebuffer height in pixels
     * @param seconds elapsed time since the scene started, for animation
     */
    void render(int width, int height, double seconds);
}