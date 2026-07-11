package io.github.dualuse.glow;

import java.nio.Buffer;

/**
 * Android OpenGL ES provider of the GLAM contract.
 * <p>
 * Signatures mirror {@code glam-api} exactly; since the contract follows Android's own
 * {@code (int n, int[] names, int offset)} conventions, almost every method delegates 1:1 to
 * {@link android.opengl.GLES20}. ES3-level entry points ({@code glGenVertexArrays} /
 * {@code glBindVertexArray} / {@code glDeleteVertexArrays}, {@code glTexStorage2D},
 * {@code glBlitFramebuffer}, {@code glRenderbufferStorageMultisample}) delegate to
 * {@link android.opengl.GLES30} and require a current OpenGL ES 3.0 context
 * (available from Android API 18+).
 */
public final class GLMethods implements GLConstants, GLErrors {
    private GLMethods() {}

    // Frame operations
    public static void glClear(int mask) { android.opengl.GLES20.glClear(mask); }
    public static void glClearColor(float red, float green, float blue, float alpha) { android.opengl.GLES20.glClearColor(red, green, blue, alpha); }
    public static void glClearDepthf(float depth) { android.opengl.GLES20.glClearDepthf(depth); }
    public static void glClearStencil(int s) { android.opengl.GLES20.glClearStencil(s); }
    public static void glViewport(int x, int y, int width, int height) { android.opengl.GLES20.glViewport(x, y, width, height); }
    public static void glScissor(int x, int y, int width, int height) { android.opengl.GLES20.glScissor(x, y, width, height); }
    public static void glFinish() { android.opengl.GLES20.glFinish(); }
    public static void glFlush() { android.opengl.GLES20.glFlush(); }

