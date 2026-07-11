package io.github.dualuse.glow;

import java.nio.Buffer;

/**
 * The GLAM contract ("GL Abstract Model"): the complete static GL surface that {@code glow-core}
 * and Glow applications may call.
 * <p>
 * Every {@code glam-*} provider module ships a class with this exact fully-qualified name and this
 * exact set of {@code public static} signatures, backed by a concrete GL binding (LWJGL OpenGL,
 * LWJGL OpenGL ES, Android OpenGL ES). {@code glow-core} compiles against <em>this</em> contract
 * (as {@code compileOnlyApi}, re-exporting it to its consumers' compile classpaths); at runtime
 * exactly one real provider sits on the classpath and the identical calls resolve to it — a
 * compile-time-swappable static facade with zero dispatch cost.
 * <p>
 * Conventions of the contract:
 * <ul>
 *   <li>Android-style array signatures where GL writes into arrays:
 *       {@code (int n, int[] names, int offset)} — the least-common-denominator backend.</li>
 *   <li>{@code long} byte offsets for buffer-object variants of {@code glVertexAttribPointer} /
 *       {@code glDrawElements}; {@code Buffer} overloads address client memory. All {@code Buffer}
 *       arguments must be <b>direct</b> NIO buffers — heap (array-backed) buffers have no native
 *       address and are rejected with an {@code IllegalArgumentException} by the LWJGL providers,
 *       matching Android's behavior. And {@code glVertexAttribPointer(..., Buffer)} retains only
 *       the raw <em>pointer</em>: keep the buffer strongly referenced (and unmodified) until the
 *       draw call that consumes it has executed — a garbage-collected direct buffer is a dangling
 *       native pointer.</li>
 *   <li>{@code glGetIntegerv}/{@code glGetFloatv} arrays must (beyond {@code offset}) be at least
 *       as large as the queried pname's full value count; slots GL does not write are zeroed by
 *       the LWJGL providers and left untouched by Android.</li>
 *   <li>ES 2.0/3.0-safe names only ({@code glClearDepthf}, no {@code GL_QUADS}); desktop-only GL
 *       is reached through the platform binding directly — Glow intertwines with raw GL.</li>
 * </ul>
 * This contract artifact throws {@link MissingProviderException} from every method; it exists to
 * be compiled against and to make a missing runtime provider loudly obvious.
 */
public final class GLMethods implements GLConstants, GLErrors {
    private GLMethods() {}

    // Frame operations
    public static void glClear(int mask) { unsupported(); }
    public static void glClearColor(float red, float green, float blue, float alpha) { unsupported(); }
    public static void glClearDepthf(float depth) { unsupported(); }
    public static void glClearStencil(int s) { unsupported(); }
    public static void glViewport(int x, int y, int width, int height) { unsupported(); }
    public static void glScissor(int x, int y, int width, int height) { unsupported(); }
    public static void glFinish() { unsupported(); }
    public static void glFlush() { unsupported(); }

