package io.github.dualuse.glow;

import org.lwjgl.opengles.GLES20;
import org.lwjgl.opengles.GLES30;
import org.lwjgl.opengles.GLES32;
import org.lwjgl.system.MemoryStack;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * LWJGL OpenGL ES provider for the unified GLAM API.
 */
public final class GLMethods {
    private GLMethods() {}

    // Common GL constants (must match real GL values; keep in sync with providers)
    public static final int GL_NO_ERROR = GLES20.GL_NO_ERROR;
    public static final int GL_FALSE = GLES20.GL_FALSE;

    public static final int GL_BYTE = GLES20.GL_BYTE;
    public static final int GL_UNSIGNED_BYTE = GLES20.GL_UNSIGNED_BYTE;
    public static final int GL_SHORT = GLES20.GL_SHORT;
    public static final int GL_UNSIGNED_SHORT = GLES20.GL_UNSIGNED_SHORT;
    public static final int GL_INT = GLES20.GL_INT;
    public static final int GL_UNSIGNED_INT = GLES30.GL_UNSIGNED_INT;
    public static final int GL_FLOAT = GLES20.GL_FLOAT;

    public static final int GL_INVALID_ENUM = GLES20.GL_INVALID_ENUM;
    public static final int GL_INVALID_VALUE = GLES20.GL_INVALID_VALUE;
    public static final int GL_INVALID_OPERATION = GLES20.GL_INVALID_OPERATION;

    public static final int GL_TEXTURE_2D = GLES20.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_CUBE_MAP = GLES20.GL_TEXTURE_CUBE_MAP;
    public static final int GL_TEXTURE_BINDING_2D = GLES20.GL_TEXTURE_BINDING_2D;
    public static final int GL_UNPACK_ALIGNMENT = GLES20.GL_UNPACK_ALIGNMENT;

    // Common texture formats used by glow-core
    public static final int GL_RGBA = GLES20.GL_RGBA;

    public static final int GL_RENDERBUFFER = GLES20.GL_RENDERBUFFER;
    public static final int GL_RENDERBUFFER_BINDING = GLES20.GL_RENDERBUFFER_BINDING;

    public static final int GL_FRAMEBUFFER = GLES20.GL_FRAMEBUFFER;
    public static final int GL_FRAMEBUFFER_BINDING = GLES20.GL_FRAMEBUFFER_BINDING;
    public static final int GL_FRAMEBUFFER_COMPLETE = GLES20.GL_FRAMEBUFFER_COMPLETE;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = GLES20.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = GLES20.GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_UNSUPPORTED = GLES20.GL_FRAMEBUFFER_UNSUPPORTED;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = GLES30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE; // ES 3.0+
    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = GLES32.GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS; // ES 3.2

    public static final int GL_COLOR_ATTACHMENT0 = GLES20.GL_COLOR_ATTACHMENT0;
    public static final int GL_COLOR_ATTACHMENT1 = GLES20.GL_COLOR_ATTACHMENT0+1;
    public static final int GL_COLOR_ATTACHMENT2 = GLES20.GL_COLOR_ATTACHMENT0+2;
    public static final int GL_COLOR_ATTACHMENT3 = GLES20.GL_COLOR_ATTACHMENT0+3;
    public static final int GL_COLOR_ATTACHMENT4 = GLES20.GL_COLOR_ATTACHMENT0+4;
    public static final int GL_COLOR_ATTACHMENT5 = GLES20.GL_COLOR_ATTACHMENT0+5;
    public static final int GL_COLOR_ATTACHMENT6 = GLES20.GL_COLOR_ATTACHMENT0+6;
    public static final int GL_COLOR_ATTACHMENT7 = GLES20.GL_COLOR_ATTACHMENT0+7;

    public static final int GL_DEPTH_ATTACHMENT = GLES20.GL_DEPTH_ATTACHMENT;
    public static final int GL_STENCIL_ATTACHMENT = GLES20.GL_STENCIL_ATTACHMENT;


    public static final int GL_COMPILE_STATUS = GLES20.GL_COMPILE_STATUS;
    public static final int GL_LINK_STATUS = GLES20.GL_LINK_STATUS;

    // ES 3.0 texture targets/bindings
    public static final int GL_TEXTURE_2D_ARRAY = GLES30.GL_TEXTURE_2D_ARRAY;
    public static final int GL_TEXTURE_3D = GLES30.GL_TEXTURE_3D;
    public static final int GL_TEXTURE_BINDING_3D = GLES30.GL_TEXTURE_BINDING_3D;

    // Vertex specification
    public static void glEnableVertexAttribArray(int index) { GLES20.glEnableVertexAttribArray(index); }
    public static void glDisableVertexAttribArray(int index) { GLES20.glDisableVertexAttribArray(index); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) {
        GLES20.glVertexAttribPointer(index, size, type, normalized, stride, (ByteBuffer) pointer);
    }
    public static void glDrawArrays(int mode, int first, int count) { GLES20.glDrawArrays(mode, first, count); }

