package io.github.dualuse.glow;

/**
 * The canonical GL constants of the GLAM contract ("GL Abstract Model").
 * <p>
 * These are the raw Khronos token values, shared verbatim by desktop OpenGL and OpenGL ES for
 * every name listed here — which is why they live in {@code glam-constants}, the common base project
 * every {@code glam-*} provider depends on. There is exactly one definition; providers cannot
 * drift.
 * <p>
 * The selection is deliberately the ES2/ES3-safe, bread-and-butter subset used by everyday GL
 * programming (and by {@code glow-core}). Anything platform-exclusive (e.g. {@code GL_QUADS})
 * is intentionally absent — reach for the platform binding directly; Glow is designed to intertwine
 * with raw GL code.
 */
public interface GLConstants {

    ///////////////////////////////////////////////////////////////////////// booleans & types

    int GL_FALSE = 0,
        GL_TRUE = 1;

    int GL_BYTE = 0x1400,
        GL_UNSIGNED_BYTE = 0x1401,
        GL_SHORT = 0x1402,
        GL_UNSIGNED_SHORT = 0x1403,
        GL_INT = 0x1404,
        GL_UNSIGNED_INT = 0x1405,
        GL_FLOAT = 0x1406,
        GL_DOUBLE = 0x140A,              // desktop (not an ES vertex attribute type)
        GL_HALF_FLOAT = 0x140B,          // ES 3.0+ / desktop (ES 2.0 uses GL_HALF_FLOAT_OES)
        GL_HALF_FLOAT_OES = 0x8D61,      // the ES 2.0 half-float token (OES_texture_half_float)
        GL_FIXED = 0x140C;

    int GL_UNSIGNED_SHORT_4_4_4_4 = 0x8033,
        GL_UNSIGNED_SHORT_5_5_5_1 = 0x8034,
        GL_UNSIGNED_SHORT_5_6_5 = 0x8363,
        GL_UNSIGNED_INT_24_8 = 0x84FA;   // ES 3.0+ (ES 2.0: OES_packed_depth_stencil)

    ///////////////////////////////////////////////////////////////////////// primitives

    int GL_POINTS = 0x0000,
        GL_LINES = 0x0001,
        GL_LINE_LOOP = 0x0002,
        GL_LINE_STRIP = 0x0003,
        GL_TRIANGLES = 0x0004,
        GL_TRIANGLE_STRIP = 0x0005,
        GL_TRIANGLE_FAN = 0x0006;

    ///////////////////////////////////////////////////////////////////////// clear bits

    int GL_DEPTH_BUFFER_BIT = 0x0100,
        GL_STENCIL_BUFFER_BIT = 0x0400,
        GL_COLOR_BUFFER_BIT = 0x4000;

    ///////////////////////////////////////////////////////////////////////// capabilities (glEnable/glDisable)

    int GL_BLEND = 0x0BE2,
        GL_DEPTH_TEST = 0x0B71,
        GL_STENCIL_TEST = 0x0B90,
        GL_SCISSOR_TEST = 0x0C11,
        GL_CULL_FACE = 0x0B44,
        GL_DITHER = 0x0BD0,
        GL_POLYGON_OFFSET_FILL = 0x8037,
        GL_SAMPLE_ALPHA_TO_COVERAGE = 0x809E,
        GL_SAMPLE_COVERAGE = 0x80A0;

    ///////////////////////////////////////////////////////////////////////// blending

    int GL_ZERO = 0,
        GL_ONE = 1,
        GL_SRC_COLOR = 0x0300,
        GL_ONE_MINUS_SRC_COLOR = 0x0301,
        GL_SRC_ALPHA = 0x0302,
        GL_ONE_MINUS_SRC_ALPHA = 0x0303,
        GL_DST_ALPHA = 0x0304,
        GL_ONE_MINUS_DST_ALPHA = 0x0305,
        GL_DST_COLOR = 0x0306,
        GL_ONE_MINUS_DST_COLOR = 0x0307,
        GL_SRC_ALPHA_SATURATE = 0x0308,
        GL_CONSTANT_COLOR = 0x8001,
        GL_ONE_MINUS_CONSTANT_COLOR = 0x8002,
        GL_CONSTANT_ALPHA = 0x8003,
        GL_ONE_MINUS_CONSTANT_ALPHA = 0x8004;

