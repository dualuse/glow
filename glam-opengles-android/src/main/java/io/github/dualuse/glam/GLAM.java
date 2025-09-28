package io.github.dualuse.glam;

import java.nio.Buffer;

/** Android provider for the unified GLAM API. */
public final class GLAM {
    private GLAM() {}

    // constants
    public static final int GL_NO_ERROR = android.opengl.GLES20.GL_NO_ERROR;
    public static final int GL_FALSE = android.opengl.GLES20.GL_FALSE;

    public static final int GL_BYTE = android.opengl.GLES20.GL_BYTE;
    public static final int GL_UNSIGNED_BYTE = android.opengl.GLES20.GL_UNSIGNED_BYTE;
    public static final int GL_SHORT = android.opengl.GLES20.GL_SHORT;
    public static final int GL_UNSIGNED_SHORT = android.opengl.GLES20.GL_UNSIGNED_SHORT;
    public static final int GL_INT = android.opengl.GLES20.GL_INT;
    public static final int GL_UNSIGNED_INT = android.opengl.GLES30.GL_UNSIGNED_INT;
    public static final int GL_FLOAT = android.opengl.GLES20.GL_FLOAT;

    public static final int GL_INVALID_ENUM = android.opengl.GLES20.GL_INVALID_ENUM;
    public static final int GL_INVALID_VALUE = android.opengl.GLES20.GL_INVALID_VALUE;
    public static final int GL_INVALID_OPERATION = android.opengl.GLES20.GL_INVALID_OPERATION;

    public static final int GL_TEXTURE_2D = android.opengl.GLES20.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_CUBE_MAP = android.opengl.GLES20.GL_TEXTURE_CUBE_MAP;
    public static final int GL_TEXTURE_BINDING_2D = android.opengl.GLES11.GL_TEXTURE_BINDING_2D;
    public static final int GL_UNPACK_ALIGNMENT = android.opengl.GLES20.GL_UNPACK_ALIGNMENT;

    // Common texture formats used by glow-core
    public static final int GL_RGBA = android.opengl.GLES20.GL_RGBA;

    public static final int GL_RENDERBUFFER = android.opengl.GLES20.GL_RENDERBUFFER;
    public static final int GL_RENDERBUFFER_BINDING = android.opengl.GLES20.GL_RENDERBUFFER_BINDING;

    public static final int GL_FRAMEBUFFER = android.opengl.GLES20.GL_FRAMEBUFFER;
    public static final int GL_FRAMEBUFFER_BINDING = android.opengl.GLES20.GL_FRAMEBUFFER_BINDING;
    public static final int GL_FRAMEBUFFER_COMPLETE = android.opengl.GLES20.GL_FRAMEBUFFER_COMPLETE;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = android.opengl.GLES20.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = android.opengl.GLES20.GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_UNSUPPORTED = android.opengl.GLES20.GL_FRAMEBUFFER_UNSUPPORTED;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = android.opengl.GLES30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = android.opengl.GLES32.GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS;

    public static final int GL_COMPILE_STATUS = android.opengl.GLES20.GL_COMPILE_STATUS;
    public static final int GL_LINK_STATUS = android.opengl.GLES20.GL_LINK_STATUS;

    // ES 3.0 texture targets/bindings
    public static final int GL_TEXTURE_2D_ARRAY = android.opengl.GLES30.GL_TEXTURE_2D_ARRAY;
    public static final int GL_TEXTURE_3D = android.opengl.GLES30.GL_TEXTURE_3D;
    public static final int GL_TEXTURE_BINDING_3D = android.opengl.GLES30.GL_TEXTURE_BINDING_3D;

    // Vertex specification
    public static void glEnableVertexAttribArray(int index) { android.opengl.GLES20.glEnableVertexAttribArray(index); }
    public static void glDisableVertexAttribArray(int index) { android.opengl.GLES20.glDisableVertexAttribArray(index); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) {
        android.opengl.GLES20.glVertexAttribPointer(index, size, type, normalized, stride, pointer);
    }
    public static void glDrawArrays(int mode, int first, int count) { android.opengl.GLES20.glDrawArrays(mode, first, count); }

