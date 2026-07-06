package io.github.dualuse.glow;

/**
 * The canonical GL error and status codes of the GLAM contract — {@code glGetError()} results and
 * {@code glCheckFramebufferStatus()} results. Like {@link GLConstants}, these live in
 * {@code glam-constants}, the common base project every {@code glam-*} provider depends on, so there
 * is exactly one definition of each value.
 */
public interface GLErrors {

    // glGetError()
    int GL_NO_ERROR = 0,
        GL_INVALID_ENUM = 0x0500,
        GL_INVALID_VALUE = 0x0501,
        GL_INVALID_OPERATION = 0x0502,
        GL_OUT_OF_MEMORY = 0x0505,
        GL_INVALID_FRAMEBUFFER_OPERATION = 0x0506;

    // glCheckFramebufferStatus()
    int GL_FRAMEBUFFER_COMPLETE = 0x8CD5,
        GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT = 0x8CD6,
        GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT = 0x8CD7,
        GL_FRAMEBUFFER_INCOMPLETE_DIMENSIONS = 0x8CD9,      // ES
        GL_FRAMEBUFFER_UNSUPPORTED = 0x8CDD,
        GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE = 0x8D56,     // ES 3.0+ / GL 3.0+
        GL_FRAMEBUFFER_INCOMPLETE_LAYER_TARGETS = 0x8DA8;   // ES 3.2 / GL 3.0+
}