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
    RGBA(0x1908),
    RGB(0x1907),

    // Color formats
    RGBA8(0x8058),
    RGB8(0x8051),
    RGBA4(0x8056),
    RGB5_A1(0x8057),
    RGB565(0x8D62),

    // Alpha/Luminance formats
    ALPHA8(0x803C),
    LUMINANCE8(0x8040),
    LUMINANCE8_ALPHA8(0x8045),

    // Depth/Stencil formats
    DEPTH_COMPONENT16(0x81A5),
    DEPTH_COMPONENT24(0x81A6),
    DEPTH_COMPONENT32F(0x8CAC),
    DEPTH24_STENCIL8(0x88F0),
    DEPTH32F_STENCIL8(0x8CAD),
    STENCIL_INDEX8(0x8D48),

    // Float formats
    R16F(0x822D),
    RG16F(0x822F),
    RGB16F(0x881B),
    RGBA16F(0x881A),
    R32F(0x822E),
    RG32F(0x8230),
    RGB32F(0x8815),
    RGBA32F(0x8814),

    // Compressed formats
    COMPRESSED_RGB_S3TC_DXT1(0x83F0),
    COMPRESSED_RGBA_S3TC_DXT1(0x83F1),
    COMPRESSED_RGBA_S3TC_DXT3(0x83F2),
    COMPRESSED_RGBA_S3TC_DXT5(0x83F3),
    COMPRESSED_RGB8_ETC2(0x9274),
    COMPRESSED_RGBA8_ETC2_EAC(0x9278),

    // Integer formats
    R8I(0x8231),
    RG8I(0x8237),
    RGB8I(0x8D8F),
    RGBA8I(0x8D8E),
    R8UI(0x8232),
    RG8UI(0x8238),
    RGB8UI(0x8D7D);

    final public int value;
    private StorageType(int value) {
        this.value = value;
    }
}
