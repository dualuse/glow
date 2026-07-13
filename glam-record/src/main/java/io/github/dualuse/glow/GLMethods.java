package io.github.dualuse.glow;

import java.nio.Buffer;

/**
 * The <b>recording</b> GLAM provider: every contract method appends a formatted entry to
 * {@link GLRecorder#CALLS} instead of touching a GL driver, so tests can assert exact GL call
 * <em>sequences</em> — upload streaming across flushes, capture-once VAO semantics, failure-path
 * cleanup — with no window and no native binding. Value-returning methods hand out deterministic
 * results (names/locations count up from 1/0; compile/link statuses come from
 * {@link GLRecorder#compileStatus}/{@link GLRecorder#linkStatus}); {@code checkGlamParity} holds
 * this class to the exact glam-api contract like any real provider.
 * <p>
 * A test double, not a simulator: no GL state machine is modeled, and no error is ever raised.
 */
public final class GLMethods implements GLConstants, GLErrors {
    private GLMethods() {}

    // Frame operations
    public static void glClear(int mask) { GLRecorder.log("glClear", mask); }
    public static void glClearColor(float red, float green, float blue, float alpha) { GLRecorder.log("glClearColor", red, green, blue, alpha); }
    public static void glClearDepthf(float depth) { GLRecorder.log("glClearDepthf", depth); }
    public static void glClearStencil(int s) { GLRecorder.log("glClearStencil", s); }
    public static void glViewport(int x, int y, int width, int height) { GLRecorder.log("glViewport", x, y, width, height); }
    public static void glScissor(int x, int y, int width, int height) { GLRecorder.log("glScissor", x, y, width, height); }
    public static void glFinish() { GLRecorder.log("glFinish"); }
    public static void glFlush() { GLRecorder.log("glFlush"); }
    // State
    public static void glEnable(int cap) { GLRecorder.log("glEnable", cap); }
    public static void glDisable(int cap) { GLRecorder.log("glDisable", cap); }
    public static boolean glIsEnabled(int cap) { GLRecorder.log("glIsEnabled", cap); return false; }
    public static void glBlendFunc(int sfactor, int dfactor) { GLRecorder.log("glBlendFunc", sfactor, dfactor); }
    public static void glBlendFuncSeparate(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) { GLRecorder.log("glBlendFuncSeparate", srcRGB, dstRGB, srcAlpha, dstAlpha); }
    public static void glBlendEquation(int mode) { GLRecorder.log("glBlendEquation", mode); }
    public static void glBlendColor(float red, float green, float blue, float alpha) { GLRecorder.log("glBlendColor", red, green, blue, alpha); }
    public static void glDepthFunc(int func) { GLRecorder.log("glDepthFunc", func); }
    public static void glDepthMask(boolean flag) { GLRecorder.log("glDepthMask", flag); }
    public static void glDepthRangef(float n, float f) { GLRecorder.log("glDepthRangef", n, f); }
    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) { GLRecorder.log("glColorMask", red, green, blue, alpha); }
    public static void glStencilFunc(int func, int ref, int mask) { GLRecorder.log("glStencilFunc", func, ref, mask); }
    public static void glStencilFuncSeparate(int face, int func, int ref, int mask) { GLRecorder.log("glStencilFuncSeparate", face, func, ref, mask); }
    public static void glStencilOp(int fail, int zfail, int zpass) { GLRecorder.log("glStencilOp", fail, zfail, zpass); }
    public static void glStencilOpSeparate(int face, int sfail, int dpfail, int dppass) { GLRecorder.log("glStencilOpSeparate", face, sfail, dpfail, dppass); }
    public static void glStencilMask(int mask) { GLRecorder.log("glStencilMask", mask); }
    public static void glStencilMaskSeparate(int face, int mask) { GLRecorder.log("glStencilMaskSeparate", face, mask); }
    public static void glSampleCoverage(float value, boolean invert) { GLRecorder.log("glSampleCoverage", value, invert); }
    public static void glCullFace(int mode) { GLRecorder.log("glCullFace", mode); }
    public static void glFrontFace(int mode) { GLRecorder.log("glFrontFace", mode); }
    public static void glLineWidth(float width) { GLRecorder.log("glLineWidth", width); }
    public static void glPolygonOffset(float factor, float units) { GLRecorder.log("glPolygonOffset", factor, units); }
    // Vertex specification & drawing
    public static void glEnableVertexAttribArray(int index) { GLRecorder.log("glEnableVertexAttribArray", index); }
    public static void glDisableVertexAttribArray(int index) { GLRecorder.log("glDisableVertexAttribArray", index); }
    public static void glVertexAttrib1f(int index, float x) { GLRecorder.log("glVertexAttrib1f", index, x); }
    public static void glVertexAttrib2f(int index, float x, float y) { GLRecorder.log("glVertexAttrib2f", index, x, y); }
    public static void glVertexAttrib3f(int index, float x, float y, float z) { GLRecorder.log("glVertexAttrib3f", index, x, y, z); }
    public static void glVertexAttrib4f(int index, float x, float y, float z, float w) { GLRecorder.log("glVertexAttrib4f", index, x, y, z, w); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) { GLRecorder.log("glVertexAttribPointer", index, size, type, normalized, stride, pointer); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) { GLRecorder.log("glVertexAttribPointer", index, size, type, normalized, stride, offset); }
    public static void glDrawArrays(int mode, int first, int count) { GLRecorder.log("glDrawArrays", mode, first, count); }
    public static void glDrawElements(int mode, int count, int type, Buffer indices) { GLRecorder.log("glDrawElements", mode, count, type, indices); }
    public static void glDrawElements(int mode, int count, int type, long offset) { GLRecorder.log("glDrawElements", mode, count, type, offset); }
    // Buffer objects
    public static void glGenBuffers(int n, int[] buffers, int offset) { GLRecorder.log("glGenBuffers", n, buffers, offset); for (int i = 0; i < n; i++) buffers[offset + i] = GLRecorder.nextName(); }
    public static void glDeleteBuffers(int n, int[] buffers, int offset) { GLRecorder.log("glDeleteBuffers", n, buffers, offset); }
    public static void glBindBuffer(int target, int buffer) { GLRecorder.log("glBindBuffer", target, buffer); }
    public static void glBufferData(int target, int size, Buffer data, int usage) { GLRecorder.log("glBufferData", target, size, data, usage); }
    public static void glBufferSubData(int target, int offset, int size, Buffer data) { GLRecorder.log("glBufferSubData", target, offset, size, data); }
    public static void glGetBufferParameteriv(int target, int pname, int[] params, int offset) { GLRecorder.log("glGetBufferParameteriv", target, pname, params, offset); }
    // Vertex array objects
    public static void glGenVertexArrays(int n, int[] arrays, int offset) { GLRecorder.log("glGenVertexArrays", n, arrays, offset); for (int i = 0; i < n; i++) arrays[offset + i] = GLRecorder.nextName(); }
    public static void glDeleteVertexArrays(int n, int[] arrays, int offset) { GLRecorder.log("glDeleteVertexArrays", n, arrays, offset); }
    public static void glBindVertexArray(int array) { GLRecorder.log("glBindVertexArray", array); }
    // Textures
    public static void glActiveTexture(int texture) { GLRecorder.log("glActiveTexture", texture); }
    public static void glBindTexture(int target, int texture) { GLRecorder.log("glBindTexture", target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) { GLRecorder.log("glGenTextures", n, textures, offset); for (int i = 0; i < n; i++) textures[offset + i] = GLRecorder.nextName(); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { GLRecorder.log("glDeleteTextures", n, textures, offset); }
    public static void glTexParameteri(int target, int pname, int param) { GLRecorder.log("glTexParameteri", target, pname, param); }
    public static void glTexParameterf(int target, int pname, float param) { GLRecorder.log("glTexParameterf", target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) { GLRecorder.log("glTexImage2D", target, level, internalformat, width, height, border, format, type, pixels); }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) { GLRecorder.log("glTexSubImage2D", target, level, xoffset, yoffset, width, height, format, type, pixels); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) { GLRecorder.log("glTexStorage2D", target, levels, internalformat, width, height); }
    public static void glCopyTexImage2D(int target, int level, int internalformat, int x, int y, int width, int height, int border) { GLRecorder.log("glCopyTexImage2D", target, level, internalformat, x, y, width, height, border); }
    public static void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height) { GLRecorder.log("glCopyTexSubImage2D", target, level, xoffset, yoffset, x, y, width, height); }
    public static void glGenerateMipmap(int target) { GLRecorder.log("glGenerateMipmap", target); }
    public static void glPixelStorei(int pname, int param) { GLRecorder.log("glPixelStorei", pname, param); }
    public static void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels) { GLRecorder.log("glReadPixels", x, y, width, height, format, type, pixels); }
    // Programs & shaders
    public static int glCreateProgram() { GLRecorder.log("glCreateProgram"); return GLRecorder.nextName(); }
    public static void glDeleteProgram(int program) { GLRecorder.log("glDeleteProgram", program); }
    public static int glCreateShader(int type) { GLRecorder.log("glCreateShader", type); return GLRecorder.nextName(); }
    public static void glDeleteShader(int shader) { GLRecorder.log("glDeleteShader", shader); }
    public static void glShaderSource(int shader, String string) { GLRecorder.log("glShaderSource", shader, string); }
    public static void glCompileShader(int shader) { GLRecorder.log("glCompileShader", shader); }
    public static void glAttachShader(int program, int shader) { GLRecorder.log("glAttachShader", program, shader); }
    public static void glDetachShader(int program, int shader) { GLRecorder.log("glDetachShader", program, shader); }
    public static void glLinkProgram(int program) { GLRecorder.log("glLinkProgram", program); }
    public static void glValidateProgram(int program) { GLRecorder.log("glValidateProgram", program); }
    public static void glUseProgram(int program) { GLRecorder.log("glUseProgram", program); }
    public static void glBindAttribLocation(int program, int index, String name) { GLRecorder.log("glBindAttribLocation", program, index, name); }
    public static int glGetAttribLocation(int program, String name) { GLRecorder.log("glGetAttribLocation", program, name); return GLRecorder.location(name); }
    public static int glGetUniformLocation(int program, String name) { GLRecorder.log("glGetUniformLocation", program, name); return GLRecorder.location(name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) { GLRecorder.log("glGetProgramiv", program, pname, params, offset); params[offset] = pname == GL_LINK_STATUS ? GLRecorder.linkStatus : 1; }
    public static String glGetActiveUniform(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { GLRecorder.log("glGetActiveUniform", program, index, size, sizeOffset, type, typeOffset); return ""; }
    public static String glGetActiveAttrib(int program, int index, int[] size, int sizeOffset, int[] type, int typeOffset) { GLRecorder.log("glGetActiveAttrib", program, index, size, sizeOffset, type, typeOffset); return ""; }
    public static String glGetProgramInfoLog(int program) { GLRecorder.log("glGetProgramInfoLog", program); return GLRecorder.infoLog; }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) { GLRecorder.log("glGetShaderiv", shader, pname, params, offset); params[offset] = pname == GL_COMPILE_STATUS ? GLRecorder.compileStatus : 1; }
    public static String glGetShaderInfoLog(int shader) { GLRecorder.log("glGetShaderInfoLog", shader); return GLRecorder.infoLog; }
    // Uniforms
    public static void glUniform1i(int location, int x) { GLRecorder.log("glUniform1i", location, x); }
    public static void glUniform1iv(int location, int count, int[] v, int offset) { GLRecorder.log("glUniform1iv", location, count, v, offset); }
    public static void glUniform2iv(int location, int count, int[] v, int offset) { GLRecorder.log("glUniform2iv", location, count, v, offset); }
    public static void glUniform3iv(int location, int count, int[] v, int offset) { GLRecorder.log("glUniform3iv", location, count, v, offset); }
    public static void glUniform4iv(int location, int count, int[] v, int offset) { GLRecorder.log("glUniform4iv", location, count, v, offset); }
    public static void glUniform1f(int location, float x) { GLRecorder.log("glUniform1f", location, x); }
    public static void glUniform2f(int location, float x, float y) { GLRecorder.log("glUniform2f", location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { GLRecorder.log("glUniform3f", location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { GLRecorder.log("glUniform4f", location, x, y, z, w); }
    public static void glUniform1fv(int location, int count, float[] v, int offset) { GLRecorder.log("glUniform1fv", location, count, v, offset); }
    public static void glUniform2fv(int location, int count, float[] v, int offset) { GLRecorder.log("glUniform2fv", location, count, v, offset); }
    public static void glUniform3fv(int location, int count, float[] v, int offset) { GLRecorder.log("glUniform3fv", location, count, v, offset); }
    public static void glUniform4fv(int location, int count, float[] v, int offset) { GLRecorder.log("glUniform4fv", location, count, v, offset); }
    public static void glUniformMatrix2fv(int location, int count, boolean transpose, float[] value, int offset) { GLRecorder.log("glUniformMatrix2fv", location, count, transpose, value, offset); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) { GLRecorder.log("glUniformMatrix3fv", location, count, transpose, value, offset); }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) { GLRecorder.log("glUniformMatrix4fv", location, count, transpose, value, offset); }
    // Renderbuffers
    public static void glBindRenderbuffer(int target, int renderbuffer) { GLRecorder.log("glBindRenderbuffer", target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { GLRecorder.log("glGenRenderbuffers", n, renderbuffers, offset); for (int i = 0; i < n; i++) renderbuffers[offset + i] = GLRecorder.nextName(); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { GLRecorder.log("glDeleteRenderbuffers", n, renderbuffers, offset); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) { GLRecorder.log("glRenderbufferStorage", target, internalformat, width, height); }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) { GLRecorder.log("glRenderbufferStorageMultisample", target, samples, internalformat, width, height); }
    // Framebuffers
    public static void glBindFramebuffer(int target, int framebuffer) { GLRecorder.log("glBindFramebuffer", target, framebuffer); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) { GLRecorder.log("glGenFramebuffers", n, framebuffers, offset); for (int i = 0; i < n; i++) framebuffers[offset + i] = GLRecorder.nextName(); }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) { GLRecorder.log("glDeleteFramebuffers", n, framebuffers, offset); }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) { GLRecorder.log("glFramebufferRenderbuffer", target, attachment, renderbuffertarget, renderbuffer); }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) { GLRecorder.log("glFramebufferTexture2D", target, attachment, textarget, texture, level); }
    public static int glCheckFramebufferStatus(int target) { GLRecorder.log("glCheckFramebufferStatus", target); return GL_FRAMEBUFFER_COMPLETE; }
    public static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) { GLRecorder.log("glBlitFramebuffer", srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter); }
    // Error handling & queries
    public static int glGetError() { GLRecorder.log("glGetError"); return GL_NO_ERROR; }
    public static void glGetIntegerv(int pname, int[] params, int offset) { GLRecorder.log("glGetIntegerv", pname, params, offset); }
    public static void glGetFloatv(int pname, float[] params, int offset) { GLRecorder.log("glGetFloatv", pname, params, offset); }
    public static void glGetBooleanv(int pname, boolean[] params, int offset) { GLRecorder.log("glGetBooleanv", pname, params, offset); }
    public static int glGetInteger(int pname) { GLRecorder.log("glGetInteger", pname); return 0; }
    public static String glGetString(int name) { GLRecorder.log("glGetString", name); return "glam-record"; }
}
