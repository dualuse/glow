package io.github.dualuse.glam;

/**
 * Dummy/OpenGL abstraction API for GLES30. See GLES20 for details.
 */
public final class GLES30 {
    private GLES30() {}

    public static final int GL_TEXTURE_2D_ARRAY = 0x8C1A;
    public static final int GL_TEXTURE_3D = 0x806F;
    public static final int GL_TEXTURE_BINDING_3D = 0x806A;

    public static final int GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = 0x8D56;

    public static void glTexStorage2D(int target, int levels, int internalformat, int width, int height) { unsupported(); }
    public static void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) { unsupported(); }

    private static void unsupported() {
        throw new DummyOperationException();
    }
}
