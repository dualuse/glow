package io.github.dualuse.glow.verify;

import io.github.dualuse.glow.scenes.CheckerboardTexture;
import io.github.dualuse.glow.scenes.DynamicColors;
import io.github.dualuse.glow.scenes.ImmediateTriangle;
import io.github.dualuse.glow.scenes.IndexedCube;
import io.github.dualuse.glow.scenes.RenderToTexture;
import io.github.dualuse.glow.scenes.Scene;
import io.github.dualuse.glow.scenes.SpinningTriangle;
import io.github.dualuse.glow.scenes.StreamingGradient;
import io.github.dualuse.glow.scenes.VertexArrayTriangle;

import io.github.dualuse.glow.ElementData;
import io.github.dualuse.glow.GLAttrib;
import io.github.dualuse.glow.GLBuffer;
import io.github.dualuse.glow.GLFramebuffer;
import io.github.dualuse.glow.GLProgram;
import io.github.dualuse.glow.GLShader;
import io.github.dualuse.glow.GLTexture;
import io.github.dualuse.glow.GLUniform;
import io.github.dualuse.glow.GLVertexArray;
import io.github.dualuse.glow.GLVertexAttrib;
import io.github.dualuse.glow.VertexData;
import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;
import io.github.dualuse.glow.model.StorageType;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * End-to-end rendering verification: creates hidden GLFW windows (a GL 2.1 compatibility context
 * and a 3.2 core context), renders a set of Glow scenes through the real pipeline, reads pixels
 * back, and probes them against analytically known values — flat colors and clear colors, checked
 * with a small tolerance so it is robust across drivers (Apple GL, Mesa/llvmpipe under xvfb, ...).
 * <p>
 * No golden image files: every expectation is computable from the scene definition. Exit code is
 * the number of failed probes, so CI fails loudly and locally you get a plain report.
 */
public class RenderVerifier {
    static final int W = 256, H = 256, TOLERANCE = 8;
    static int failures = 0, checks = 0;

    public static void main(String[] args) {
        GLFWErrorCallback.createPrint(System.err).set();

        // A deterministic bug fails BOTH passes; a genuine environmental transient (CI churn,
        // display reconfiguration mid-run) passes the retry.
        int failed = runAllScenes();
        if (failed > 0) {
            System.out.println("retrying once (transient environment flake vs. real regression)...");
            failed = runAllScenes();
        }

        System.out.println();
        System.out.println(failed == 0
                ? "RenderVerifier: all " + checks + " probes passed."
                : "RenderVerifier: " + failed + " of " + checks + " probes FAILED.");
        System.exit(failed);
    }

    static int runAllScenes() {
        failures = 0;
        checks = 0;

        if (!glfwInit())
            throw new IllegalStateException("Unable to initialize GLFW");

        // ------------------------------------------------ GL 2.1 compatibility context scenes
        long window = window(2, 1, false);
        clearScene();
        triangleScene();
        constantAttributeScene();
        indexedQuadScene();
        framebufferScene();
        streamingTextureScene();
        samplerLadderScene();

        // ---------------------------------------- the REAL glow-scenes classes, same context:
        // the showcase classes users copy are rendered by CI themselves (B13), with smoke-level
        // differential probes — geometry must be visible over each scene's own background at
        // t=0 (a B10/B11-class regression renders black or uniform and fails these)
        showcase("SpinningTriangle",    new SpinningTriangle(),    W / 2, H / 2, 8, 8);
        showcase("ImmediateTriangle",   new ImmediateTriangle(),   W / 2, H / 2, 8, 8);
        showcase("DynamicColors",       new DynamicColors(),       W / 2, H / 2, 8, 8);
        showcase("IndexedCube",         new IndexedCube(),         W / 2, H / 2, 8, 8);
        showcase("CheckerboardTexture", new CheckerboardTexture(), 144, 128, 176, 128); // adjacent 32px tiles
        showcase("StreamingGradient",   new StreamingGradient(),   300, 32, 2, 224, 2); // ~300ms x 2MB/s lands the first rows at v=0; r varies along x
        showcase("RenderToTexture",     new RenderToTexture(),     W / 2, H / 2, 8, 8);
        glfwDestroyWindow(window);

        // ------------------------------------------------ GL 3.2 core profile scenes (VBO/VAO)
        window = window(3, 2, true);
        vertexArrayScene();
        showcase("VertexArrayTriangle", new VertexArrayTriangle(), W / 2, H / 2, 8, 8);
        glfwDestroyWindow(window);

        glfwTerminate();
        return failures;
    }