    // Texture
    public static void glBindTexture(int target, int texture) { android.opengl.GLES20.glBindTexture(target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) { android.opengl.GLES20.glGenTextures(n, textures, offset); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { android.opengl.GLES20.glDeleteTextures(n, textures, offset); }
    public static void glTexParameteri(int target, int pname, int param) { android.opengl.GLES20.glTexParameteri(target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) {
        android.opengl.GLES20.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
    }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) {
        android.opengl.GLES20.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, pixels);
    }
    public static void glPixelStorei(int pname, int param) { android.opengl.GLES20.glPixelStorei(pname, param); }
    public static void glGenerateMipmap(int target) { android.opengl.GLES20.glGenerateMipmap(target); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        android.opengl.GLES30.glTexStorage2D(target, levels, internalformat, width, height);
    }

    // Program/shader
    public static int glCreateProgram() { return android.opengl.GLES20.glCreateProgram(); }
    public static void glDeleteProgram(int program) { android.opengl.GLES20.glDeleteProgram(program); }
    public static int glCreateShader(int type) { return android.opengl.GLES20.glCreateShader(type); }
    public static void glDeleteShader(int shader) { android.opengl.GLES20.glDeleteShader(shader); }
    public static void glShaderSource(int shader, String string) { android.opengl.GLES20.glShaderSource(shader, string); }
    public static void glCompileShader(int shader) { android.opengl.GLES20.glCompileShader(shader); }
    public static void glAttachShader(int program, int shader) { android.opengl.GLES20.glAttachShader(program, shader); }
    public static void glLinkProgram(int program) { android.opengl.GLES20.glLinkProgram(program); }
    public static void glUseProgram(int program) { android.opengl.GLES20.glUseProgram(program); }
    public static int glGetAttribLocation(int program, String name) { return android.opengl.GLES20.glGetAttribLocation(program, name); }
    public static int glGetUniformLocation(int program, String name) { return android.opengl.GLES20.glGetUniformLocation(program, name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) { android.opengl.GLES20.glGetProgramiv(program, pname, params, offset); }
    public static String glGetProgramInfoLog(int program) { return android.opengl.GLES20.glGetProgramInfoLog(program); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) { android.opengl.GLES20.glGetShaderiv(shader, pname, params, offset); }
    public static String glGetShaderInfoLog(int shader) { return android.opengl.GLES20.glGetShaderInfoLog(shader); }

    // Uniforms
    public static void glUniform1i(int location, int x) { android.opengl.GLES20.glUniform1i(location, x); }
    public static void glUniform1f(int location, float x) { android.opengl.GLES20.glUniform1f(location, x); }
    public static void glUniform2f(int location, float x, float y) { android.opengl.GLES20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { android.opengl.GLES20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { android.opengl.GLES20.glUniform4f(location, x, y, z, w); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) {
        android.opengl.GLES20.glUniformMatrix3fv(location, count, transpose, value, offset);
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        android.opengl.GLES20.glUniformMatrix4fv(location, count, transpose, value, offset);
    }

    // Renderbuffer
    public static void glBindRenderbuffer(int target, int renderbuffer) { android.opengl.GLES20.glBindRenderbuffer(target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { android.opengl.GLES20.glGenRenderbuffers(n, renderbuffers, offset); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { android.opengl.GLES20.glDeleteRenderbuffers(n, renderbuffers, offset); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) {
        android.opengl.GLES20.glRenderbufferStorage(target, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        android.opengl.GLES30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    // Framebuffer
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

    // Error handling & queries
    public static int glGetError() { return android.opengl.GLES20.glGetError(); }
    public static void glGetIntegerv(int pname, int[] params, int offset) { android.opengl.GLES20.glGetIntegerv(pname, params, offset); }
}