    int GL_FUNC_ADD = 0x8006,
        GL_FUNC_SUBTRACT = 0x800A,
        GL_FUNC_REVERSE_SUBTRACT = 0x800B,
        GL_MIN = 0x8007,                 // ES 3.0+ (ES 2.0: EXT_blend_minmax)
        GL_MAX = 0x8008;                 // ES 3.0+ (ES 2.0: EXT_blend_minmax)

    ///////////////////////////////////////////////////////////////////////// depth & stencil

    int GL_NEVER = 0x0200,
        GL_LESS = 0x0201,
        GL_EQUAL = 0x0202,
        GL_LEQUAL = 0x0203,
        GL_GREATER = 0x0204,
        GL_NOTEQUAL = 0x0205,
        GL_GEQUAL = 0x0206,
        GL_ALWAYS = 0x0207;

    int GL_KEEP = 0x1E00,
        GL_REPLACE = 0x1E01,
        GL_INCR = 0x1E02,
        GL_DECR = 0x1E03,
        GL_INVERT = 0x150A,
        GL_INCR_WRAP = 0x8507,
        GL_DECR_WRAP = 0x8508;

    int GL_DEPTH_WRITEMASK = 0x0B72,
        GL_DEPTH_CLEAR_VALUE = 0x0B73,
        GL_DEPTH_FUNC = 0x0B74;

    ///////////////////////////////////////////////////////////////////////// face culling

    int GL_FRONT = 0x0404,
        GL_BACK = 0x0405,
        GL_FRONT_AND_BACK = 0x0408,
        GL_CW = 0x0900,
        GL_CCW = 0x0901;

    ///////////////////////////////////////////////////////////////////////// texture targets & bindings

    int GL_TEXTURE_2D = 0x0DE1,
        GL_TEXTURE_3D = 0x806F,          // ES 3.0+ (image upload via the platform binding — see glam-api's scope notes)
        GL_TEXTURE_2D_ARRAY = 0x8C1A,    // ES 3.0+ (image upload via the platform binding — see glam-api's scope notes)
        GL_TEXTURE_CUBE_MAP = 0x8513;

    int GL_TEXTURE_CUBE_MAP_POSITIVE_X = 0x8515,
        GL_TEXTURE_CUBE_MAP_NEGATIVE_X = 0x8516,
        GL_TEXTURE_CUBE_MAP_POSITIVE_Y = 0x8517,
        GL_TEXTURE_CUBE_MAP_NEGATIVE_Y = 0x8518,
        GL_TEXTURE_CUBE_MAP_POSITIVE_Z = 0x8519,
        GL_TEXTURE_CUBE_MAP_NEGATIVE_Z = 0x851A;

    int GL_TEXTURE_BINDING_2D = 0x8069,
        GL_TEXTURE_BINDING_3D = 0x806A,        // ES 3.0+
        GL_TEXTURE_BINDING_2D_ARRAY = 0x8C1D,  // ES 3.0+
        GL_TEXTURE_BINDING_CUBE_MAP = 0x8514;

    int GL_TEXTURE0 = 0x84C0,
        GL_TEXTURE1 = 0x84C1,
        GL_TEXTURE2 = 0x84C2,
        GL_TEXTURE3 = 0x84C3,
        GL_TEXTURE4 = 0x84C4,
        GL_TEXTURE5 = 0x84C5,
        GL_TEXTURE6 = 0x84C6,
        GL_TEXTURE7 = 0x84C7;

    ///////////////////////////////////////////////////////////////////////// texture parameters

    int GL_TEXTURE_MAG_FILTER = 0x2800,
        GL_TEXTURE_MIN_FILTER = 0x2801,
        GL_TEXTURE_WRAP_S = 0x2802,
        GL_TEXTURE_WRAP_T = 0x2803,
        GL_TEXTURE_WRAP_R = 0x8072,        // ES 3.0+
        GL_TEXTURE_BASE_LEVEL = 0x813C,    // ES 3.0+
        GL_TEXTURE_MAX_LEVEL = 0x813D,     // ES 3.0+
        GL_TEXTURE_MIN_LOD = 0x813A,       // ES 3.0+
        GL_TEXTURE_MAX_LOD = 0x813B,       // ES 3.0+
        GL_TEXTURE_COMPARE_MODE = 0x884C,  // ES 3.0+
        GL_TEXTURE_COMPARE_FUNC = 0x884D,  // ES 3.0+
        GL_COMPARE_REF_TO_TEXTURE = 0x884E; // ES 3.0+

