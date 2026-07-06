package io.github.dualuse.glow.demo;

import io.github.dualuse.glow.scenes.SpinningTriangle;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.opengl.GLCanvas;
import org.eclipse.swt.opengl.GLData;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.lwjgl.opengl.GL;

/**
 * Glow inside SWT: the hello-triangle scene on an SWT {@link GLCanvas}, rendered by re-posting an
 * {@code asyncExec} on the display thread. On macOS SWT <b>must</b> run on the first thread — the
 * {@code runSwt} Gradle task adds {@code -XstartOnFirstThread}. Honors {@code glow.demo.frames}
 * for auto-exit.
 */
public class SwtDemo {
    public static void main(String[] args) {
        SpinningTriangle scene = new SpinningTriangle();   // the same class glow-app draws on Android
        long start = System.nanoTime();

        Display display = new Display();
        Shell shell = new Shell(display);
        shell.setText("Glow — SWT (GLCanvas)");
        shell.setLayout(new FillLayout());
        shell.setSize(640, 480);

        GLData data = new GLData();
        data.doubleBuffer = true;
        GLCanvas canvas = new GLCanvas(shell, SWT.NO_BACKGROUND | SWT.NO_REDRAW_RESIZE, data);
        canvas.setRedraw(false); // macOS: keep Cocoa's drawRect off the GL surface (it NPEs on the
                                 // layer-backed NSOpenGLView); all drawing happens via GL below
        canvas.setCurrent();
        GL.createCapabilities();

        shell.open();

        int autoClose = Integer.getInteger("glow.demo.frames", -1);
        display.asyncExec(new Runnable() {
            int rendered = 0;

            @Override
            public void run() {
                if (canvas.isDisposed())
                    return;
                if (autoClose >= 0 && rendered >= autoClose) {
                    shell.close();
                    return;
                }
                rendered++;

                canvas.setCurrent();
                Rectangle bounds = canvas.getBounds();
                scene.render(bounds.width, bounds.height, (System.nanoTime() - start) / 1e9);
                canvas.swapBuffers();

                display.asyncExec(this);
            }
        });

        while (!shell.isDisposed())
            if (!display.readAndDispatch())
                display.sleep();

        display.dispose();
    }
}
