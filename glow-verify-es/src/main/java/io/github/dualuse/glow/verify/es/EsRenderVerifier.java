package io.github.dualuse.glow.verify.es;

import io.github.dualuse.glow.scenes.CheckerboardTexture;
import io.github.dualuse.glow.scenes.DynamicColors;
import io.github.dualuse.glow.scenes.ImmediateTriangle;
import io.github.dualuse.glow.scenes.IndexedCube;
import io.github.dualuse.glow.scenes.RenderToTexture;
import io.github.dualuse.glow.scenes.Scene;
import io.github.dualuse.glow.scenes.SpinningTriangle;
import io.github.dualuse.glow.scenes.StreamingGradient;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengles.GLES;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static io.github.dualuse.glow.GLConstants.*;
import static io.github.dualuse.glow.GLMethods.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * The OpenGL ES 2.0 machine-check: renders the ES2-clean glow-scenes classes on a <b>real ES 2.0
 * context</b> (GLFW over EGL, Mesa on Linux CI) with {@code glam-opengles-lwjgl} as the provider —
 * the exact classpath swap the Android app performs, executable headless.
 * <p>
 * A strict ES2 driver rejects what lenient desktop GL forgives (sized internalformats, matrix
 * {@code transpose=true}, missing precision qualifiers — the release review's B10/B11 class of
 * bug), rendering black or uniform output; the differential probes fail on exactly that. Every GL
 * call goes through the glam contract, so this run also proves the ES-LWJGL provider end to end.
 */
public class EsRenderVerifier {
    static final int W = 256, H = 256, TOLERANCE = 8;
    static int failures = 0, checks = 0;

    public static void main(String[] args) {
        GLFWErrorCallback.createPrint(System.err).set();

        // a deterministic bug fails BOTH passes; a genuine environmental transient passes the retry
        int failed = runAllScenes();
        if (failed > 0) {
            System.out.println("retrying once (transient environment flake vs. real regression)...");
            failed = runAllScenes();
        }

        System.out.println();
        System.out.println(failed == 0
                ? "EsRenderVerifier: all " + checks + " probes passed."
                : "EsRenderVerifier: " + failed + " of " + checks + " probes FAILED.");
        System.exit(failed);
    }

    static int runAllScenes() {
        failures = 0;
        checks = 0;

        if (!glfwInit())
            throw new IllegalStateException("Unable to initialize GLFW");

        long window = window();

        // baseline: a clear color must arrive in the framebuffer
        glClearColor(0.2f, 0.4f, 0.6f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        glFinish();
        probe("es/clear", W / 2, H / 2, 51, 102, 153);

        // the REAL glow-scenes classes — the ES2-clean set the Android app cycles through
        // (VertexArrayTriangle sits this out: true VAOs are ES 3.0)
        showcase("SpinningTriangle",    new SpinningTriangle(),    W / 2, H / 2, 8, 8);
        showcase("ImmediateTriangle",   new ImmediateTriangle(),   W / 2, H / 2, 8, 8);
        showcase("DynamicColors",       new DynamicColors(),       W / 2, H / 2, 8, 8);
        showcase("IndexedCube",         new IndexedCube(),         W / 2, H / 2, 8, 8);
        showcase("CheckerboardTexture", new CheckerboardTexture(), 144, 128, 176, 128); // adjacent 32px tiles
        showcase("StreamingGradient",   new StreamingGradient(),   300, 32, 2, 224, 2); // ~300ms x 2MB/s lands the first rows at v=0
        showcase("RenderToTexture",     new RenderToTexture(),     W / 2, H / 2, 8, 8);

        glfwDestroyWindow(window);
        glfwTerminate();
        return failures;
    }

    // ================================================================================ plumbing

    static long window() {
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_ES_API);        // an ES context, not desktop GL
        glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_EGL_CONTEXT_API);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 2);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 0);

        long window = glfwCreateWindow(W, H, "glow-verify-es", NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create an OpenGL ES 2.0 context (needs EGL + libGLESv2 — Linux/Mesa)");

        glfwMakeContextCurrent(window);
        GLES.createCapabilities();
        currentWindow = window;
        glfwPollEvents();

        int[] fbw = new int[1], fbh = new int[1];
        glfwGetFramebufferSize(window, fbw, fbh);
        glViewport(0, 0, fbw[0], fbh[0]);
        fbW = fbw[0];
        fbH = fbh[0];
        scaleX = fbw[0] / (double) W;
        scaleY = fbh[0] / (double) H;

        System.out.println("context: " + glGetString(GL_VERSION) + " / " + glGetString(GL_RENDERER));
        return window;
    }

    static double scaleX = 1, scaleY = 1;
    static int fbW = W, fbH = H;
    static long currentWindow;

    static void renderFrames(Runnable frame) {
        for (int i = 0; i < 3; i++) {
            glfwPollEvents();
            frame.run();
            glfwSwapBuffers(currentWindow);
        }
        glfwPollEvents();
        frame.run();
        glFinish();
    }

    static void showcase(String name, Scene scene, int x1, int y1, int x2, int y2) {
        showcase(name, scene, 0, x1, y1, x2, y2);
    }

    /** Renders a scene at {@code t=0} (pumping wall-clock warmup frames for streaming budgets) and requires the probe points to differ. */
    static void showcase(String name, Scene scene, long warmupMillis, int x1, int y1, int x2, int y2) {
        long until = System.currentTimeMillis() + warmupMillis;
        do {
            glfwPollEvents();
            scene.render(fbW, fbH, 0.0);
            glfwSwapBuffers(currentWindow);
        } while (System.currentTimeMillis() < until);

        renderFrames(() -> scene.render(fbW, fbH, 0.0));
        probeDiffers("es/" + name, x1, y1, x2, y2);
    }

    static void probeDiffers(String name, int x1, int y1, int x2, int y2) {
        int[] a = pixel(x1, y1), b = pixel(x2, y2);
        boolean pass = Math.abs(a[0] - b[0]) > TOLERANCE
                || Math.abs(a[1] - b[1]) > TOLERANCE
                || Math.abs(a[2] - b[2]) > TOLERANCE;

        checks++;
        if (!pass) failures++;
        System.out.printf("%-24s (%3d,%3d,%3d) vs (%3d,%3d,%3d) must differ  %s%n",
                name, a[0], a[1], a[2], b[0], b[1], b[2], pass ? "ok" : "FAIL");
    }

    static void probe(String name, int x, int y, int r, int g, int b) {
        int[] a = pixel(x, y);
        boolean pass = Math.abs(a[0] - r) <= TOLERANCE && Math.abs(a[1] - g) <= TOLERANCE && Math.abs(a[2] - b) <= TOLERANCE;

        checks++;
        if (!pass) failures++;
        System.out.printf("%-24s expected (%3d,%3d,%3d)  got (%3d,%3d,%3d)  %s%n",
                name, r, g, b, a[0], a[1], a[2], pass ? "ok" : "FAIL");
    }

    static int[] pixel(int x, int y) {
        ByteBuffer pixel = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder());
        glReadPixels((int) (x * scaleX), (int) (y * scaleY), 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixel);
        return new int[] { pixel.get(0) & 0xFF, pixel.get(1) & 0xFF, pixel.get(2) & 0xFF };
    }
}