    int GL_NEAREST = 0x2600,
        GL_LINEAR = 0x2601,
        GL_NEAREST_MIPMAP_NEAREST = 0x2700,
        GL_LINEAR_MIPMAP_NEAREST = 0x2701,
        GL_NEAREST_MIPMAP_LINEAR = 0x2702,
        GL_LINEAR_MIPMAP_LINEAR = 0x2703;

    int GL_REPEAT = 0x2901,
        GL_CLAMP_TO_EDGE = 0x812F,
        GL_MIRRORED_REPEAT = 0x8370;

    ///////////////////////////////////////////////////////////////////////// pixel storage

    int GL_UNPACK_ALIGNMENT = 0x0CF5,
        GL_PACK_ALIGNMENT = 0x0D05,
        GL_UNPACK_ROW_LENGTH = 0x0CF2,   // ES 3.0+
        GL_PACK_ROW_LENGTH = 0x0D02;     // ES 3.0+

    ///////////////////////////////////////////////////////////////////////// pixel formats (client data)

    int GL_STENCIL_INDEX = 0x1901,       // desktop
        GL_DEPTH_COMPONENT = 0x1902,
        GL_RED = 0x1903,                 // ES 3.0+ / desktop
        GL_ALPHA = 0x1906,               // ES / desktop compatibility profile
        GL_RGB = 0x1907,
        GL_RGBA = 0x1908,
        GL_LUMINANCE = 0x1909,           // ES / desktop compatibility profile
        GL_LUMINANCE_ALPHA = 0x190A,     // ES / desktop compatibility profile
        GL_RG = 0x8227,                  // ES 3.0+ / desktop
        GL_RED_INTEGER = 0x8D94,         // ES 3.0+
        GL_RGB_INTEGER = 0x8D98,         // ES 3.0+
        GL_RGBA_INTEGER = 0x8D99,        // ES 3.0+
        GL_DEPTH_STENCIL = 0x84F9,       // ES 3.0+ (ES 2.0: OES_packed_depth_stencil)
        GL_BGRA = 0x80E1;                // desktop + common ES extension

    ///////////////////////////////////////////////////////////////////////// sized internal formats
    // As glTexImage2D internalformats these are ES 3.0+ / desktop — ES 2.0 takes only the unsized
    // base formats (GL_RGB, GL_RGBA, ...). On ES 2.0 renderbuffers, exactly RGBA4, RGB5_A1,
    // RGB565, DEPTH_COMPONENT16 and STENCIL_INDEX8 are valid storage formats.

    int GL_R8 = 0x8229,
        GL_RG8 = 0x822B,
        GL_RGB8 = 0x8051,
        GL_RGBA8 = 0x8058,
        GL_RGBA4 = 0x8056,
        GL_RGB5_A1 = 0x8057,
        GL_RGB565 = 0x8D62,
        GL_R16F = 0x822D,
        GL_R32F = 0x822E,
        GL_RG16F = 0x822F,
        GL_RG32F = 0x8230,
        GL_RGB16F = 0x881B,
        GL_RGB32F = 0x8815,
        GL_RGBA16F = 0x881A,
        GL_RGBA32F = 0x8814,
        GL_R8I = 0x8231,
        GL_R16I = 0x8233,
        GL_R32I = 0x8235,
        GL_DEPTH_COMPONENT16 = 0x81A5,
        GL_DEPTH_COMPONENT24 = 0x81A6,
        GL_DEPTH_COMPONENT32F = 0x8CAC,
        GL_DEPTH24_STENCIL8 = 0x88F0,
        GL_DEPTH32F_STENCIL8 = 0x8CAD,
        GL_STENCIL_INDEX8 = 0x8D48;

    ///////////////////////////////////////////////////////////////////////// shaders & programs

