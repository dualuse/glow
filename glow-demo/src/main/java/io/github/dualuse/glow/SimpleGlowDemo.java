package io.github.dualuse.glow;

//import org.lwjgl.opengl.awt.AWTGLCanvas;

import org.lwjgl.opengl.awt.AWTGLCanvas;

import javax.swing.*;

public class SimpleGlowDemo {

    public static void main(String... args) {


        JFrame f = new JFrame();

        f.getContentPane().add(new AWTGLCanvas() {
            @Override
            public void initGL() {

            }

            @Override
            public void paintGL() {

            }
        });

        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setSize(800, 600);
        f.setLocationRelativeTo(null);
        f.setVisible(true);

    }
}
