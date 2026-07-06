package io.github.dualuse.glow.model;


/**
 * Type-safe GL pixel <em>format</em> — the channel layout of client-side pixel data
 * (e.g. {@code RGBA}, {@code RGB}, {@code DEPTH_COMPONENT}). Each constant carries the raw GL enum
 * in {@link #value}. This is the {@code format} argument of {@code glTexImage2D}, as opposed to the
 * sized {@link StorageType} internal format.
 */
public enum PixelType {
    RGBA(0x1908),
    RGB(0x1907),
    ALPHA(0x1906),
    LUMINANCE(0x1909),
    LUMINANCE_ALPHA(0x190A),
    DEPTH_COMPONENT(0x1902),
    DEPTH_STENCIL(0x84F9),
    RED(0x1903),
    RG(0x8227),
    STENCIL_INDEX(0x1901),
    BGR(0x80E0),
    BGRA(0x80E1);

    final public int value;
    PixelType(int value) { this.value = value; }
}
