package io.github.dualuse.glow;

import java.nio.Buffer;
import io.github.dualuse.glam.DummyOperationException;

/**
 * Unified Dummy/OpenGL abstraction API for all GL(ES) levels used by Glow.
 * Providers must implement the same class and members to be drop-in compatible.
 */
public final class GLAM {
    private GLAM() {}

    // Common GL constants (must match real GL values; keep in sync with providers)
    public static final int GL_NO_ERROR = 0;
    public static final int GL_FALSE = 0;

    public static final int GL_BYTE = 0x1400;
    public static final int GL_UNSIGNED_BYTE = 0x1401;
    public static final int GL_SHORT = 0x1402;
    public static final int GL_UNSIGNED_SHORT = 0x1403;
    public static final int GL_INT = 0x1404;
    public static final int GL_UNSIGNED_INT = 0x1405;
    public static final int GL_FLOAT = 0x1406;

    public static final int GL_INVALID_ENUM = 0x0500;
    public static final int GL_INVALID_VALUE = 0x0501;
    public static final int GL_INVALID_OPERATION = 0x0502;

    public static final int GL_TEXTURE_2D = 0x0DE1;
    public static final int GL_TEXTURE_CUBE_MAP = 0x8513;
    public static final int GL_TEXTURE_BINDING_2D = 0x8069;
    public static final int GL_UNPACK_ALIGNMENT = 0x0CF5;

    // Common texture formats used by glow-core
    public static final int GL_RGBA = 0x1908;

    public static final int GL_RENDERBUFFER = 0x8D41;
    public static final int GL_RENDERBUFFER_BINDING = 0x8CA7;

    public static final int GL_FRAMEBUFFER = 0x8D40;
    public static final int GL_FRAMEBUFFER_BINDING = 0x8CA6;
    public static final int GL_FRAMEBUFFER_COMPLETE = 0x8CD5;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = 0x8CD6;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = 0x8CD7;
    public static final int GL_FRAMEBUFFER_UNSUPPORTED = 0x8CDD;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = 0x8D56; // ES 3.0+
    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = 0x8DA8; // ES 3.2

    public static final int GL_COMPILE_STATUS = 0x8B81;
    public static final int GL_LINK_STATUS = 0x8B82;

    // ES 3.0 texture targets/bindings
    public static final int GL_TEXTURE_2D_ARRAY = 0x8C1A;
    public static final int GL_TEXTURE_3D = 0x806F;
    public static final int GL_TEXTURE_BINDING_3D = 0x806A;

    // Vertex specification
    public static void glEnableVertexAttribArray(int index) { unsupported(); }
    public static void glDisableVertexAttribArray(int index) { unsupported(); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) { unsupported(); }
    public static void glDrawArrays(int mode, int first, int count) { unsupported(); }

    // Texture
    public static void glBindTexture(int target, int texture) { unsupported(); }
    public static void glGenTextures(int n, int[] textures, int offset) { unsupported(); }
    public static void glDeleteTextures(int n, int[] textures, int offset) { unsupported(); }
    public static void glTexParameteri(int target, int pname, int param) { unsupported(); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) { unsupported(); }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) { unsupported(); }
    public static void glPixelStorei(int pname, int param) { unsupported(); }
    public static void glGenerateMipmap(int target) { unsupported(); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) { unsupported(); }

    // Program/shader
    public static int glCreateProgram() { unsupported(); return 0; }
    public static void glDeleteProgram(int program) { unsupported(); }
    public static int glCreateShader(int type) { unsupported(); return 0; }
    public static void glDeleteShader(int shader) { unsupported(); }
    public static void glShaderSource(int shader, String string) { unsupported(); }
    public static void glCompileShader(int shader) { unsupported(); }
    public static void glAttachShader(int program, int shader) { unsupported(); }
    public static void glLinkProgram(int program) { unsupported(); }
    public static void glUseProgram(int program) { unsupported(); }
    public static int glGetAttribLocation(int program, String name) { unsupported(); return -1; }
    public static int glGetUniformLocation(int program, String name) { unsupported(); return -1; }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) { unsupported(); }
    public static String glGetProgramInfoLog(int program) { unsupported(); return null; }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) { unsupported(); }
    public static String glGetShaderInfoLog(int shader) { unsupported(); return null; }

    // Uniforms
    public static void glUniform1i(int location, int x) { unsupported(); }
    public static void glUniform1f(int location, float x) { unsupported(); }
    public static void glUniform2f(int location, float x, float y) { unsupported(); }
    public static void glUniform3f(int location, float x, float y, float z) { unsupported(); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { unsupported(); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) { unsupported(); }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) { unsupported(); }

    // Renderbuffer
    public static void glBindRenderbuffer(int target, int renderbuffer) { unsupported(); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) { unsupported(); }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) { unsupported(); }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) { unsupported(); }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) { unsupported(); }

    // Framebuffer
    public static void glBindFramebuffer(int target, int framebuffer) { unsupported(); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) { unsupported(); }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) { unsupported(); }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) { unsupported(); }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) { unsupported(); }
    public static int glCheckFramebufferStatus(int target) { unsupported(); return 0; }

    // Error handling & queries
    public static int glGetError() { unsupported(); return GL_NO_ERROR; }
    public static void glGetIntegerv(int pname, int[] params, int offset) { unsupported(); }

    private static void unsupported() {
        throw new DummyOperationException();
    }
}
