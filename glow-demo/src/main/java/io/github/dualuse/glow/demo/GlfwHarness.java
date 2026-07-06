package io.github.dualuse.glow.demo;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * A small, reusable GLFW window-and-loop harness for the demos — deliberately <em>not</em> part of
 * the Glow library (Glow wraps GL objects, never windowing).
 * <p>
 * {@link #window} creates a window and GL context ({@code 2.1} compatibility when
 * {@code glVersion < 3}, otherwise core + forward-compatible as macOS requires), enables vsync, and
 * loops until ESC or window-close, calling {@link Frame#render} each frame with the current
 * framebuffer size and the elapsed seconds.
 * <p>
 * If the system property {@code glow.demo.frames} is set to an integer, the window closes itself
 * after that many frames — used for automated verification.
 */
public class GlfwHarness {

    /** One frame of a demo: current framebuffer size plus seconds since the window opened. */
    public interface Frame {
        void render(int width, int height, double seconds);
    }

    public static void window(String title, int width, int height, double glVersion, boolean coreProfile, Frame frame) {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit())
            throw new IllegalStateException("Unable to initialize GLFW");

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        if (glVersion >= 3) {
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, (int) glVersion);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, (int) Math.round(glVersion * 10) % 10);
            if (coreProfile) {
                glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
                glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE); // required for core profiles on macOS
            }
        } // below 3.0 the defaults yield a legacy 2.1 compatibility context on macOS

        long window = glfwCreateWindow(width, height, title, NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create the GLFW window");

        glfwSetKeyCallback(window, (w, key, scancode, action, mods) -> {
            if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE)
                glfwSetWindowShouldClose(w, true);
        });

        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        glfwSwapInterval(1);
        glfwShowWindow(window);

        int autoClose = Integer.getInteger("glow.demo.frames", -1);
        int[] fbWidth = new int[1], fbHeight = new int[1];
        long start = System.nanoTime();

        for (int rendered = 0; !glfwWindowShouldClose(window); rendered++) {
            if (autoClose >= 0 && rendered >= autoClose)
                break;

            glfwGetFramebufferSize(window, fbWidth, fbHeight);
            frame.render(fbWidth[0], fbHeight[0], (System.nanoTime() - start) / 1e9);

            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
        glfwTerminate();
        glfwSetErrorCallback(null).free();
    }
}
