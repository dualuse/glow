package io.github.dualuse.glow;

import io.github.dualuse.glow.data.PrimitiveWriter;

import java.nio.ByteBuffer;

/**
 * The writer handed out by {@link GLPrimitives#begin(int)} — the inside of a
 * {@code begin()}/{@code end()} scope. It speaks both vocabularies: the classic fixed-function
 * words ({@code vertex3f}, {@code color3f}, {@code texCoord2f}, {@code normal3f} — via the role
 * mappings configured on the {@link GLPrimitives}) and the generic {@code attrib*} calls, all
 * delegating into the primitives' backing store. {@link #end()} draws the painting and returns
 * the {@link GLPrimitives}, which is where the next {@code begin()} lives — the types themselves
 * rule out beginning twice or writing outside a scope.
 * <p>
 * One instance exists per {@link GLPrimitives}, pre-allocated and reused by every {@code begin()};
 * a reference retained from a past scope throws until the next {@code begin()} revalidates it.
 */
public class PrimitivePainter implements PrimitiveWriter<PrimitivePainter> {
    private final GLPrimitives primitives;

    PrimitivePainter(GLPrimitives primitives) {
        this.primitives = primitives;
    }

    /** Forwards the recording into the primitives' backing store — only inside a {@code begin()..end()} scope. */
    @Override
    public ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count) {
        if (!primitives.painting())
            throw new IllegalStateException("no painting in progress — begin(mode) first");

        return primitives.store.buffer(loc, type, normalized, dim, count);
    }

    @Override public GLAttrib position() { return mapped(primitives.position, "position (vertex*)"); }
    @Override public GLAttrib color() { return mapped(primitives.color, "color"); }
    @Override public GLAttrib texCoord() { return mapped(primitives.texCoord, "texCoord"); }
    @Override public GLAttrib normal() { return mapped(primitives.normal, "normal"); }

    private static GLAttrib mapped(GLAttrib attrib, String role) {
        if (attrib == null)
            throw new IllegalStateException("no attribute mapped for the " + role
                    + " role — configure it on the GLPrimitives (e.g. .position(attrib))");
        return attrib;
    }

    /** The glEnd: closes the scope and <b>draws the painting now</b>, returning the {@link GLPrimitives}. */
    public GLPrimitives end() {
        return primitives.endPainting();
    }
}
