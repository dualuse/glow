package io.github.dualuse.glam;

/** Android OpenGL ES 3.0 provider for glam API. */
public final class GLES30 {
    private GLES30() {}

    public static final int GL_TEXTURE_2D_ARRAY = android.opengl.GLES30.GL_TEXTURE_2D_ARRAY;
    public static final int GL_TEXTURE_3D = android.opengl.GLES30.GL_TEXTURE_3D;
    public static final int GL_TEXTURE_BINDING_3D = android.opengl.GLES30.GL_TEXTURE_BINDING_3D;

    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = android.opengl.GLES30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE;

    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) {
        android.opengl.GLES30.glTexStorage2D(target, levels, internalformat, width, height);
    }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        android.opengl.GLES30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }
}
