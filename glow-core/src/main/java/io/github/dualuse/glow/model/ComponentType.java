package io.github.dualuse.glow.model;


/**
 * Type-safe GL component <em>type</em> — the per-component data type of client-side pixel data
 * (e.g. {@code UNSIGNED_BYTE}, {@code FLOAT}, {@code UNSIGNED_SHORT_565}). Each constant carries the
 * raw GL enum in {@link #value}. This is the {@code type} argument of {@code glTexImage2D}.
 */
public enum ComponentType {
    BYTE(0x1400),
    FLOAT(0x1406),
    HALF_FLOAT(0x140B),
    INT(0x1404),
    SHORT(0x1402),
    UNSIGNED_BYTE(0x1401),
    UNSIGNED_INT(0x1405),
    UNSIGNED_SHORT(0x1403),
    UNSIGNED_SHORT_565(0x8363),
    UNSIGNED_INT_8_8_8_8_REV(0x8367),
    UNSIGNED_INT_24_8(0x84FA);

    final public int value;
    
    ComponentType(int value) { this.value = value; }
}
