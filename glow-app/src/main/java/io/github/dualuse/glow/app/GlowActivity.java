package io.github.dualuse.glow.app;

import android.app.Activity;
import android.opengl.GLSurfaceView;
import android.os.Bundle;

import io.github.dualuse.glow.scenes.CheckerboardTexture;
import io.github.dualuse.glow.scenes.DynamicColors;
import io.github.dualuse.glow.scenes.ImmediateTriangle;
import io.github.dualuse.glow.scenes.IndexedCube;
import io.github.dualuse.glow.scenes.RenderToTexture;
import io.github.dualuse.glow.scenes.Scene;
import io.github.dualuse.glow.scenes.SpinningTriangle;
import io.github.dualuse.glow.scenes.StreamingGradient;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * The Android half of the shared-scenes story: the very same scene classes (and jar) the desktop
 * Swing/SWT/GLFW demos draw with run here on a {@code GLSurfaceView} — only the glam provider on
 * the classpath differs ({@code glam-opengles-android} instead of {@code glam-opengl-lwjgl}). No
 * renderer changes, no abstraction layer at runtime: the same static GL calls resolve against
 * Android's GLES binding.
 * <p>
 * <b>Tap the screen</b> to cycle through every ES2-clean scene. ({@code VertexArrayTriangle} sits
 * this one out: true VAOs are OpenGL ES 3.0 — it is the desktop-core/ES3 showcase.)
 */
public class GlowActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Scene[] scenes = {                                // context-free construction, all of them
                new SpinningTriangle(),
                new ImmediateTriangle(),
                new DynamicColors(),
                new IndexedCube(),
                new CheckerboardTexture(),
                new StreamingGradient(),
                new RenderToTexture(),
        };
        final int[] current = { 0 };
        final long start = System.nanoTime();

        GLSurfaceView view = new GLSurfaceView(this);
        view.setEGLContextClientVersion(2);
        view.setPreserveEGLContextOnPause(true);                // Glow names live in this context
        view.setRenderer(new GLSurfaceView.Renderer() {
            private int width, height;

            @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) { }
            @Override public void onSurfaceChanged(GL10 gl, int w, int h) { width = w; height = h; }
            @Override public void onDrawFrame(GL10 gl) {
                scenes[current[0]].render(width, height, (System.nanoTime() - start) / 1e9);
            }
        });

        // advance on the GL thread — the scene index is only ever touched where GL runs
        view.setOnClickListener(v -> view.queueEvent(() -> current[0] = (current[0] + 1) % scenes.length));

        setContentView(view);
    }
}
