package io.github.dualuse.glam;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL42;
import org.lwjgl.system.MemoryStack;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * LWJGL OpenGL provider for the unified GLAM API.
 */
public final class GLAM {
    private GLAM() {}

    // constants (sourced from LWJGL OpenGL bindings)
    public static final int GL_NO_ERROR = GL11.GL_NO_ERROR;
    public static final int GL_FALSE = GL11.GL_FALSE;

    public static final int GL_BYTE = GL11.GL_BYTE;
    public static final int GL_UNSIGNED_BYTE = GL11.GL_UNSIGNED_BYTE;
    public static final int GL_SHORT = GL11.GL_SHORT;
    public static final int GL_UNSIGNED_SHORT = GL11.GL_UNSIGNED_SHORT;
    public static final int GL_INT = GL11.GL_INT;
    public static final int GL_UNSIGNED_INT = GL11.GL_UNSIGNED_INT;
    public static final int GL_FLOAT = GL11.GL_FLOAT;

    public static final int GL_INVALID_ENUM = GL11.GL_INVALID_ENUM;
    public static final int GL_INVALID_VALUE = GL11.GL_INVALID_VALUE;
    public static final int GL_INVALID_OPERATION = GL11.GL_INVALID_OPERATION;

    public static final int GL_TEXTURE_2D = GL11.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_CUBE_MAP = GL13.GL_TEXTURE_CUBE_MAP;
    public static final int GL_TEXTURE_BINDING_2D = GL11.GL_TEXTURE_BINDING_2D;
    public static final int GL_UNPACK_ALIGNMENT = GL11.GL_UNPACK_ALIGNMENT;

    // Common texture formats used by glow-core
    public static final int GL_RGBA = GL11.GL_RGBA;

    public static final int GL_RENDERBUFFER = GL30.GL_RENDERBUFFER;
    public static final int GL_RENDERBUFFER_BINDING = GL30.GL_RENDERBUFFER_BINDING;

    public static final int GL_FRAMEBUFFER = GL30.GL_FRAMEBUFFER;
    public static final int GL_FRAMEBUFFER_BINDING = GL30.GL_FRAMEBUFFER_BINDING;
    public static final int GL_FRAMEBUFFER_COMPLETE = GL30.GL_FRAMEBUFFER_COMPLETE;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = GL30.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = GL30.GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT;
    public static final int GL_FRAMEBUFFER_UNSUPPORTED = GL30.GL_FRAMEBUFFER_UNSUPPORTED;
    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = GL30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE; // GL 3.0+
    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = GL32.GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS; // GL 3.2

    public static final int GL_COMPILE_STATUS = GL20.GL_COMPILE_STATUS;
    public static final int GL_LINK_STATUS = GL20.GL_LINK_STATUS;

    // GL 3.0 texture targets/bindings
    public static final int GL_TEXTURE_2D_ARRAY = GL30.GL_TEXTURE_2D_ARRAY;
    public static final int GL_TEXTURE_3D = GL12.GL_TEXTURE_3D;
    public static final int GL_TEXTURE_BINDING_3D = GL12.GL_TEXTURE_BINDING_3D;