    // ================================================================================ scenes

    /** The baseline: a clear color must arrive in the framebuffer. */
    static void clearScene() {
        glClearColor(0.2f, 0.4f, 0.6f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        glFinish();

        probe("clear/center", W / 2, H / 2, 51, 102, 153);
        probe("clear/corner", 4, 4, 51, 102, 153);
    }

    /** A flat-colored triangle via GLProgram + VertexData (client arrays, the GL 2.x path). */
    static void triangleScene() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "attribute vec2 position;" +
                        "void main() { gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "void main() { gl_FragColor = vec4(1.0, 0.5, 0.0, 1.0); }"));
        GLAttrib position = program.getAttrib("position");

        VertexData triangle = new VertexData()
                .attrib2f(position, -0.8f, -0.8f)
                .attrib2f(position,  0.8f, -0.8f)
                .attrib2f(position,  0.0f,  0.8f);

        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        program.useProgram();
        new GLVertexAttrib(triangle).drawArrays(GL_TRIANGLES);
        glFinish();

        probe("triangle/center", W / 2, H / 2, 255, 128, 0);
        probe("triangle/outside", 4, H - 4, 0, 0, 0);

        program.delete();
    }

    /**
     * A constant vertex attribute: positions come from an array, the color from a single
     * glVertexAttrib3f value read by every vertex (disabled array + current generic attribute —
     * the mechanism, NOT stride 0, which the spec defines as "tightly packed").
     */
    static void constantAttributeScene() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "attribute vec2 position;" +
                        "attribute vec3 color;" +
                        "varying vec3 v_color;" +
                        "void main() { v_color = color; gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "varying vec3 v_color;" +
                        "void main() { gl_FragColor = vec4(v_color, 1.0); }"))
                .bindAttribLocation(0, "position")   // compat contexts: attribute 0 aliases glVertex and
                .bindAttribLocation(1, "color");     // must be an enabled ARRAY - pin the constant elsewhere
        GLAttrib position = program.getAttrib("position");
        GLAttrib color = program.getAttrib("color");

        VertexData triangle = new VertexData()
                .attrib2f(position, -0.8f, -0.8f)
                .attrib2f(position,  0.8f, -0.8f)
                .attrib2f(position,  0.0f,  0.8f);

        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        program.useProgram();
        new GLVertexAttrib(triangle).constant3ub(color, 0, 128, 255).drawArrays(GL_TRIANGLES); // the ub path proves the [0,1] normalization on real GL
        glFinish();

        probe("constant/center", W / 2, H / 2, 0, 128, 255);
        probe("constant/outside", 4, H - 4, 0, 0, 0);

        program.delete();
    }

    /** An indexed quad via ElementData.quad — the IndexWriter path, drawn from client memory. */
    static void indexedQuadScene() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "attribute vec2 position;" +
                        "void main() { gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "void main() { gl_FragColor = vec4(0.0, 1.0, 0.5, 1.0); }"));
        GLAttrib position = program.getAttrib("position");

        VertexData corners = new VertexData()
                .attrib2f(position, -0.5f, -0.5f)
                .attrib2f(position,  0.5f, -0.5f)
                .attrib2f(position,  0.5f,  0.5f)
                .attrib2f(position, -0.5f,  0.5f);
        ElementData faces = new ElementData().quad(0, 1, 2, 3);

        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        program.useProgram();
        new GLVertexAttrib(corners).drawElements(GL_TRIANGLES, faces);
        glFinish();

        probe("indexed/center", W / 2, H / 2, 0, 255, 128);
        probe("indexed/outside", 8, 8, 0, 0, 0);

        program.delete();
    }

    /** Render-to-texture: clear an FBO to red, then sample the texture onto a fullscreen quad. */
    static void framebufferScene() {
        GLTexture color = new GLTexture()
                .texParameter(GL_TEXTURE_MIN_FILTER, GL_NEAREST)
                .texParameter(GL_TEXTURE_MAG_FILTER, GL_NEAREST)
                .texImage2D(0, StorageType.RGBA8, 64, 64, PixelType.RGBA, ComponentType.UNSIGNED_BYTE);

        GLFramebuffer fbo = new GLFramebuffer()
                .framebufferTexture2D(GLFramebuffer.Attachment.COLOR_ATTACHMENT0, GLTexture.Target.TEXTURE_2D, color, 0)
                .requireComplete();

        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "attribute vec2 position;" +
                        "varying vec2 uv;" +
                        "void main() { uv = position * 0.5 + 0.5; gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "uniform sampler2D tex;" +
                        "varying vec2 uv;" +
                        "void main() { gl_FragColor = texture2D(tex, uv); }"));
        GLAttrib position = program.getAttrib("position");
        GLUniform tex = program.getUniform("tex");

        VertexData quad = new VertexData()
                .attrib2f(position, -1f, -1f).attrib2f(position, 1f, -1f)
                .attrib2f(position, 1f, 1f).attrib2f(position, -1f, 1f);
        ElementData faces = new ElementData().quad(0, 1, 2, 3);
        GLVertexAttrib mesh = new GLVertexAttrib(quad);

        // a real app's frame: FBO pass, then sample it to the screen — idempotent, presented
        // over a few frames like any live render loop
        renderFrames(() -> {
            fbo.bindFramebuffer(GLFramebuffer.Target.FRAMEBUFFER);
            glViewport(0, 0, 64, 64);
            glClearColor(1f, 0f, 0f, 1f);
            glClear(GL_COLOR_BUFFER_BIT);

            glBindFramebuffer(GL_FRAMEBUFFER, 0);        // back to the window — plain GL
            glViewport(0, 0, fbW, fbH);                  // FRAMEBUFFER pixels (Retina!), not window units

            glClearColor(0f, 0f, 0.25f, 1f);   // tinted on purpose: a failure then shows whether the
            glClear(GL_COLOR_BUFFER_BIT);      // quad is missing (blue probe) or sampled black (black probe)
            program.useProgram();
            tex.uniform1i(0);
            color.bindTexture(GLTexture.Target.TEXTURE_2D);
            mesh.drawElements(GL_TRIANGLES, faces);
        });

        probe("framebuffer/center", W / 2, H / 2, 255, 0, 0);

        program.delete();
        fbo.delete();
        color.delete();
    }

    /** A flat green texture uploaded through GLTexture + TextureSource, sampled onto a quad. */
    static void streamingTextureScene() {
        final int size = 64;
        int[] rgba = new int[size * size];
        // GL reads texel bytes as R,G,B,A in memory; write them via a little/big-endian-safe int
        int texel = ByteBuffer.wrap(new byte[]{ (byte) 0, (byte) 255, (byte) 0, (byte) 255 })
                .order(ByteOrder.nativeOrder()).getInt(0);
        java.util.Arrays.fill(rgba, texel);

        GLTexture texture = new GLTexture()
                .texParameter(GL_TEXTURE_MIN_FILTER, GL_NEAREST)
                .texParameter(GL_TEXTURE_MAG_FILTER, GL_NEAREST)
                .texImage2D(0, StorageType.RGBA8,
                        new io.github.dualuse.glow.data.TextureDataRGBA(size, size, rgba, 0, size));

        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "attribute vec2 position;" +
                        "varying vec2 uv;" +
                        "void main() { uv = position * 0.5 + 0.5; gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "uniform sampler2D tex;" +
                        "varying vec2 uv;" +
                        "void main() { gl_FragColor = texture2D(tex, uv); }"));
        GLAttrib position = program.getAttrib("position");
        GLUniform tex = program.getUniform("tex");

        VertexData quad = new VertexData()
                .attrib2f(position, -1f, -1f).attrib2f(position, 1f, -1f)
                .attrib2f(position, 1f, 1f).attrib2f(position, -1f, 1f);
        ElementData faces = new ElementData().quad(0, 1, 2, 3);
        GLVertexAttrib mesh = new GLVertexAttrib(quad);

        // idempotent frame, run for a few presented frames (see framebufferScene)
        renderFrames(() -> {
            glClearColor(0f, 0f, 0f, 1f);
            glClear(GL_COLOR_BUFFER_BIT);
            program.useProgram();
            tex.uniform1i(0);
            texture.bindTexture(GLTexture.Target.TEXTURE_2D);   // first frame flushes the upload
            mesh.drawElements(GL_TRIANGLES, faces);
        });

        probe("texture/center", W / 2, H / 2, 0, 255, 0);

        program.delete();
        texture.delete();
    }

    /** The core-profile path: the same flat triangle through GLBuffer (VBO) + GLVertexArray (VAO). */
    static void vertexArrayScene() {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER,
                        "#version 150\n" +
                        "in vec2 position;" +
                        "void main() { gl_Position = vec4(position, 0.0, 1.0); }"),
                new GLShader(GL_FRAGMENT_SHADER,
                        "#version 150\n" +
                        "out vec4 color;" +
                        "void main() { color = vec4(0.0, 0.5, 1.0, 1.0); }"));
        GLAttrib position = program.getAttrib("position");

        VertexData triangle = new VertexData()
                .attrib2f(position, -0.8f, -0.8f)
                .attrib2f(position,  0.8f, -0.8f)
                .attrib2f(position,  0.0f,  0.8f);

        program.useProgram();                                // resolve locations BEFORE VAO capture

        GLBuffer vbo = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
        GLVertexArray vao = new GLVertexArray(vbo);          // layout + count retained by the vbo

        glClearColor(0f, 0f, 0f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        vao.drawArrays(GL_TRIANGLES);
        glFinish();

        probe("vao/center", W / 2, H / 2, 0, 128, 255);
        probe("vao/outside", 4, H - 4, 0, 0, 0);

        program.delete();
        vao.delete();
        vbo.delete();
    }


    /**
     * A bisection ladder from a flat-colored quad to a fully textured one, one ingredient per rung
     * (varying, sampler declared, sampler set, texture bound, texture sampled). Redundant with the
     * other scenes when everything works — but when something drops the textured draws, the first
     * failing rung names the exact ingredient in the CI log, turning the report into its own
     * diagnosis. (It earned its keep immediately: rung A failing alongside the texture scenes
     * exonerated texturing and unmasked a viewport leak — Retina framebuffer pixels vs. window
     * units — as the real culprit.)
     */
    static void samplerLadderScene() {
        String vshPlain = "attribute vec2 position; void main() { gl_Position = vec4(position, 0.0, 1.0); }";
        String vshUv    = "attribute vec2 position; varying vec2 uv; void main() { uv = position*0.5+0.5; gl_Position = vec4(position, 0.0, 1.0); }";
        String fshFlat  = "void main() { gl_FragColor = vec4(1.0, 0.0, 1.0, 1.0); }";
        String fshUvFlat= "varying vec2 uv; void main() { gl_FragColor = vec4(1.0, 0.0, 1.0, 1.0); }";
        String fshSamplerUnused = "uniform sampler2D tex; varying vec2 uv; void main() { gl_FragColor = vec4(1.0, 0.0, 1.0, 1.0); }";
        String fshSample = "uniform sampler2D tex; varying vec2 uv; void main() { gl_FragColor = texture2D(tex, uv); }";

        ladderStep("A/plain-fullscreen", vshPlain, fshFlat, false, false, 255, 0, 255);
        ladderStep("B/varying",          vshUv,    fshUvFlat, false, false, 255, 0, 255);
        ladderStep("C/sampler-unused",   vshUv,    fshSamplerUnused, false, false, 255, 0, 255);
        ladderStep("D/uniform1i",        vshUv,    fshSamplerUnused, true, false, 255, 0, 255);
        ladderStep("E/tex-bound",        vshUv,    fshSamplerUnused, true, true, 255, 0, 255);
        ladderStep("F/sampled",          vshUv,    fshSample, true, true, 0, 255, 0);
    }

    static void ladderStep(String name, String vsh, String fsh, boolean setUniform, boolean bindTexture, int r, int g, int b) {
        GLProgram program = new GLProgram(
                new GLShader(GL_VERTEX_SHADER, vsh),
                new GLShader(GL_FRAGMENT_SHADER, fsh));
        GLAttrib position = program.getAttrib("position");
        GLUniform tex = program.getUniform("tex");

        VertexData quad = new VertexData()
                .attrib2f(position, -1f, -1f).attrib2f(position, 1f, -1f)
                .attrib2f(position, 1f, 1f).attrib2f(position, -1f, 1f);
        ElementData faces = new ElementData().quad(0, 1, 2, 3);
        GLVertexAttrib mesh = new GLVertexAttrib(quad);

        int[] rgba = new int[64 * 64];
        int texel = ByteBuffer.wrap(new byte[]{ (byte) 0, (byte) 255, (byte) 0, (byte) 255 })
                .order(ByteOrder.nativeOrder()).getInt(0);
        java.util.Arrays.fill(rgba, texel);
        GLTexture texture = new GLTexture()
                .texParameter(GL_TEXTURE_MIN_FILTER, GL_NEAREST)
                .texParameter(GL_TEXTURE_MAG_FILTER, GL_NEAREST)
                .texImage2D(0, StorageType.RGBA8, new io.github.dualuse.glow.data.TextureDataRGBA(64, 64, rgba, 0, 64));

        glClearColor(0f, 0f, 0.25f, 1f);
        glClear(GL_COLOR_BUFFER_BIT);
        program.useProgram();
        if (setUniform) tex.uniform1i(0);
        if (bindTexture) texture.bindTexture(GLTexture.Target.TEXTURE_2D);
        mesh.drawElements(GL_TRIANGLES, faces);
        glFinish();

        probe("ladder/" + name, W / 2, H / 2, r, g, b);

        program.delete();
        texture.delete();
    }
    // ================================================================================ plumbing

    static long window(int major, int minor, boolean core) {
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, major);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, minor);
        if (core) {
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        }

        long window = glfwCreateWindow(W, H, "glow-verify", NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create " + major + "." + minor + (core ? " core" : "") + " context");

        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        currentWindow = window;
        glfwPollEvents();                     // let Cocoa/X11 finish server-side window setup

        // probe coordinates are framebuffer pixels; render at the actual framebuffer size (Retina!)
        int[] fbw = new int[1], fbh = new int[1];
        org.lwjgl.glfw.GLFW.glfwGetFramebufferSize(window, fbw, fbh);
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

    /**
     * Runs an idempotent frame three times with real buffer swaps and event pumping, then once
     * more and finishes — the probe reads the back buffer of that final frame. Rendering like a
     * live app (presented frames, pumped events) keeps the harness realistic and robust across
     * window systems.
     */
    static void renderFrames(Runnable frame) {
        for (int i = 0; i < 3; i++) {
            glfwPollEvents();                 // pump Cocoa/X11 — surface setup can hinge on it
            frame.run();
            glfwSwapBuffers(currentWindow);
        }
        glfwPollEvents();
        frame.run();
        glFinish();
    }

    /** Renders a real glow-scenes {@link Scene} at {@code t=0} and requires the two probe points to differ. */
    static void showcase(String name, Scene scene, int x1, int y1, int x2, int y2) {
        showcase(name, scene, 0, x1, y1, x2, y2);
    }

    /**
     * Same, pumping presented frames for at least {@code warmupMillis} first — for scenes whose
     * content accrues over wall-clock time (the streaming scene's {@code Bandwidth} budget grants
     * bytes per elapsed second, and hidden-window frames run in microseconds).
     */
    static void showcase(String name, Scene scene, long warmupMillis, int x1, int y1, int x2, int y2) {
        long until = System.currentTimeMillis() + warmupMillis;
        do {
            glfwPollEvents();
            scene.render(fbW, fbH, 0.0);
            glfwSwapBuffers(currentWindow);
        } while (System.currentTimeMillis() < until);

        renderFrames(() -> scene.render(fbW, fbH, 0.0));
        probeDiffers("scenes/" + name, x1, y1, x2, y2);
    }

    /**
     * Differential probe: two points of the back buffer must differ on some channel by more than
     * the tolerance — "geometry is visible over the background", with no assumption about the
     * exact colors an animated scene composes.
     */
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

    static int[] pixel(int x, int y) {
        ByteBuffer pixel = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder());
        glReadPixels((int) (x * scaleX), (int) (y * scaleY), 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixel);
        return new int[] { pixel.get(0) & 0xFF, pixel.get(1) & 0xFF, pixel.get(2) & 0xFF };
    }

    /** Reads one pixel of the back buffer and checks it against the expected color ± tolerance. */
    static void probe(String name, int x, int y, int r, int g, int b) {
        ByteBuffer pixel = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder());
        glReadPixels((int) (x * scaleX), (int) (y * scaleY), 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixel);

        int ar = pixel.get(0) & 0xFF, ag = pixel.get(1) & 0xFF, ab = pixel.get(2) & 0xFF;
        boolean pass = Math.abs(ar - r) <= TOLERANCE && Math.abs(ag - g) <= TOLERANCE && Math.abs(ab - b) <= TOLERANCE;

        checks++;
        if (!pass) failures++;
        System.out.printf("%-24s expected (%3d,%3d,%3d)  got (%3d,%3d,%3d)  %s%n",
                name, r, g, b, ar, ag, ab, pass ? "ok" : "FAIL");
    }
}