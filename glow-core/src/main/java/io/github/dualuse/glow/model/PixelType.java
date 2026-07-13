package io.github.dualuse.glow.model;


/**
 * Type-safe GL pixel <em>format</em> — the channel layout of client-side pixel data
 * (e.g. {@code RGBA}, {@code RGB}, {@code DEPTH_COMPONENT}). Each constant carries the raw GL enum
 * in {@link #value}. This is the {@code format} argument of {@code glTexImage2D}, as opposed to the
 * sized {@link StorageType} internal format.
 */
public enum PixelType {
    /** four channels, red-green-blue-alpha order */
    RGBA(0x1908),
    /** three channels, red-green-blue order */
    RGB(0x1907),
    /** alpha only (ES / desktop compatibility) */
    ALPHA(0x1906),
    /** single channel replicated to RGB (ES / desktop compatibility) */
    LUMINANCE(0x1909),
    /** luminance + alpha (ES / desktop compatibility) */
    LUMINANCE_ALPHA(0x190A),
    /** depth values */
    DEPTH_COMPONENT(0x1902),
    /** packed depth + stencil values */
    DEPTH_STENCIL(0x84F9),
    /** one channel (ES 3.0+ / desktop) */
    RED(0x1903),
    /** two channels (ES 3.0+ / desktop) */
    RG(0x8227),
    /** stencil values (desktop) */
    STENCIL_INDEX(0x1901),
    /** three channels, blue-green-red order (desktop) */
    BGR(0x80E0),
    /** four channels, blue-green-red-alpha order (desktop; matches int-ARGB on little-endian) */
    BGRA(0x80E1);

    /** The raw GL enum, for handing to {@code glTexImage2D}/{@code glReadPixels} and friends. */
    final public int value;
    PixelType(int value) { this.value = value; }
}
