package io.github.dualuse.glow.model;


/**
 * Type-safe GL component <em>type</em> — the per-component data type of client-side pixel data
 * (e.g. {@code UNSIGNED_BYTE}, {@code FLOAT}, {@code UNSIGNED_SHORT_565}). Each constant carries the
 * raw GL enum in {@link #value}. This is the {@code type} argument of {@code glTexImage2D}.
 */
public enum ComponentType {
    /** signed 8-bit components */
    BYTE(0x1400),
    /** 32-bit float components */
    FLOAT(0x1406),
    /** 16-bit float components (ES 3.0+/desktop token) */
    HALF_FLOAT(0x140B),
    /** signed 32-bit components */
    INT(0x1404),
    /** signed 16-bit components */
    SHORT(0x1402),
    /** unsigned 8-bit components — the everyday texture upload type */
    UNSIGNED_BYTE(0x1401),
    /** unsigned 32-bit components */
    UNSIGNED_INT(0x1405),
    /** unsigned 16-bit components */
    UNSIGNED_SHORT(0x1403),
    /** one 16-bit value packing a 5-6-5 RGB texel */
    UNSIGNED_SHORT_565(0x8363),
    /** one 32-bit value packing four 8-bit components, reversed (desktop) */
    UNSIGNED_INT_8_8_8_8_REV(0x8367),
    /** one 32-bit value packing 24-bit depth + 8-bit stencil */
    UNSIGNED_INT_24_8(0x84FA);

    /** The raw GL enum, for handing to {@code glTexImage2D} and friends. */
    final public int value;

    ComponentType(int value) { this.value = value; }
}
