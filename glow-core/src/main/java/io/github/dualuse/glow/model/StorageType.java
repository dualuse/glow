package io.github.dualuse.glow.model;


/**
 * Type-safe GL <em>internal</em> texture/renderbuffer formats — the GPU-side storage layout
 * (e.g. {@code RGBA8}, {@code DEPTH_COMPONENT24}, {@code RGBA32F}). Each constant carries the raw GL
 * enum in {@link #value}. Contrast with {@link PixelType} (the client-data channel layout) and
 * {@link ComponentType} (the client-data component type).
 * <p>
 * Portability note: OpenGL ES 2.0 only accepts the <em>unsized</em> base formats ({@link #RGBA},
 * {@link #RGB}, ...) as a {@code glTexImage2D} internalformat — the driver picks the sized layout.
 * The sized constants require desktop GL or ES 3.0.
 */
public enum StorageType {
    // Unsized base formats — the only glTexImage2D internalformats legal on OpenGL ES 2.0
    /** unsized RGBA — the driver picks the layout; the ES2-safe default */
    RGBA(0x1908),
    /** unsized RGB — the driver picks the layout; ES2-safe */
    RGB(0x1907),

    // Color formats
    /** 8 bits per channel RGBA (the everyday desktop/ES3 color format) */
    RGBA8(0x8058),
    /** 8 bits per channel RGB */
    RGB8(0x8051),
    /** 4 bits per channel RGBA (16-bit total) */
    RGBA4(0x8056),
    /** 5-bit RGB + 1-bit alpha (16-bit total) */
    RGB5_A1(0x8057),
    /** 5-6-5 RGB (16-bit total) */
    RGB565(0x8D62),

    // Alpha/Luminance formats
    /** 8-bit alpha only (legacy/compatibility) */
    ALPHA8(0x803C),
    /** 8-bit luminance (legacy/compatibility) */
    LUMINANCE8(0x8040),
    /** 8-bit luminance + 8-bit alpha (legacy/compatibility) */
    LUMINANCE8_ALPHA8(0x8045),

    // Depth/Stencil formats
    /** 16-bit depth (the ES2-safe depth renderbuffer format) */
    DEPTH_COMPONENT16(0x81A5),
    /** 24-bit depth */
    DEPTH_COMPONENT24(0x81A6),
    /** 32-bit float depth */
    DEPTH_COMPONENT32F(0x8CAC),
    /** 24-bit depth packed with 8-bit stencil */
    DEPTH24_STENCIL8(0x88F0),
    /** 32-bit float depth packed with 8-bit stencil */
    DEPTH32F_STENCIL8(0x8CAD),
    /** 8-bit stencil only */
    STENCIL_INDEX8(0x8D48),

    // Float formats
    /** one 16-bit float channel */
    R16F(0x822D),
    /** two 16-bit float channels */
    RG16F(0x822F),
    /** three 16-bit float channels */
    RGB16F(0x881B),
    /** four 16-bit float channels */
    RGBA16F(0x881A),
    /** one 32-bit float channel */
    R32F(0x822E),
    /** two 32-bit float channels */
    RG32F(0x8230),
    /** three 32-bit float channels */
    RGB32F(0x8815),
    /** four 32-bit float channels */
    RGBA32F(0x8814),

    // Compressed formats
    /** S3TC/DXT1 compressed RGB (desktop; EXT_texture_compression_s3tc) */
    COMPRESSED_RGB_S3TC_DXT1(0x83F0),
    /** S3TC/DXT1 compressed RGBA, 1-bit alpha (desktop extension) */
    COMPRESSED_RGBA_S3TC_DXT1(0x83F1),
    /** S3TC/DXT3 compressed RGBA (desktop extension) */
    COMPRESSED_RGBA_S3TC_DXT3(0x83F2),
    /** S3TC/DXT5 compressed RGBA (desktop extension) */
    COMPRESSED_RGBA_S3TC_DXT5(0x83F3),
    /** ETC2 compressed RGB (ES 3.0 / desktop 4.3 mandatory) */
    COMPRESSED_RGB8_ETC2(0x9274),
    /** ETC2/EAC compressed RGBA (ES 3.0 / desktop 4.3 mandatory) */
    COMPRESSED_RGBA8_ETC2_EAC(0x9278),

    // Integer formats
    /** one signed 8-bit integer channel (integer textures: ES 3.0+/desktop) */
    R8I(0x8231),
    /** two signed 8-bit integer channels */
    RG8I(0x8237),
    /** three signed 8-bit integer channels */
    RGB8I(0x8D8F),
    /** four signed 8-bit integer channels */
    RGBA8I(0x8D8E),
    /** one unsigned 8-bit integer channel */
    R8UI(0x8232),
    /** two unsigned 8-bit integer channels */
    RG8UI(0x8238),
    /** three unsigned 8-bit integer channels */
    RGB8UI(0x8D7D);

    /** The raw GL enum, for handing to {@code glTexImage2D}/{@code glRenderbufferStorage} and friends. */
    final public int value;
    private StorageType(int value) {
        this.value = value;
    }
}