    // State
    public static void glEnable(int cap) { unsupported(); }
    public static void glDisable(int cap) { unsupported(); }
    public static boolean glIsEnabled(int cap) { unsupported(); return false; }
    public static void glBlendFunc(int sfactor, int dfactor) { unsupported(); }
    public static void glBlendFuncSeparate(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) { unsupported(); }
    public static void glBlendEquation(int mode) { unsupported(); }
    public static void glBlendColor(float red, float green, float blue, float alpha) { unsupported(); }
    public static void glDepthFunc(int func) { unsupported(); }
    public static void glDepthMask(boolean flag) { unsupported(); }
    public static void glDepthRangef(float n, float f) { unsupported(); }
    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) { unsupported(); }
    public static void glStencilFunc(int func, int ref, int mask) { unsupported(); }
    public static void glStencilFuncSeparate(int face, int func, int ref, int mask) { unsupported(); }
    public static void glStencilOp(int fail, int zfail, int zpass) { unsupported(); }
    public static void glStencilOpSeparate(int face, int sfail, int dpfail, int dppass) { unsupported(); }
    public static void glStencilMask(int mask) { unsupported(); }
    public static void glStencilMaskSeparate(int face, int mask) { unsupported(); }
    public static void glSampleCoverage(float value, boolean invert) { unsupported(); }
    public static void glCullFace(int mode) { unsupported(); }
    public static void glFrontFace(int mode) { unsupported(); }
    public static void glLineWidth(float width) { unsupported(); }
    public static void glPolygonOffset(float factor, float units) { unsupported(); }

    // Vertex specification & drawing
    public static void glEnableVertexAttribArray(int index) { unsupported(); }
    public static void glDisableVertexAttribArray(int index) { unsupported(); }
    public static void glVertexAttrib1f(int index, float x) { unsupported(); }
    public static void glVertexAttrib2f(int index, float x, float y) { unsupported(); }
    public static void glVertexAttrib3f(int index, float x, float y, float z) { unsupported(); }
    public static void glVertexAttrib4f(int index, float x, float y, float z, float w) { unsupported(); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) { unsupported(); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) { unsupported(); }
    public static void glDrawArrays(int mode, int first, int count) { unsupported(); }
    public static void glDrawElements(int mode, int count, int type, Buffer indices) { unsupported(); }
    public static void glDrawElements(int mode, int count, int type, long offset) { unsupported(); }

    // Buffer objects
    public static void glGenBuffers(int n, int[] buffers, int offset) { unsupported(); }
    public static void glDeleteBuffers(int n, int[] buffers, int offset) { unsupported(); }
    public static void glBindBuffer(int target, int buffer) { unsupported(); }
    public static void glBufferData(int target, int size, Buffer data, int usage) { unsupported(); }
    public static void glBufferSubData(int target, int offset, int size, Buffer data) { unsupported(); }
    public static void glGetBufferParameteriv(int target, int pname, int[] params, int offset) { unsupported(); }

    // Vertex array objects
    public static void glGenVertexArrays(int n, int[] arrays, int offset) { unsupported(); }
    public static void glDeleteVertexArrays(int n, int[] arrays, int offset) { unsupported(); }
    public static void glBindVertexArray(int array) { unsupported(); }

    // Textures
    public static void glActiveTexture(int texture) { unsupported(); }
    public static void glBindTexture(int target, int texture) { unsupported(); }
    public static void glGenTextures(int n, int[] textures, int offset) { unsupported(); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { unsupported(); }
    public static void glTexParameteri(int target, int pname, int param) { unsupported(); }
    public static void glTexParameterf(int target, int pname, float param) { unsupported(); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) { unsupported(); }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) { unsupported(); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) { unsupported(); }
    public static void glCopyTexImage2D(int target, int level, int internalformat, int x, int y, int width, int height, int border) { unsupported(); }
    public static void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height) { unsupported(); }
    public static void glGenerateMipmap(int target) { unsupported(); }
    public static void glPixelStorei(int pname, int param) { unsupported(); }
    public static void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels) { unsupported(); }

    // Programs & shaders
    public static int glCreateProgram() { unsupported(); return 0; }
    public static void glDeleteProgram(int program) { unsupported(); }
    public static int glCreateShader(int type) { unsupported(); return 0; }
    public static void glDeleteShader(int shader) { unsupported(); }
    public static void glShaderSource(int shader, String string) { unsupported(); }
    public static void glCompileShader(int shader) { unsupported(); }
    public static void glAttachShader(int program, int shader) { unsupported(); }
    public static void glDetachShader(int program, int shader) { unsupported(); }
    public static void glLinkProgram(int program) { unsupported(); }
    public static void glValidateProgram(int program) { unsupported(); }
    public static void glUseProgram(int program) { unsupported(); }
    public static void glBindAttribLocation(int program, int index, String name) { unsupported(); }
    public static int glGetAttribLocation(int program, String name) { unsupported(); return -1; }
    public static int glGetUniformLocation(int program, String name) { unsupported(); return -1; }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) { unsupported(); }
    public static String glGetActiveUniform(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { unsupported(); return null; }
    public static String glGetActiveAttrib(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { unsupported(); return null; }
    public static String glGetProgramInfoLog(int program) { unsupported(); return null; }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) { unsupported(); }
    public static String glGetShaderInfoLog(int shader) { unsupported(); return null; }

    // Uniforms
    public static void glUniform1i(int location, int x) { unsupported(); }
    public static void glUniform1iv(int location, int count, int[] v, int offset) { unsupported(); }
    public static void glUniform2iv(int location, int count, int[] v, int offset) { unsupported(); }
    public static void glUniform3iv(int location, int count, int[] v, int offset) { unsupported(); }
    public static void glUniform4iv(int location, int count, int[] v, int offset) { unsupported(); }
    public static void glUniform1f(int location, float x) { unsupported(); }
    public static void glUniform2f(int location, float x, float y) { unsupported(); }
    public static void glUniform3f(int location, float x, float y, float z) { unsupported(); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { unsupported(); }
    public static void glUniform1fv(int location, int count, float[] v, int offset) { unsupported(); }
    public static void glUniform2fv(int location, int count, float[] v, int offset) { unsupported(); }
    public static void glUniform3fv(int location, int count, float[] v, int offset) { unsupported(); }
    public static void glUniform4fv(int location, int count, float[] v, int offset) { unsupported(); }
    public static void glUniformMatrix2fv(int location, int count, boolean transpose, float[] value, int offset) { unsupported(); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) { unsupported(); }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) { unsupported(); }

    // Renderbuffers
    public static void glBindRenderbuffer(int target, int renderbuffer) { unsupported(); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { unsupported(); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { unsupported(); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) { unsupported(); }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) { unsupported(); }

    // Framebuffers
    public static void glBindFramebuffer(int target, int framebuffer) { unsupported(); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) { unsupported(); }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) { unsupported(); }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) { unsupported(); }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) { unsupported(); }
    public static int glCheckFramebufferStatus(int target) { unsupported(); return 0; }
    public static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) { unsupported(); }

    // Error handling & queries
    public static int glGetError() { unsupported(); return 0; }
    public static void glGetIntegerv(int pname, int[] params, int offset) { unsupported(); }
    public static void glGetFloatv(int pname, float[] params, int offset) { unsupported(); }
    public static void glGetBooleanv(int pname, boolean[] params, int offset) { unsupported(); }
    public static int glGetInteger(int pname) { unsupported(); return -1; }
    public static String glGetString(int name) { unsupported(); return null; }

    /////////////////////////////////////////// INTERNAL HELPER FUNCTIONS  ///////////////////////////////////
    private static void unsupported() {
        throw new MissingProviderException();
    }
}