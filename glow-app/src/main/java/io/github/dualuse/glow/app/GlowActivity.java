package io.github.dualuse.glow.app;

import android.app.Activity;
import android.opengl.GLSurfaceView;
import android.os.Bundle;

import io.github.dualuse.glow.scenes.Scene;
import io.github.dualuse.glow.scenes.SpinningTriangle;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * The Android half of the shared-scenes story: the very same {@link SpinningTriangle} class (and
 * jar) the desktop Swing/SWT/GLFW demos draw with runs here on a {@code GLSurfaceView} — only the
 * glam provider on the classpath differs ({@code glam-opengles-android} instead of
 * {@code glam-opengl-lwjgl}). No renderer changes, no abstraction layer at runtime: the same
 * static GL calls resolve against Android's GLES binding.
 */
public class GlowActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Scene scene = new SpinningTriangle();             // context-free construction
        final long start = System.nanoTime();

        GLSurfaceView view = new GLSurfaceView(this);
        view.setEGLContextClientVersion(2);
        view.setPreserveEGLContextOnPause(true);                // Glow names live in this context
        view.setRenderer(new GLSurfaceView.Renderer() {
            private int width, height;

            @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) { }
            @Override public void onSurfaceChanged(GL10 gl, int w, int h) { width = w; height = h; }
            @Override public void onDrawFrame(GL10 gl) {
                scene.render(width, height, (System.nanoTime() - start) / 1e9);
            }
        });

        setContentView(view);
    }
}