    // Texture
    public static void glBindTexture(int target, int texture) { GLES20.glBindTexture(target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) {
        if (n == 1) {
            textures[offset] = GLES20.glGenTextures();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GLES20.glGenTextures(buf);
                buf.get(textures, offset, n);
            }
        }
    }
    public static void glDeleteTextures(int n, int[] textures, int offset) {
        if (n == 1) {
            GLES20.glDeleteTextures(textures[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(textures, offset, n).flip();
                GLES20.glDeleteTextures(buf);
            }
        }
    }
    public static void glTexParameteri(int target, int pname, int param) { GLES20.glTexParameteri(target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) {
        GLES20.glTexImage2D(target, level, internalformat, width, height, border, format, type, (ByteBuffer) pixels);
    }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) {
        GLES20.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, (ByteBuffer) pixels);
    }
    public static void glPixelStorei(int pname, int param) { GLES20.glPixelStorei(pname, param); }
    public static void glGenerateMipmap(int target) { GLES20.glGenerateMipmap(target); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        GLES30.glTexStorage2D(target, levels, internalformat, width, height);
    }

    // Program/shader
    public static int glCreateProgram() { return GLES20.glCreateProgram(); }
    public static void glDeleteProgram(int program) { GLES20.glDeleteProgram(program); }
    public static int glCreateShader(int type) { return GLES20.glCreateShader(type); }
    public static void glDeleteShader(int shader) { GLES20.glDeleteShader(shader); }
    public static void glShaderSource(int shader, String string) { GLES20.glShaderSource(shader, string); }
    public static void glCompileShader(int shader) { GLES20.glCompileShader(shader); }
    public static void glAttachShader(int program, int shader) { GLES20.glAttachShader(program, shader); }
    public static void glLinkProgram(int program) { GLES20.glLinkProgram(program); }
    public static void glUseProgram(int program) { GLES20.glUseProgram(program); }
    public static int glGetAttribLocation(int program, String name) { return GLES20.glGetAttribLocation(program, name); }
    public static int glGetUniformLocation(int program, String name) { return GLES20.glGetUniformLocation(program, name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GLES20.glGetProgramiv(program, pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static String glGetProgramInfoLog(int program) { return GLES20.glGetProgramInfoLog(program); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GLES20.glGetShaderiv(shader, pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static String glGetShaderInfoLog(int shader) { return GLES20.glGetShaderInfoLog(shader); }

    // Uniforms
    public static void glUniform1i(int location, int x) { GLES20.glUniform1i(location, x); }
    public static void glUniform1f(int location, float x) { GLES20.glUniform1f(location, x); }
    public static void glUniform2f(int location, float x, float y) { GLES20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { GLES20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { GLES20.glUniform4f(location, x, y, z, w); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int elems = count * 9;
            FloatBuffer fb = stack.mallocFloat(elems);
            fb.put(value, offset, elems).flip();
            GLES20.glUniformMatrix3fv(location, transpose, fb);
        }
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int elems = count * 16;
            FloatBuffer fb = stack.mallocFloat(elems);
            fb.put(value, offset, elems).flip();
            GLES20.glUniformMatrix4fv(location, transpose, fb);
        }
    }

    // Renderbuffer
    public static void glBindRenderbuffer(int target, int renderbuffer) { GLES20.glBindRenderbuffer(target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) {
        if (n == 1) {
            renderbuffers[offset] = GLES20.glGenRenderbuffers();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GLES20.glGenRenderbuffers(buf);
                buf.get(renderbuffers, offset, n);
            }
        }
    }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) {
        if (n == 1) {
            GLES20.glDeleteRenderbuffers(renderbuffers[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(renderbuffers, offset, n).flip();
                GLES20.glDeleteRenderbuffers(buf);
            }
        }
    }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) {
        GLES20.glRenderbufferStorage(target, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        GLES30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    // Framebuffer
    public static void glBindFramebuffer(int target, int framebuffer) { GLES20.glBindFramebuffer(target, framebuffer); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) {
        if (n == 1) {
            framebuffers[offset] = GLES20.glGenFramebuffers();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GLES20.glGenFramebuffers(buf);
                buf.get(framebuffers, offset, n);
            }
        }
    }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) {
        if (n == 1) {
            GLES20.glDeleteFramebuffers(framebuffers[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(framebuffers, offset, n).flip();
                GLES20.glDeleteFramebuffers(buf);
            }
        }
    }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) {
        GLES20.glFramebufferRenderbuffer(target, attachment, renderbuffertarget, renderbuffer);
    }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        GLES20.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }
    public static int glCheckFramebufferStatus(int target) { return GLES20.glCheckFramebufferStatus(target); }

    // Error handling & queries
    public static int glGetError() { return GLES20.glGetError(); }
    public static void glGetIntegerv(int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GLES20.glGetIntegerv(pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }

    public static int glGetInteger(int pname) {
        return GLES20.glGetInteger(pname);
    }

    public static String glGetString(int name) {
        return GLES20.glGetString(name);
    }

}
