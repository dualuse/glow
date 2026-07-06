package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.SpinningTriangle;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.awt.AWTGLCanvas;
import org.lwjgl.opengl.awt.GLData;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * Glow inside Swing (lwjgl3-awt): the hello-triangle scene on an {@link AWTGLCanvas} in a
 * {@link JFrame}, rendered by re-posting {@code canvas.render()} on the event dispatch thread.
 * Do <b>not</b> run this with {@code -XstartOnFirstThread} — AWT owns the main thread handling
 * itself on macOS. Honors {@code glow.demo.frames} for auto-exit.
 */
public class SwingDemo {
    public static void main(String[] args) {
        SpinningTriangle scene = new SpinningTriangle();   // the same class glow-app draws on Android
        long start = System.nanoTime();

        JFrame frame = new JFrame("Glow — Swing (AWTGLCanvas)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.setPreferredSize(new Dimension(640, 480));

        AWTGLCanvas canvas = new AWTGLCanvas(new GLData()) {
            @Override
            public void initGL() {
                GL.createCapabilities();
            }

            @Override
            public void paintGL() {
                scene.render(getFramebufferWidth(), getFramebufferHeight(), (System.nanoTime() - start) / 1e9);
                swapBuffers();
            }
        };
        frame.add(canvas, BorderLayout.CENTER);
        frame.pack();
        frame.setVisible(true);
        frame.transferFocus();

        int autoClose = Integer.getInteger("glow.demo.frames", -1);
        SwingUtilities.invokeLater(new Runnable() {
            int rendered = 0;

            @Override
            public void run() {
                if (!canvas.isValid() || (autoClose >= 0 && rendered >= autoClose)) {
                    GL.setCapabilities(null);
                    frame.dispose();
                    return;
                }
                rendered++;
                canvas.render();
                SwingUtilities.invokeLater(this);
            }
        });
    }
}
