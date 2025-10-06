package io.github.dualuse.glow;

public interface GLConstants {

    // Common GL constants (must match real GL values; keep in sync with providers)
    public static final int GL_FALSE = 0,

    GL_BYTE = 0x1400,
            GL_UNSIGNED_BYTE = 0x1401,
            GL_SHORT = 0x1402,
            GL_UNSIGNED_SHORT = 0x1403,
            GL_INT = 0x1404,
            GL_UNSIGNED_INT = 0x1405,
            GL_FLOAT = 0x1406,

    GL_TEXTURE_2D = 0x0DE1,
            GL_TEXTURE_CUBE_MAP = 0x8513,
            GL_TEXTURE_BINDING_2D = 0x8069,
            GL_UNPACK_ALIGNMENT = 0x0CF5,

    GL_RENDERBUFFER = 0x8D41,
            GL_RENDERBUFFER_BINDING = 0x8CA7,

    GL_FRAMEBUFFER = 0x8D40,
            GL_READ_FRAMEBUFFER = 0x8CA8,
            GL_DRAW_FRAMEBUFFER = 0x8CA9,
            GL_FRAMEBUFFER_BINDING = 0x8CA6,

    GL_COLOR_ATTACHMENT0 = 0x8CE0,
            GL_COLOR_ATTACHMENT1 = 0x8CE1,
            GL_COLOR_ATTACHMENT2 = 0x8CE2,
            GL_COLOR_ATTACHMENT3 = 0x8CE3,
            GL_COLOR_ATTACHMENT4 = 0x8CE4,
            GL_COLOR_ATTACHMENT5 = 0x8CE5,
            GL_COLOR_ATTACHMENT6 = 0x8CE6,
            GL_COLOR_ATTACHMENT7 = 0x8CE7,

    GL_DEPTH_ATTACHMENT = 0x8D00,
            GL_STENCIL_ATTACHMENT = 0x8D20,

    GL_COMPILE_STATUS = 0x8B81,
            GL_LINK_STATUS = 0x8B82,

    // ES 3.0 texture targets/bindings
    GL_TEXTURE_2D_ARRAY = 0x8C1A,
            GL_TEXTURE_3D = 0x806F,
            GL_TEXTURE_BINDING_3D = 0x806A;


    public static final int
            GL_NEAREST = 0x2600,
            GL_LINEAR = 0x2601,
            GL_CLAMP_TO_EDGE = 0x812F;

    public static final int
            GL_DEPTH_COMPONENT16 = 0x81A5,
            GL_DEPTH_COMPONENT24 = 0x81A6,
            GL_DEPTH_COMPONENT32 = 0x81A7,
            GL_DEPTH_COMPONENT32F = 0x881A,
            GL_STENCIL_INDEX8 = 0x8D48,
            GL_STENCIL_INDEX16 = 0x8D49
                ;

    public static final int
            GL_RGB = 0x1907,
            GL_RGBA = 0x1908,
            GL_DEPTH_STENCIL = 0x84F9;

    public static final int
            GL_RGB8 = 0x8051,
            GL_RGB16F = 0x881B,
            GL_RGB32F = 0x8815,
            GL_RGBA8 = 0x8058,
            GL_RGBA16F = 0x881A,
            GL_RGBA32F = 0x8814,
            GL_R8 = 0x8229,
            GL_RG8 = 0x822B,
            GL_R16F = 0x822D,
            GL_R32F = 0x822E,
            GL_R8I = 0x8231,
            GL_R16I = 0x8233,
            GL_R32I = 0x8235,
            GL_R8UI = 0x8232,
            GL_R16UI = 0x8234,
            GL_R32UI = 0x8236,
            GL_RG16F = 0x822F,
            GL_RG32F = 0x8230,
            GL_RGB5_A1 = 0x8057,
            GL_RGB565 = 0x8D62,
            GL_RGBA4 = 0x8056;
}
