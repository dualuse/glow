//package io.github.dualuse.glow;
//
//
//import org.eclipse.swt.SWT;
//import org.eclipse.swt.events.PaintEvent;
//import org.eclipse.swt.events.PaintListener;
//import org.eclipse.swt.layout.FillLayout;
//import org.eclipse.swt.opengl.GLCanvas;
//import org.eclipse.swt.opengl.GLData;
//import org.eclipse.swt.widgets.Canvas;
//import org.eclipse.swt.widgets.Control;
//import org.eclipse.swt.widgets.Display;
//import org.eclipse.swt.widgets.Shell;
//import org.lwjgl.opengl.GL;
//import org.lwjgl.opengl.GL11;
//
//import static org.lwjgl.opengl.GL11.*;
//
//public class SimpleGlowDemo {
//
//    public static void main(String... args) throws NoSuchFieldException, IllegalAccessException {
//
//        var display = new Display();
//        var shell = new Shell(display);
//
//        shell.setLayout(new FillLayout());
//        shell.setLocation(100,100);
//        shell.setSize(800,600);
//        shell.setText("Glow Demo");
//
//        GLData data = new GLData();
//        data.doubleBuffer = true;
//
//        final GLCanvas canvas = new GLCanvas(shell, SWT.NO_BACKGROUND | SWT.NO_REDRAW_RESIZE , data);
//        var f = Control.class.getDeclaredField("drawCount");
//        f.setAccessible(true);
//        f.set(canvas,Integer.MAX_VALUE);
//
//        canvas.setCurrent();
//        GL.createCapabilities();
//
//        display.asyncExec(new Runnable() {
//            @Override
//            public void run() {
//                if (!canvas.isDisposed()) {
//                    canvas.setCurrent();
//                    glClearColor(0.3f, 0.5f, 0.8f, 1.0f);
//                    glViewport(0, 0, canvas.getBounds().width, canvas.getBounds().height);
//                    glClear(GL_COLOR_BUFFER_BIT);
//
//                    System.out.println("Hello World!");
//
//                    display.asyncExec(this);
//                }
//            }
//        });
//
//        shell.open();
//
//
//        while (!shell.isDisposed())
//            if (!display.readAndDispatch())
//                display.sleep();
//
//        display.dispose();
//        GL.destroy();
//
//    }
//}