    // Vertex specification
    public static void glEnableVertexAttribArray(int index) { GL20.glEnableVertexAttribArray(index); }
    public static void glDisableVertexAttribArray(int index) { GL20.glDisableVertexAttribArray(index); }
    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Buffer pointer) {
        GL20.glVertexAttribPointer(index, size, type, normalized, stride, (ByteBuffer) pointer);
    }
    public static void glDrawArrays(int mode, int first, int count) { GL11.glDrawArrays(mode, first, count); }

    // Texture
    public static void glBindTexture(int target, int texture) { GL11.glBindTexture(target, texture); }
    public static void glGenTextures(int n, int[] textures, int offset) {
        if (n == 1) {
            textures[offset] = GL11.glGenTextures();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GL11.glGenTextures(buf);
                buf.get(textures, offset, n);
            }
        }
    }
    public static void glDeleteTextures(int n, int[] textures, int offset) {
        if (n == 1) {
            GL11.glDeleteTextures(textures[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(textures, offset, n).flip();
                GL11.glDeleteTextures(buf);
            }
        }
    }
    public static void glTexParameteri(int target, int pname, int param) { GL11.glTexParameteri(target, pname, param); }
    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels) {
        GL11.glTexImage2D(target, level, internalformat, width, height, border, format, type, (ByteBuffer) pixels);
    }
    public static void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Buffer pixels) {
        GL11.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, (ByteBuffer) pixels);
    }
    public static void glPixelStorei(int pname, int param) { GL11.glPixelStorei(pname, param); }
    public static void glGenerateMipmap(int target) { GL30.glGenerateMipmap(target); }
    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        GL42.glTexStorage2D(target, levels, internalformat, width, height);
    }

    // Program/shader
    public static int glCreateProgram() { return GL20.glCreateProgram(); }
    public static void glDeleteProgram(int program) { GL20.glDeleteProgram(program); }
    public static int glCreateShader(int type) { return GL20.glCreateShader(type); }
    public static void glDeleteShader(int shader) { GL20.glDeleteShader(shader); }
    public static void glShaderSource(int shader, String string) { GL20.glShaderSource(shader, string); }
    public static void glCompileShader(int shader) { GL20.glCompileShader(shader); }
    public static void glAttachShader(int program, int shader) { GL20.glAttachShader(program, shader); }
    public static void glLinkProgram(int program) { GL20.glLinkProgram(program); }
    public static void glUseProgram(int program) { GL20.glUseProgram(program); }
    public static int glGetAttribLocation(int program, String name) { return GL20.glGetAttribLocation(program, name); }
    public static int glGetUniformLocation(int program, String name) { return GL20.glGetUniformLocation(program, name); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GL20.glGetProgramiv(program, pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static String glGetProgramInfoLog(int program) { return GL20.glGetProgramInfoLog(program); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GL20.glGetShaderiv(shader, pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
    public static String glGetShaderInfoLog(int shader) { return GL20.glGetShaderInfoLog(shader); }

    // Uniforms
    public static void glUniform1i(int location, int x) { GL20.glUniform1i(location, x); }
    public static void glUniform1f(int location, float x) { GL20.glUniform1f(location, x); }
    public static void glUniform2f(int location, float x, float y) { GL20.glUniform2f(location, x, y); }
    public static void glUniform3f(int location, float x, float y, float z) { GL20.glUniform3f(location, x, y, z); }
    public static void glUniform4f(int location, float x, float y, float z, float w) { GL20.glUniform4f(location, x, y, z, w); }
    public static void glUniformMatrix3fv(int location, int count, boolean transpose, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int elems = count * 9;
            FloatBuffer fb = stack.mallocFloat(elems);
            fb.put(value, offset, elems).flip();
            GL20.glUniformMatrix3fv(location, transpose, fb);
        }
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int elems = count * 16;
            FloatBuffer fb = stack.mallocFloat(elems);
            fb.put(value, offset, elems).flip();
            GL20.glUniformMatrix4fv(location, transpose, fb);
        }
    }

    // Renderbuffer
    public static void glBindRenderbuffer(int target, int renderbuffer) { GL30.glBindRenderbuffer(target, renderbuffer); }
    public static void glGenRenderbuffers(int n, int[] renderbuffers, int offset) {
        if (n == 1) {
            renderbuffers[offset] = GL30.glGenRenderbuffers();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GL30.glGenRenderbuffers(buf);
                buf.get(renderbuffers, offset, n);
            }
        }
    }
    public static void glDeleteRenderbuffers(int n, int[] renderbuffers, int offset) {
        if (n == 1) {
            GL30.glDeleteRenderbuffers(renderbuffers[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(renderbuffers, offset, n).flip();
                GL30.glDeleteRenderbuffers(buf);
            }
        }
    }
    public static void glRenderbufferStorage(int target, int internalformat, int width, int height) {
        GL30.glRenderbufferStorage(target, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        GL30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    // Framebuffer
    public static void glBindFramebuffer(int target, int framebuffer) { GL30.glBindFramebuffer(target, framebuffer); }
    public static void glGenFramebuffers(int n, int[] framebuffers, int offset) {
        if (n == 1) {
            framebuffers[offset] = GL30.glGenFramebuffers();
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                GL30.glGenFramebuffers(buf);
                buf.get(framebuffers, offset, n);
            }
        }
    }
    public static void glDeleteFramebuffers(int n, int[] framebuffers, int offset) {
        if (n == 1) {
            GL30.glDeleteFramebuffers(framebuffers[offset]);
        } else {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer buf = stack.mallocInt(n);
                buf.put(framebuffers, offset, n).flip();
                GL30.glDeleteFramebuffers(buf);
            }
        }
    }
    public static void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer) {
        GL30.glFramebufferRenderbuffer(target, attachment, renderbuffertarget, renderbuffer);
    }
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        GL30.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }
    public static int glCheckFramebufferStatus(int target) { return GL30.glCheckFramebufferStatus(target); }

    // Error handling & queries
    public static int glGetError() { return GL11.glGetError(); }
    public static void glGetIntegerv(int pname, int[] params, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(params.length - offset);
            GL11.glGetIntegerv(pname, buf);
            buf.get(params, offset, buf.remaining());
        }
    }
}