    // State
    public static void glEnable(int cap) { android.opengl.GLES20.glEnable(cap); }
    public static void glDisable(int cap) { android.opengl.GLES20.glDisable(cap); }
    public static boolean glIsEnabled(int cap) { return android.opengl.GLES20.glIsEnabled(cap); }
    public static void glBlendFunc(int sfactor, int dfactor) { android.opengl.GLES20.glBlendFunc(sfactor, dfactor); }
    public static void glBlendFuncSeparate(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) { android.opengl.GLES20.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha); }
    public static void glBlendEquation(int mode) { android.opengl.GLES20.glBlendEquation(mode); }
    public static void glBlendColor(float red, float green, float blue, float alpha) { android.opengl.GLES20.glBlendColor(red, green, blue, alpha); }
    public static void glDepthFunc(int func) { android.opengl.GLES20.glDepthFunc(func); }
    public static void glDepthMask(boolean flag) { android.opengl.GLES20.glDepthMask(flag); }
    public static void glDepthRangef(float n, float f) { android.opengl.GLES20.glDepthRangef(n, f); }
    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) { android.opengl.GLES20.glColorMask(red, green, blue, alpha); }
    public static void glStencilFunc(int func, int ref, int mask) { android.opengl.GLES20.glStencilFunc(func, ref, mask); }
    public static void glStencilFuncSeparate(int face, int func, int ref, int mask) { android.opengl.GLES20.glStencilFuncSeparate(face, func, ref, mask); }
    public static void glStencilOp(int fail, int zfail, int zpass) { android.opengl.GLES20.glStencilOp(fail, zfail, zpass); }
    public static void glStencilOpSeparate(int face, int sfail, int dpfail, int dppass) { android.opengl.GLES20.glStencilOpSeparate(face, sfail, dpfail, dppass); }
    public static void glStencilMask(int mask) { android.opengl.GLES20.glStencilMask(mask); }
    public static void glStencilMaskSeparate(int face, int mask) { android.opengl.GLES20.glStencilMaskSeparate(face, mask); }
    public static void glSampleCoverage(float value, boolean invert) { android.opengl.GLES20.glSampleCoverage(value, invert); }
    public static void glCullFace(int mode) { android.opengl.GLES20.glCullFace(mode); }
    public static void glFrontFace(int mode) { android.opengl.GLES20.glFrontFace(mode); }
    public static void glLineWidth(float width) { android.opengl.GLES20.glLineWidth(width); }
    public static void glPolygonOffset(float factor, float units) { android.opengl.GLES20.glPolygonOffset(factor, units); }

    // Vertex specification & drawing
    public static void glEnableVertexAttribArray(int index) { android.opengl.GLES20.glEnableVertexAttribArray(index); }
    public static void glDisableVertexAttribArray(int index) { android.opengl.GLES20.glDisableVertexAttribArray(index); }
    public static void glVertexAttrib1f(int index, float x) { android.opengl.GLES20.glVertexAttrib1f(index, x); }
    public static void glVertexAttrib2f(int index, float x, float y) { android.opengl.GLES20.glVertexAttrib2f(index, x, y); }
    public static void glVertexAttrib3f(int index, float x, float y, float z) { android.opengl.GLES20.glVertexAttrib3f(index, x, y, z); }
    public static void glVertexAttrib4f(int index, float x, float y, float z, float w) { android.opengl.GLES20.glVertexAttrib4f(index, x, y, z, w); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) {
        android.opengl.GLES20.glVertexAttribPointer(index, size, type, normalized, stride, pointer);
    }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) {
        android.opengl.GLES20.glVertexAttribPointer(index, size, type, normalized, stride, (int) offset);
    }
    public static void glDrawArrays(int mode, int first, int count) { android.opengl.GLES20.glDrawArrays(mode, first, count); }
    public static void glDrawElements(int mode, int count, int type, Buffer indices) {
        android.opengl.GLES20.glDrawElements(mode, count, type, indices);
    }
    public static void glDrawElements(int mode, int count, int type, long offset) {
        android.opengl.GLES20.glDrawElements(mode, count, type, (int) offset);
    }

    // Buffer objects
    public static void glGenBuffers(int n, int[] buffers, int offset) { android.opengl.GLES20.glGenBuffers(n, buffers, offset); }
    public static void glDeleteBuffers(int n, int[] buffers, int offset) { android.opengl.GLES20.glDeleteBuffers(n, buffers, offset); }
    public static void glBindBuffer(int target, int buffer) { android.opengl.GLES20.glBindBuffer(target, buffer); }
    public static void glBufferData(int target, int size, Buffer data, int usage) { android.opengl.GLES20.glBufferData(target, size, data, usage); }
    public static void glBufferSubData(int target, int offset, int size, Buffer data) { android.opengl.GLES20.glBufferSubData(target, offset, size, data); }
    public static void glGetBufferParameteriv(int target, int pname, int[] params, int offset) { android.opengl.GLES20.glGetBufferParameteriv(target, pname, params, offset); }

    // Vertex array objects (ES 3.0)
    public static void glGenVertexArrays(int n, int[] arrays, int offset) { android.opengl.GLES30.glGenVertexArrays(n, arrays, offset); }
    public static void glDeleteVertexArrays(int n, int[] arrays, int offset) { android.opengl.GLES30.glDeleteVertexArrays(n, arrays, offset); }
    public static void glBindVertexArray(int array) { android.opengl.GLES30.glBindVertexArray(array); }

    // Textures
    public static void glActiveTexture(int texture) { android.opengl.GLES20.glActiveTexture(texture); }
    public static void glBindTexture(int target, int texture) { android.opengl.GLES20.glBindTexture(target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) { android.opengl.GLES20.glGenTextures(n, textures, offset); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { android.opengl.GLES20.glDeleteTextures(n, textures, offset); }
    public static void glTexParameteri(int target, int pname, int param) { android.opengl.GLES20.glTexParameteri(target, pname, param); }
    public static void glTexParameterf(int target, int pname, float param) { android.opengl.GLES20.glTexParameterf(target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) {
        android.opengl.GLES20.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
    }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) {
        android.opengl.GLES20.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, pixels);
    }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        android.opengl.GLES30.glTexStorage2D(target, levels, internalformat, width, height);
    }
    public static void glCopyTexImage2D(int target, int level, int internalformat, int x, int y, int width, int height, int border) {
        android.opengl.GLES20.glCopyTexImage2D(target, level, internalformat, x, y, width, height, border);
    }
    public static void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height) {
        android.opengl.GLES20.glCopyTexSubImage2D(target, level, xoffset, yoffset, x, y, width, height);
    }
    public static void glGenerateMipmap(int target) { android.opengl.GLES20.glGenerateMipmap(target); }
    public static void glPixelStorei(int pname, int param) { android.opengl.GLES20.glPixelStorei(pname, param); }
    public static void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels) {
        android.opengl.GLES20.glReadPixels(x, y, width, height, format, type, pixels);
    }

    // Programs & shaders
    public static int glCreateProgram() { return android.opengl.GLES20.glCreateProgram(); }
    public static void glDeleteProgram(int program) { android.opengl.GLES20.glDeleteProgram(program); }
    public static int glCreateShader(int type) { return android.opengl.GLES20.glCreateShader(type); }
    public static void glDeleteShader(int shader) { android.opengl.GLES20.glDeleteShader(shader); }
    public static void glShaderSource(int shader, String string) { android.opengl.GLES20.glShaderSource(shader, string); }
    public static void glCompileShader(int shader) { android.opengl.GLES20.glCompileShader(shader); }
    public static void glAttachShader(int program, int shader) { android.opengl.GLES20.glAttachShader(program, shader); }
    public static void glDetachShader(int program, int shader) { android.opengl.GLES20.glDetachShader(program, shader); }
    public static void glLinkProgram(int program) { android.opengl.GLES20.glLinkProgram(program); }
    public static void glValidateProgram(int program) { android.opengl.GLES20.glValidateProgram(program); }
    public static void glUseProgram(int program) { android.opengl.GLES20.glUseProgram(program); }
    public static void glBindAttribLocation(int program, int index, String name) { android.opengl.GLES20.glBindAttribLocation(program, index, name); }
    public static int glGetAttribLocation(int program, String name) { return android.opengl.GLES20.glGetAttribLocation(program, name); }
    public static int glGetUniformLocation(int program, String name) { return android.opengl.GLES20.glGetUniformLocation(program, name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) { android.opengl.GLES20.glGetProgramiv(program, pname, params, offset); }
    public static String glGetActiveUniform(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { return android.opengl.GLES20.glGetActiveUniform(program, index, size, sizeOffset, type, typeOffset); }
    public static String glGetActiveAttrib(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { return android.opengl.GLES20.glGetActiveAttrib(program, index, size, sizeOffset, type, typeOffset); }
    public static String glGetProgramInfoLog(int program) { return android.opengl.GLES20.glGetProgramInfoLog(program); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) { android.opengl.GLES20.glGetShaderiv(shader, pname, params, offset); }
    public static String glGetShaderInfoLog(int shader) { return android.opengl.GLES20.glGetShaderInfoLog(shader); }

    // Uniforms
    public static void glUniform1i(int location, int x) { android.opengl.GLES20.glUniform1i(location, x); }
    public static void glUniform1iv(int location, int count, int[] v, int offset) { android.opengl.GLES20.glUniform1iv(location, count, v, offset); }
    public static void glUniform2iv(int location, int count, int[] v, int offset) { android.opengl.GLES20.glUniform2iv(location, count, v, offset); }
    public static void glUniform3iv(int location, int count, int[] v, int offset) { android.opengl.GLES20.glUniform3iv(location, count, v, offset); }
    public static void glUniform4iv(int location, int count, int[] v, int offset) { android.opengl.GLES20.glUniform4iv(location, count, v, offset); }
    public static void glUniform1f(int location, float x) { android.opengl.GLES20.glUniform1f(location, x); }
    public static void glUniform2f(int location, float x, float y) { android.opengl.GLES20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { android.opengl.GLES20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { android.opengl.GLES20.glUniform4f(location, x, y, z, w); }
    public static void glUniform1fv(int location, int count, float[] v, int offset) { android.opengl.GLES20.glUniform1fv(location, count, v, offset); }
    public static void glUniform2fv(int location, int count, float[] v, int offset) { android.opengl.GLES20.glUniform2fv(location, count, v, offset); }
    public static void glUniform3fv(int location, int count, float[] v, int offset) { android.opengl.GLES20.glUniform3fv(location, count, v, offset); }
    public static void glUniform4fv(int location, int count, float[] v, int offset) { android.opengl.GLES20.glUniform4fv(location, count, v, offset); }
    public static void glUniformMatrix2fv(int location, int count, boolean transpose, float[] value, int offset) {
        android.opengl.GLES20.glUniformMatrix2fv(location, count, transpose, value, offset);
    }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) {
        android.opengl.GLES20.glUniformMatrix3fv(location, count, transpose, value, offset);
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        android.opengl.GLES20.glUniformMatrix4fv(location, count, transpose, value, offset);
    }

    // Renderbuffers
    public static void glBindRenderbuffer(int target, int renderbuffer) { android.opengl.GLES20.glBindRenderbuffer(target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { android.opengl.GLES20.glGenRenderbuffers(n, renderbuffers, offset); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { android.opengl.GLES20.glDeleteRenderbuffers(n, renderbuffers, offset); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) {
        android.opengl.GLES20.glRenderbufferStorage(target, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        android.opengl.GLES30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    // Framebuffers
    public static void glBindFramebuffer(int target, int framebuffer) { android.opengl.GLES20.glBindFramebuffer(target, framebuffer); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) { android.opengl.GLES20.glGenFramebuffers(n, framebuffers, offset); }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) { android.opengl.GLES20.glDeleteFramebuffers(n, framebuffers, offset); }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) {
        android.opengl.GLES20.glFramebufferRenderbuffer(target, attachment, renderbuffertarget, renderbuffer);
    }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        android.opengl.GLES20.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }
    public static int glCheckFramebufferStatus(int target) { return android.opengl.GLES20.glCheckFramebufferStatus(target); }
    public static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
        android.opengl.GLES30.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }

    // Error handling & queries
    public static int glGetError() { return android.opengl.GLES20.glGetError(); }
    public static void glGetIntegerv(int pname, int[] params, int offset) { android.opengl.GLES20.glGetIntegerv(pname, params, offset); }
    public static void glGetFloatv(int pname, float[] params, int offset) { android.opengl.GLES20.glGetFloatv(pname, params, offset); }
    public static void glGetBooleanv(int pname, boolean[] params, int offset) { android.opengl.GLES20.glGetBooleanv(pname, params, offset); }
    public static int glGetInteger(int pname) {
        int[] v = new int[1];
        android.opengl.GLES20.glGetIntegerv(pname, v, 0);
        return v[0];
    }
    public static String glGetString(int name) { return android.opengl.GLES20.glGetString(name); }
}