    int GL_FRAGMENT_SHADER = 0x8B30,
        GL_VERTEX_SHADER = 0x8B31,
        GL_SHADER_TYPE = 0x8B4F,
        GL_DELETE_STATUS = 0x8B80,
        GL_COMPILE_STATUS = 0x8B81,
        GL_LINK_STATUS = 0x8B82,
        GL_VALIDATE_STATUS = 0x8B83,
        GL_INFO_LOG_LENGTH = 0x8B84,
        GL_ATTACHED_SHADERS = 0x8B85,
        GL_ACTIVE_UNIFORMS = 0x8B86,
        GL_ACTIVE_ATTRIBUTES = 0x8B89,
        GL_CURRENT_PROGRAM = 0x8B8D;

    ///////////////////////////////////////////////////////////////////////// buffer objects

    int GL_ARRAY_BUFFER = 0x8892,
        GL_ELEMENT_ARRAY_BUFFER = 0x8893,
        GL_ARRAY_BUFFER_BINDING = 0x8894,
        GL_ELEMENT_ARRAY_BUFFER_BINDING = 0x8895,
        GL_PIXEL_PACK_BUFFER = 0x88EB,       // ES 3.0+
        GL_PIXEL_UNPACK_BUFFER = 0x88EC,     // ES 3.0+
        GL_COPY_READ_BUFFER = 0x8F36,        // ES 3.0+
        GL_COPY_WRITE_BUFFER = 0x8F37,       // ES 3.0+
        GL_UNIFORM_BUFFER = 0x8A11;          // ES 3.0+

    int GL_STREAM_DRAW = 0x88E0,
        GL_STATIC_DRAW = 0x88E4,
        GL_DYNAMIC_DRAW = 0x88E8;

    int GL_BUFFER_SIZE = 0x8764,
        GL_BUFFER_USAGE = 0x8765;

    ///////////////////////////////////////////////////////////////////////// vertex array objects

    int GL_VERTEX_ARRAY_BINDING = 0x85B5;    // ES 3.0+ / GL 3.0+

    ///////////////////////////////////////////////////////////////////////// framebuffers & renderbuffers

    int GL_FRAMEBUFFER = 0x8D40,
        GL_READ_FRAMEBUFFER = 0x8CA8,        // ES 3.0+
        GL_DRAW_FRAMEBUFFER = 0x8CA9,        // ES 3.0+
        GL_FRAMEBUFFER_BINDING = 0x8CA6,     // == GL_DRAW_FRAMEBUFFER_BINDING
        GL_READ_FRAMEBUFFER_BINDING = 0x8CAA, // ES 3.0+
        GL_RENDERBUFFER = 0x8D41,
        GL_RENDERBUFFER_BINDING = 0x8CA7;

    int GL_COLOR_ATTACHMENT0 = 0x8CE0,
        GL_COLOR_ATTACHMENT1 = 0x8CE1,       // ATTACHMENT1..7: ES 3.0+ (multiple render targets)
        GL_COLOR_ATTACHMENT2 = 0x8CE2,
        GL_COLOR_ATTACHMENT3 = 0x8CE3,
        GL_COLOR_ATTACHMENT4 = 0x8CE4,
        GL_COLOR_ATTACHMENT5 = 0x8CE5,
        GL_COLOR_ATTACHMENT6 = 0x8CE6,
        GL_COLOR_ATTACHMENT7 = 0x8CE7,
        GL_DEPTH_ATTACHMENT = 0x8D00,
        GL_STENCIL_ATTACHMENT = 0x8D20,
        GL_DEPTH_STENCIL_ATTACHMENT = 0x821A;

    int GL_MAX_COLOR_ATTACHMENTS = 0x8CDF,   // ES 3.0+
        GL_MAX_RENDERBUFFER_SIZE = 0x84E8,
        GL_MAX_SAMPLES = 0x8D57;             // ES 3.0+

    ///////////////////////////////////////////////////////////////////////// limits & string queries

    int GL_MAX_TEXTURE_SIZE = 0x0D33,
        GL_MAX_VERTEX_ATTRIBS = 0x8869,
        GL_MAX_TEXTURE_IMAGE_UNITS = 0x8872,
        GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS = 0x8B4D,
        GL_VIEWPORT = 0x0BA2,
        GL_SCISSOR_BOX = 0x0C10;

    int GL_VENDOR = 0x1F00,
        GL_RENDERER = 0x1F01,
        GL_VERSION = 0x1F02,
        GL_EXTENSIONS = 0x1F03,
        GL_SHADING_LANGUAGE_VERSION = 0x8B8C;
}