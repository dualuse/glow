package io.github.dualuse.glow;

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
    public static int glCreateShader(int type) { return GL20.glCreateShader(type); }
    public static void glShaderSource(int shader, String source) { GL20.glShaderSource(shader, source); }
    public static void glCompileShader(int shader) { GL20.glCompileShader(shader); }
    public static void glGetShaderiv(int shader, int pname, int[] params, int offset) {
        if (params.length - offset < 1) throw new IllegalArgumentException("params must have at least one slot");
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(1);
            GL20.glGetShaderiv(shader, pname, buf);
            params[offset] = buf.get(0);
        }
    }
    public static String glGetShaderInfoLog(int shader) { return GL20.glGetShaderInfoLog(shader); }
    public static void glDeleteShader(int shader) { GL20.glDeleteShader(shader); }

    public static int glCreateProgram() { return GL20.glCreateProgram(); }
    public static void glAttachShader(int program, int shader) { GL20.glAttachShader(program, shader); }
    public static void glDetachShader(int program, int shader) { GL20.glDetachShader(program, shader); }
    public static void glLinkProgram(int program) { GL20.glLinkProgram(program); }
    public static void glUseProgram(int program) { GL20.glUseProgram(program); }
    public static void glGetProgramiv(int program, int pname, int[] params, int offset) {
        if (params.length - offset < 1) throw new IllegalArgumentException("params must have at least one slot");
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(1);
            GL20.glGetProgramiv(program, pname, buf);
            params[offset] = buf.get(0);
        }
    }
    public static String glGetProgramInfoLog(int program) { return GL20.glGetProgramInfoLog(program); }
    public static void glDeleteProgram(int program) { GL20.glDeleteProgram(program); }

    // Uniforms
    public static int glGetUniformLocation(int program, String name) { return GL20.glGetUniformLocation(program, name); }
    public static void glUniform1i(int location, int v0) { GL20.glUniform1i(location, v0); }
    public static void glUniform1f(int location, float v0) { GL20.glUniform1f(location, v0); }
    public static void glUniform2f(int location, float v0, float v1) { GL20.glUniform2f(location, v0, v1); }
    public static void glUniform3f(int location, float v0, float v1, float v2) { GL20.glUniform3f(location, v0, v1, v2); }
    public static void glUniform4f(int location, float v0, float v1, float v2, float v3) { GL20.glUniform4f(location, v0, v1, v2, v3); }
    public static void glUniform1iv(int location, int count, int[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(count);
            buf.put(value, offset, count).flip();
            GL20.glUniform1iv(location, buf);
        }
    }
    public static void glUniform2fv(int location, int count, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * 2);
            buf.put(value, offset, count * 2).flip();
            GL20.glUniform2fv(location, buf);
        }
    }
    public static void glUniform3fv(int location, int count, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * 3);
            buf.put(value, offset, count * 3).flip();
            GL20.glUniform3fv(location, buf);
        }
    }
    public static void glUniform4fv(int location, int count, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * 4);
            buf.put(value, offset, count * 4).flip();
            GL20.glUniform4fv(location, buf);
        }
    }
    public static void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(count * 16);
            buf.put(value, offset, count * 16).flip();
            GL20.glUniformMatrix4fv(location, transpose, buf);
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
    public static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        GL30.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }
    public static int glCheckFramebufferStatus(int target) { return GL30.glCheckFramebufferStatus(target); }

    // State queries and errors
    public static void glGetIntegerv(int pname, int[] data, int offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer buf = stack.mallocInt(1);
            GL11.glGetIntegerv(pname, buf);
            data[offset] = buf.get(0);
        }
    }
    public static int glGetError() { return GL11.glGetError(); }
}
