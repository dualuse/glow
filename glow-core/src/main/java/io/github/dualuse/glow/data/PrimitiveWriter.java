package io.github.dualuse.glow.data;

import io.github.dualuse.glow.GLAttrib;

/**
 * The fixed-function-flavored vertex vocabulary on top of {@link VertexWriter}: {@code vertex*},
 * {@code color*}, {@code texCoord*}, {@code normal*} — the words {@code glBegin}-era OpenGL
 * taught everyone. Each is plain sugar delegating to the generic {@code attrib*} calls through
 * the classic-role attribute mappings the implementor supplies ({@link #position()},
 * {@link #color()}, {@link #texCoord()}, {@link #normal()}); an unmapped role throws there,
 * loudly, at the write.
 *
 * @param <T> the concrete writer type, so chained calls keep their full API
 */
public interface PrimitiveWriter<T extends PrimitiveWriter<T>> extends VertexWriter<T> {

    /** @return the attribute mapped to the classic {@code glVertex*} role */
    GLAttrib position();
    /** @return the attribute mapped to the classic {@code glColor*} role */
    GLAttrib color();
    /** @return the attribute mapped to the classic {@code glTexCoord*} role */
    GLAttrib texCoord();
    /** @return the attribute mapped to the classic {@code glNormal*} role */
    GLAttrib normal();

    ///////// the old vocabulary, mapped onto modern attributes

    default T vertex2f(double x, double y) { return attrib2f(position(), x, y); }
    /** Writes a vertex position (xyz) — the fixed-function {@code glVertex3f} vocabulary. */
    default T vertex3f(double x, double y, double z) { return attrib3f(position(), x, y, z); }
    /** Writes a vertex position (xyzw). */
    default T vertex4f(double x, double y, double z, double w) { return attrib4f(position(), x, y, z, w); }

    /** Writes an RGB color for the current vertex. */
    default T color3f(double r, double g, double b) { return attrib3f(color(), r, g, b); }
    /** Writes an RGBA color for the current vertex. */
    default T color4f(double r, double g, double b, double a) { return attrib4f(color(), r, g, b, a); }

    /** Writes a texture coordinate for the current vertex. */
    default T texCoord2f(double u, double v) { return attrib2f(texCoord(), u, v); }

    /** Writes a normal for the current vertex. */
    default T normal3f(double x, double y, double z) { return attrib3f(normal(), x, y, z); }
}
