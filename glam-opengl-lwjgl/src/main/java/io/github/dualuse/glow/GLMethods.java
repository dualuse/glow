package io.github.dualuse.glow;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL42;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/**
 * Desktop OpenGL provider of the GLAM contract, backed by LWJGL 3.
 * <p>
 * Signatures mirror {@code glam-api} exactly (verified by the {@code checkGlamParity} build
 * task). ES-flavoured contract names map onto their identical desktop siblings
 * ({@code glClearDepthf} → {@code glClearDepth}); {@code glTexStorage2D} falls back to a
 * level-by-level {@code glTexImage2D} allocation on contexts older than GL 4.2 /
 * ARB_texture_storage (notably macOS core profiles, which cap at GL 4.1).
 */
public final class GLMethods implements GLConstants, GLErrors {
    private GLMethods() {}

    // Frame operations
    public static void glClear(int mask) { GL11.glClear(mask); }
    public static void glClearColor(float red, float green, float blue, float alpha) { GL11.glClearColor(red, green, blue, alpha); }
    public static void glClearDepthf(float depth) { GL11.glClearDepth(depth); }
    public static void glClearStencil(int s) { GL11.glClearStencil(s); }
    public static void glViewport(int x, int y, int width, int height) { GL11.glViewport(x, y, width, height); }
    public static void glScissor(int x, int y, int width, int height) { GL11.glScissor(x, y, width, height); }
    public static void glFinish() { GL11.glFinish(); }
    public static void glFlush() { GL11.glFlush(); }

