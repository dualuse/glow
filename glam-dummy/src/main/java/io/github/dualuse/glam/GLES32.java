package io.github.dualuse.glam;

/**
 * Dummy/OpenGL abstraction API for GLES32. See GLES20 for details.
 */
public final class GLES32 {
    private GLES32() {}

    // Duplicate commonly used type constants here for convenience
    public static final int GL_BYTE = 0x1400;
    public static final int GL_UNSIGNED_BYTE = 0x1401;
    public static final int GL_SHORT = 0x1402;
    public static final int GL_UNSIGNED_SHORT = 0x1403;
    public static final int GL_INT = 0x1404;
    public static final int GL_UNSIGNED_INT = 0x1405;
    public static final int GL_FLOAT = 0x1406;

    public static final int GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = 0x8DA8; // status code in ES 3.2

    public static void glGetIntegerv(int pname, int[] params, int offset) { unsupported(); }

    private static void unsupported() {
        throw new DummyOperationException();
    }
}