    // State
    public static void glEnable(int cap) { GL11.glEnable(cap); }
    public static void glDisable(int cap) { GL11.glDisable(cap); }
    public static boolean glIsEnabled(int cap) { return GL11.glIsEnabled(cap); }
    public static void glBlendFunc(int sfactor, int dfactor) { GL11.glBlendFunc(sfactor, dfactor); }
    public static void glBlendFuncSeparate(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) { GL14.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha); }
    public static void glBlendEquation(int mode) { GL14.glBlendEquation(mode); }
    public static void glBlendColor(float red, float green, float blue, float alpha) { GL14.glBlendColor(red, green, blue, alpha); }
    public static void glDepthFunc(int func) { GL11.glDepthFunc(func); }
    public static void glDepthMask(boolean flag) { GL11.glDepthMask(flag); }
    public static void glDepthRangef(float n, float f) { GL11.glDepthRange(n, f); }
    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) { GL11.glColorMask(red, green, blue, alpha); }
    public static void glStencilFunc(int func, int ref, int mask) { GL11.glStencilFunc(func, ref, mask); }
    public static void glStencilFuncSeparate(int face, int func, int ref, int mask) { GL20.glStencilFuncSeparate(face, func, ref, mask); }
    public static void glStencilOp(int fail, int zfail, int zpass) { GL11.glStencilOp(fail, zfail, zpass); }
    public static void glStencilOpSeparate(int face, int sfail, int dpfail, int dppass) { GL20.glStencilOpSeparate(face, sfail, dpfail, dppass); }
    public static void glStencilMask(int mask) { GL11.glStencilMask(mask); }
    public static void glStencilMaskSeparate(int face, int mask) { GL20.glStencilMaskSeparate(face, mask); }
    public static void glSampleCoverage(float value, boolean invert) { GL13.glSampleCoverage(value, invert); }
    public static void glCullFace(int mode) { GL11.glCullFace(mode); }
    public static void glFrontFace(int mode) { GL11.glFrontFace(mode); }
    public static void glLineWidth(float width) { GL11.glLineWidth(width); }
    public static void glPolygonOffset(float factor, float units) { GL11.glPolygonOffset(factor, units); }

    // Vertex specification & drawing
    public static void glEnableVertexAttribArray(int index) { GL20.glEnableVertexAttribArray(index); }
    public static void glDisableVertexAttribArray(int index) { GL20.glDisableVertexAttribArray(index); }
    public static void glVertexAttrib1f(int index, float x) { GL20.glVertexAttrib1f(index, x); }
    public static void glVertexAttrib2f(int index, float x, float y) { GL20.glVertexAttrib2f(index, x, y); }
    public static void glVertexAttrib3f(int index, float x, float y, float z) { GL20.glVertexAttrib3f(index, x, y, z); }
    public static void glVertexAttrib4f(int index, float x, float y, float z, float w) { GL20.glVertexAttrib4f(index, x, y, z, w); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) {
        GL20.nglVertexAttribPointer(index, size, type, normalized, stride, address(pointer));
    }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) {
        GL20.glVertexAttribPointer(index, size, type, normalized, stride, offset);
    }
    public static void glDrawArrays(int mode, int first, int count) { GL11.glDrawArrays(mode, first, count); }
    public static void glDrawElements(int mode, int count, int type, Buffer indices) {
        GL11.nglDrawElements(mode, count, type, address(indices));
    }
    public static void glDrawElements(int mode, int count, int type, long offset) {
        GL11.glDrawElements(mode, count, type, offset);
    }

    // Buffer objects
    public static void glGenBuffers(int n, int[] buffers, int offset) { generate(n, buffers, offset, GL15::glGenBuffers); }
    public static void glDeleteBuffers(int n, int[] buffers, int offset) { delete(n, buffers, offset, GL15::glDeleteBuffers); }
    public static void glBindBuffer(int target, int buffer) { GL15.glBindBuffer(target, buffer); }
    public static void glBufferData(int target, int size, Buffer data, int usage) {
        if (data == null) GL15.glBufferData(target, size, usage);
        else GL15.nglBufferData(target, size, address(data), usage);
    }
    public static void glBufferSubData(int target, int offset, int size, Buffer data) {
        GL15.nglBufferSubData(target, offset, size, address(data));
    }
    public static void glGetBufferParameteriv(int target, int pname, int[] params, int offset) {
        params[offset] = GL15.glGetBufferParameteri(target, pname);
    }

    // Vertex array objects
    public static void glGenVertexArrays(int n, int[] arrays, int offset) { generate(n, arrays, offset, GL30::glGenVertexArrays); }
    public static void glDeleteVertexArrays(int n, int[] arrays, int offset) { delete(n, arrays, offset, GL30::glDeleteVertexArrays); }
    public static void glBindVertexArray(int array) { GL30.glBindVertexArray(array); }

    // Textures
    public static void glActiveTexture(int texture) { GL13.glActiveTexture(texture); }
    public static void glBindTexture(int target, int texture) { GL11.glBindTexture(target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) { generate(n, textures, offset, GL11::glGenTextures); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { delete(n, textures, offset, GL11::glDeleteTextures); }
    public static void glTexParameteri(int target, int pname, int param) { GL11.glTexParameteri(target, pname, param); }
    public static void glTexParameterf(int target, int pname, float param) { GL11.glTexParameterf(target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) {
        GL11.nglTexImage2D(target, level, internalformat, width, height, border, format, type, address(pixels));
    }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) {
        GL11.nglTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, address(pixels));
    }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        if (GL.getCapabilities().glTexStorage2D != 0L)
            GL42.glTexStorage2D(target, levels, internalformat, width, height);
        else { // pre-GL4.2 fallback (e.g. macOS core profile): allocate each mip level explicitly
            for (int level = 0, w = width, h = height; level < levels; level++, w = Math.max(1, w / 2), h = Math.max(1, h / 2))
                GL11.nglTexImage2D(target, level, internalformat, w, h, 0, formatFor(internalformat), typeFor(internalformat), 0L);
            // the real glTexStorage2D implies TEXTURE_MAX_LEVEL = levels-1; without the clamp a
            // texture with fewer levels than a full chain is mipmap-incomplete and samples black
            GL11.glTexParameteri(target, GL_TEXTURE_MAX_LEVEL, levels - 1);
        }
    }
    public static void glCopyTexImage2D(int target, int level, int internalformat, int x, int y, int width, int height, int border) {
        GL11.glCopyTexImage2D(target, level, internalformat, x, y, width, height, border);
    }
    public static void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height) {
        GL11.glCopyTexSubImage2D(target, level, xoffset, yoffset, x, y, width, height);
    }
    public static void glGenerateMipmap(int target) { GL30.glGenerateMipmap(target); }
    public static void glPixelStorei(int pname, int param) { GL11.glPixelStorei(pname, param); }
    public static void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels) {
        GL11.nglReadPixels(x, y, width, height, format, type, address(pixels));
    }

    // Programs & shaders
    public static int glCreateProgram() { return GL20.glCreateProgram(); }
    public static void glDeleteProgram(int program) { GL20.glDeleteProgram(program); }
    public static int glCreateShader(int type) { return GL20.glCreateShader(type); }
    public static void glDeleteShader(int shader) { GL20.glDeleteShader(shader); }
    public static void glShaderSource(int shader, String string) { GL20.glShaderSource(shader, string); }
    public static void glCompileShader(int shader) { GL20.glCompileShader(shader); }
    public static void glAttachShader(int program, int shader) { GL20.glAttachShader(program, shader); }
    public static void glDetachShader(int program, int shader) { GL20.glDetachShader(program, shader); }
    public static void glLinkProgram(int program) { GL20.glLinkProgram(program); }
    public static void glValidateProgram(int program) { GL20.glValidateProgram(program); }
    public static void glUseProgram(int program) { GL20.glUseProgram(program); }
    public static void glBindAttribLocation(int program, int index, String name) { GL20.glBindAttribLocation(program, index, name); }
    public static int glGetAttribLocation(int program, String name) { return GL20.glGetAttribLocation(program, name); }
    public static int glGetUniformLocation(int program, String name) { return GL20.glGetUniformLocation(program, name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) {
        params[offset] = GL20.glGetProgrami(program, pname);
    }
    public static String glGetActiveUniform(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer sz = stack.mallocInt(1), tp = stack.mallocInt(1);
            String name = GL20.glGetActiveUniform(program, index, sz, tp);
            size[sizeOffset] = sz.get(0);
            type[typeOffset] = tp.get(0);
            return name;
        }
    }
    public static String glGetActiveAttrib(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer sz = stack.mallocInt(1), tp = stack.mallocInt(1);
            String name = GL20.glGetActiveAttrib(program, index, sz, tp);
            size[sizeOffset] = sz.get(0);
            type[typeOffset] = tp.get(0);
            return name;
        }
    }
    public static String glGetProgramInfoLog(int program) { return GL20.glGetProgramInfoLog(program); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) {
        params[offset] = GL20.glGetShaderi(shader, pname);
    }
    public static String glGetShaderInfoLog(int shader) { return GL20.glGetShaderInfoLog(shader); }

    // Uniforms
    public static void glUniform1i(int location, int x) { GL20.glUniform1i(location, x); }
    public static void glUniform1iv(int location, int count, int[] v, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(count);
            buf.put(v, offset, count).flip();
            GL20.glUniform1iv(location, buf);
        }
    }
    public static void glUniform2iv(int location, int count, int[] v, int offset) { uniformiv(location, count, 2, v, offset, GL20::glUniform2iv); }
    public static void glUniform3iv(int location, int count, int[] v, int offset) { uniformiv(location, count, 3, v, offset, GL20::glUniform3iv); }
    public static void glUniform4iv(int location, int count, int[] v, int offset) { uniformiv(location, count, 4, v, offset, GL20::glUniform4iv); }
    public static void glUniform1f(int location, float x) { GL20.glUniform1f(location, x); }
    public static void glUniform2f(int location, float x, float y) { GL20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { GL20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { GL20.glUniform4f(location, x, y, z, w); }
    public static void glUniform1fv(int location, int count, float[] v, int offset) { uniformfv(location, count, 1, v, offset, GL20::glUniform1fv); }
    public static void glUniform2fv(int location, int count, float[] v, int offset) { uniformfv(location, count, 2, v, offset, GL20::glUniform2fv); }
    public static void glUniform3fv(int location, int count, float[] v, int offset) { uniformfv(location, count, 3, v, offset, GL20::glUniform3fv); }
    public static void glUniform4fv(int location, int count, float[] v, int offset) { uniformfv(location, count, 4, v, offset, GL20::glUniform4fv); }
    public static void glUniformMatrix2fv(int location, int count, boolean transpose, float[] value, int offset) {
        matrixfv(location, count, 4, transpose, value, offset, GL20::glUniformMatrix2fv);
    }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) {
        matrixfv(location, count, 9, transpose, value, offset, GL20::glUniformMatrix3fv);
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        matrixfv(location, count, 16, transpose, value, offset, GL20::glUniformMatrix4fv);
    }

    // Renderbuffers
    public static void glBindRenderbuffer(int target, int renderbuffer) { GL30.glBindRenderbuffer(target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { generate(n, renderbuffers, offset, GL30::glGenRenderbuffers); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { delete(n, renderbuffers, offset, GL30::glDeleteRenderbuffers); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) {
        GL30.glRenderbufferStorage(target, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        GL30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    // Framebuffers
    public static void glBindFramebuffer(int target, int framebuffer) { GL30.glBindFramebuffer(target, framebuffer); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) { generate(n, framebuffers, offset, GL30::glGenFramebuffers); }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) { delete(n, framebuffers, offset, GL30::glDeleteFramebuffers); }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) {
        GL30.glFramebufferRenderbuffer(target, attachment, renderbuffertarget, renderbuffer);
    }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        GL30.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }
    public static int glCheckFramebufferStatus(int target) { return GL30.glCheckFramebufferStatus(target); }
    public static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
        GL30.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }

    // Error handling & queries
    public static int glGetError() { return GL11.glGetError(); }
    public static void glGetIntegerv(int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.callocInt(params.length - offset); // zeroed: slots GL doesn't write read back as 0, never stack garbage
            GL11.glGetIntegerv(pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static void glGetFloatv(int pname, float[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.callocFloat(params.length - offset); // zeroed: slots GL doesn't write read back as 0, never stack garbage
            GL11.glGetFloatv(pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static void glGetBooleanv(int pname, boolean[] params, int offset) {
        int n = params.length - offset;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = stack.calloc(n); // zeroed: slots GL doesn't write read back as false
            GL11.glGetBooleanv(pname, buf);
            for (int i = 0; i < n; i++) params[offset + i] = buf.get(i) != 0;
        }
    }
    public static int glGetInteger(int pname) { return GL11.glGetInteger(pname); }
    public static String glGetString(int name) { return GL11.glGetString(name); }

    /////////////////////////////////////////// INTERNAL HELPER FUNCTIONS  ///////////////////////////////////

    /** Position-aware native address of a direct NIO buffer; {@code null} maps to GL's null pointer. */
    private static long address(Buffer b) {
        if (b == null) return MemoryUtil.NULL;
        if (!b.isDirect()) // a heap buffer has no native address — memAddress would hand GL a garbage pointer
            throw new IllegalArgumentException("direct NIO buffer required, got a heap buffer (" + b.getClass().getSimpleName() + ") — allocate with ByteBuffer.allocateDirect(...)");
        if (b instanceof ByteBuffer) return MemoryUtil.memAddress((ByteBuffer) b);
        if (b instanceof IntBuffer) return MemoryUtil.memAddress((IntBuffer) b);
        if (b instanceof ShortBuffer) return MemoryUtil.memAddress((ShortBuffer) b);
        if (b instanceof FloatBuffer) return MemoryUtil.memAddress((FloatBuffer) b);
        throw new IllegalArgumentException("unsupported buffer type: " + b.getClass());
    }

    private interface Gen { void call(IntBuffer names); }

    private static void generate(int n, int[] names, int offset, Gen gen) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(n);
            gen.call(buf);
            buf.get(names, offset, n);
        }
    }

    private static void delete(int n, int[] names, int offset, Gen del) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(n);
            buf.put(names, offset, n).flip();
            del.call(buf);
        }
    }

    private interface UniformIv { void call(int location, IntBuffer value); }

    private static void uniformiv(int location, int count, int dim, int[] v, int offset, UniformIv u) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(count * dim);
            buf.put(v, offset, count * dim).flip();
            u.call(location, buf);
        }
    }

    private interface UniformFv { void call(int location, FloatBuffer value); }

    private static void uniformfv(int location, int count, int dim, float[] v, int offset, UniformFv u) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * dim);
            buf.put(v, offset, count * dim).flip();
            u.call(location, buf);
        }
    }

    private interface MatrixFv { void call(int location, boolean transpose, FloatBuffer value); }

    private static void matrixfv(int location, int count, int dim, boolean transpose, float[] v, int offset, MatrixFv u) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * dim);
            buf.put(v, offset, count * dim).flip();
            u.call(location, transpose, buf);
        }
    }

    /** A pixel-transfer format compatible with {@code internalformat}, for null-data allocations. */
    private static int formatFor(int internalformat) {
        switch (internalformat) {
            case GL_DEPTH_COMPONENT16: case GL_DEPTH_COMPONENT24: case GL_DEPTH_COMPONENT32F:
                return GL_DEPTH_COMPONENT;
            case GL_DEPTH24_STENCIL8: case GL_DEPTH32F_STENCIL8:
                return GL_DEPTH_STENCIL;
            case GL_R8: case GL_R16F: case GL_R32F: return GL_RED;
            case GL_R8I: case GL_R16I: case GL_R32I: return GL_RED_INTEGER;
            case GL_RG8: case GL_RG16F: case GL_RG32F: return GL_RG;
            case GL_RGB8: case GL_RGB565: case GL_RGB16F: case GL_RGB32F: return GL_RGB;
            case GL_STENCIL_INDEX8: return GL_STENCIL_INDEX;
            default: return GL_RGBA;
        }
    }

    /** A pixel-transfer type compatible with {@code internalformat}, for null-data allocations. */
    private static int typeFor(int internalformat) {
        switch (internalformat) {
            case GL_DEPTH_COMPONENT16: case GL_DEPTH_COMPONENT24: return GL_UNSIGNED_INT;
            case GL_DEPTH_COMPONENT32F: return GL_FLOAT;
            case GL_DEPTH24_STENCIL8: return GL_UNSIGNED_INT_24_8;
            case GL_R16F: case GL_R32F: case GL_RG16F: case GL_RG32F:
            case GL_RGB16F: case GL_RGB32F: case GL_RGBA16F: case GL_RGBA32F: return GL_FLOAT;
            case GL_R8I: return GL_BYTE;
            case GL_R16I: return GL_SHORT;
            case GL_R32I: return GL_INT;
            default: return GL_UNSIGNED_BYTE;
        }
    }
}