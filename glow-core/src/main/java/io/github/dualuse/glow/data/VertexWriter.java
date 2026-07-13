package io.github.dualuse.glow.data;


import java.nio.ByteBuffer;

import io.github.dualuse.glow.GLAttrib;

import static io.github.dualuse.glow.GLConstants.*;

/**
 * Fluent recording of typed vertex attribute data — the trait that hides buffer bookkeeping from
 * whoever specifies vertices.
 * <p>
 * The single fundamental operation is {@link #buffer}: "I am about to write {@code count}
 * elements of {@code dim} × {@code type} for attribute {@code loc} — give me the buffer."
 * Everything else ({@code attrib2f}, {@code attrib3fv}, ...) is a typed convenience defaulting to
 * it, mirroring the {@code glVertexAttrib*} naming an OpenGL programmer already knows.
 *
 * @param <T> the concrete writer type, so chained calls keep their full API
 */
public interface VertexWriter<T extends VertexWriter<T>> {
    /** Prepares the writer for {@code count} elements of {@code dim}×{@code type} for {@code loc} and returns the buffer to write into. */
    ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count);

    @SuppressWarnings("unchecked")
    private T self() { return (T) this; }

    private ByteBuffer bufferub(GLAttrib loc, int dim, int count) { return buffer(loc, GL_UNSIGNED_BYTE,YES,dim,count); }
    private ByteBuffer bufferf(GLAttrib loc, int dim, int count) { return buffer(loc,GL_FLOAT,NO,dim,count); }
    private ByteBuffer bufferd(GLAttrib loc, int dim, int count) { return buffer(loc,GL_DOUBLE,NO,dim,count); }
    private ByteBuffer bufferus(GLAttrib loc, int dim, int count) { return buffer(loc,GL_UNSIGNED_SHORT,YES,dim,count); }
    private ByteBuffer bufferui(GLAttrib loc, int dim, int count) { return buffer(loc,GL_UNSIGNED_INT,YES,dim,count); }
    private void bufferfv(GLAttrib loc, int dim, float[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferf(loc,dim,values.length/dim);
        b.asFloatBuffer().put(values); // the view is anchored at the reserved slot — write first,
        b.position(b.position()+values.length*Float.BYTES); // then advance the recording cursor past it
    }

    ///////// FLOATS

    //convenience methods for doubles
    /** Writes one vec4 of floats for {@code loc}. */
    default T attrib4f(GLAttrib loc, double x, double y, double z, double w) { bufferf(loc,4,1).putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat((float)w); return self(); };
    /** Writes one vec3 of floats for {@code loc}. */
    default T attrib3f(GLAttrib loc, double x, double y, double z) { bufferf(loc,3,1).putFloat((float)x).putFloat((float)y).putFloat((float)z); return self(); };
    /** Writes one vec2 of floats for {@code loc}. */
    default T attrib2f(GLAttrib loc, double x, double y) { bufferf(loc,2,1).putFloat((float)x).putFloat((float)y); return self(); };
    /** Writes one float for {@code loc}. */
    default T attrib1f(GLAttrib loc, double x)  { bufferf(loc,1,1).putFloat((float)x); return self(); };

    //single element methods
    /** Writes one vec4 of floats for {@code loc}. */
    default T attrib4f(GLAttrib loc, float x, float y, float z, float w) { bufferf(loc,4,1).putFloat(x).putFloat(y).putFloat(z).putFloat(w); return self(); };
    /** Writes one vec3 of floats for {@code loc}. */
    default T attrib3f(GLAttrib loc, float x, float y, float z) { bufferf(loc,3,1).putFloat(x).putFloat(y).putFloat(z); return self(); };
    /** Writes one vec2 of floats for {@code loc}. */
    default T attrib2f(GLAttrib loc, float x, float y) { bufferf(loc,2,1).putFloat(x).putFloat(y); return self(); };
    /** Writes one float for {@code loc}. */
    default T attrib1f(GLAttrib loc, float x)  { bufferf(loc,1,1).putFloat(x); return self(); };

    //varargs/array elements methods
    /** Bulk-writes vec4s of floats for {@code loc} — {@code v.length/4} vertices in one call. */
    default T attrib4fv(GLAttrib loc, float... v) { bufferfv(loc,4,v); return self(); }
    /** Bulk-writes vec3s of floats for {@code loc} — {@code v.length/3} vertices in one call. */
    default T attrib3fv(GLAttrib loc, float... v) { bufferfv(loc,3,v); return self(); }
    /** Bulk-writes vec2s of floats for {@code loc} — {@code v.length/2} vertices in one call. */
    default T attrib2fv(GLAttrib loc, float... v) { bufferfv(loc,2,v); return self(); }
    /** Bulk-writes single floats for {@code loc} — {@code v.length} vertices in one call. */
    default T attrib1fv(GLAttrib loc, float... v) { bufferfv(loc,1,v); return self(); }

    ///////// DOUBLES (GL_DOUBLE is a desktop-only vertex attribute type — not accepted by ES)

    //single element methods
    /** Writes one vec4 of doubles for {@code loc} (GL_DOUBLE — desktop-only attribute type). */
    default T attrib4d(GLAttrib loc, double x, double y, double z, double w) { bufferd(loc,4,1).putDouble(x).putDouble(y).putDouble(z).putDouble(w); return self(); }
    /** Writes one vec3 of doubles for {@code loc} (GL_DOUBLE — desktop-only attribute type). */
    default T attrib3d(GLAttrib loc, double x, double y, double z) { bufferd(loc,3,1).putDouble(x).putDouble(y).putDouble(z); return self(); }
    /** Writes one vec2 of doubles for {@code loc} (GL_DOUBLE — desktop-only attribute type). */
    default T attrib2d(GLAttrib loc, double x, double y) { bufferd(loc,2,1).putDouble(x).putDouble(y); return self(); }
    /** Writes one double for {@code loc} (GL_DOUBLE — desktop-only attribute type). */
    default T attrib1d(GLAttrib loc, double x) { bufferd(loc,1,1).putDouble(x); return self(); }

    //varargs/array elements methods
    /** Bulk-writes vec4s of doubles for {@code loc} — {@code v.length/4} vertices in one call. */
    default T attrib4dv(GLAttrib loc, double... v) { bufferdv(loc,4,v); return self(); }
    /** Bulk-writes vec3s of doubles for {@code loc} — {@code v.length/3} vertices in one call. */
    default T attrib3dv(GLAttrib loc, double... v) { bufferdv(loc,3,v); return self(); }
    /** Bulk-writes vec2s of doubles for {@code loc} — {@code v.length/2} vertices in one call. */
    default T attrib2dv(GLAttrib loc, double... v) { bufferdv(loc,2,v); return self(); }
    /** Bulk-writes single doubles for {@code loc} — {@code v.length} vertices in one call. */
    default T attrib1dv(GLAttrib loc, double... v) { bufferdv(loc,1,v); return self(); }

    private void bufferdv(GLAttrib loc, int dim, double[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferd(loc,dim,values.length/dim);
        b.asDoubleBuffer().put(values); // the view is anchored at the reserved slot — write first,
        b.position(b.position()+values.length*Double.BYTES); // then advance the recording cursor past it
    }

    ///////// UNSIGNED SHORTS (normalized: 0..65535 maps to [0,1], like the ub family)

    //single element methods
    /** Writes four normalized unsigned shorts ({@code 0..65535} → {@code [0,1]}) for {@code loc}. */
    default T attrib4us(GLAttrib loc, int x, int y, int z, int w) { bufferus(loc,4,1).putShort((short)x).putShort((short)y).putShort((short)z).putShort((short)w); return self(); }
    /** Writes three normalized unsigned shorts ({@code 0..65535} → {@code [0,1]}) for {@code loc}. */
    default T attrib3us(GLAttrib loc, int x, int y, int z) { bufferus(loc,3,1).putShort((short)x).putShort((short)y).putShort((short)z); return self(); }
    /** Writes two normalized unsigned shorts ({@code 0..65535} → {@code [0,1]}) for {@code loc}. */
    default T attrib2us(GLAttrib loc, int x, int y) { bufferus(loc,2,1).putShort((short)x).putShort((short)y); return self(); }
    /** Writes one normalized unsigned short ({@code 0..65535} → {@code [0,1]}) for {@code loc}. */
    default T attrib1us(GLAttrib loc, int x) { bufferus(loc,1,1).putShort((short)x); return self(); }

    //varargs/array elements methods
    /** Bulk-writes vec4s of normalized unsigned shorts for {@code loc} — {@code v.length/4} vertices. */
    default T attrib4usv(GLAttrib loc, short... v) { bufferusv(loc,4,v); return self(); }
    /** Bulk-writes vec3s of normalized unsigned shorts for {@code loc} — {@code v.length/3} vertices. */
    default T attrib3usv(GLAttrib loc, short... v) { bufferusv(loc,3,v); return self(); }
    /** Bulk-writes vec2s of normalized unsigned shorts for {@code loc} — {@code v.length/2} vertices. */
    default T attrib2usv(GLAttrib loc, short... v) { bufferusv(loc,2,v); return self(); }
    /** Bulk-writes single normalized unsigned shorts for {@code loc} — {@code v.length} vertices. */
    default T attrib1usv(GLAttrib loc, short... v) { bufferusv(loc,1,v); return self(); }

    private void bufferusv(GLAttrib loc, int dim, short[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferus(loc,dim,values.length/dim);
        b.asShortBuffer().put(values);
        b.position(b.position()+values.length*Short.BYTES);
    }

    ///////// UNSIGNED INTS (normalized, like ub/us; an ES context needs 3.0+ for integer attribute types)

    //single element methods
    /** Writes four normalized unsigned ints for {@code loc} (integer attribute types: ES 3.0+/desktop). */
    default T attrib4ui(GLAttrib loc, int x, int y, int z, int w) { bufferui(loc,4,1).putInt(x).putInt(y).putInt(z).putInt(w); return self(); }
    /** Writes three normalized unsigned ints for {@code loc} (integer attribute types: ES 3.0+/desktop). */
    default T attrib3ui(GLAttrib loc, int x, int y, int z) { bufferui(loc,3,1).putInt(x).putInt(y).putInt(z); return self(); }
    /** Writes two normalized unsigned ints for {@code loc} (integer attribute types: ES 3.0+/desktop). */
    default T attrib2ui(GLAttrib loc, int x, int y) { bufferui(loc,2,1).putInt(x).putInt(y); return self(); }
    /** Writes one normalized unsigned int for {@code loc} (integer attribute types: ES 3.0+/desktop). */
    default T attrib1ui(GLAttrib loc, int x) { bufferui(loc,1,1).putInt(x); return self(); }

    //varargs/array elements methods
    /** Bulk-writes vec4s of normalized unsigned ints for {@code loc} — {@code v.length/4} vertices. */
    default T attrib4uiv(GLAttrib loc, int... v) { bufferuiv(loc,4,v); return self(); }
    /** Bulk-writes vec3s of normalized unsigned ints for {@code loc} — {@code v.length/3} vertices. */
    default T attrib3uiv(GLAttrib loc, int... v) { bufferuiv(loc,3,v); return self(); }
    /** Bulk-writes vec2s of normalized unsigned ints for {@code loc} — {@code v.length/2} vertices. */
    default T attrib2uiv(GLAttrib loc, int... v) { bufferuiv(loc,2,v); return self(); }
    /** Bulk-writes single normalized unsigned ints for {@code loc} — {@code v.length} vertices. */
    default T attrib1uiv(GLAttrib loc, int... v) { bufferuiv(loc,1,v); return self(); }

    private void bufferuiv(GLAttrib loc, int dim, int[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferui(loc,dim,values.length/dim);
        b.asIntBuffer().put(values);
        b.position(b.position()+values.length*Integer.BYTES);
    }

    ///////// UNSIGNED BYTES
    //single element methods
    /** Writes four normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code loc} — the classic RGBA color write. */
    default T attrib4ub(GLAttrib loc, int x, int y, int z, int w) { bufferub(loc,4,1).put((byte)x).put((byte)y).put((byte)z).put((byte)w); return self(); }
    /** Writes three normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code loc}. */
    default T attrib3ub(GLAttrib loc, int x, int y, int z) { bufferub(loc,3,1).put((byte)x).put((byte)y).put((byte)z); return self(); }
    /** Writes two normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code loc}. */
    default T attrib2ub(GLAttrib loc, int x, int y) { bufferub(loc,2,1).put((byte)x).put((byte)y); return self(); }
    /** Writes one normalized unsigned byte ({@code 0..255} → {@code [0,1]}) for {@code loc}. */
    default T attrib1ub(GLAttrib loc, int x) { bufferub(loc,1,1).put((byte)x); return self(); }

    //varargs/array elements methods
    /** Bulk-writes vec4s of normalized unsigned bytes for {@code loc} — {@code v.length/4} vertices. */
    default T attrib4ubv(GLAttrib loc, byte... v) { bufferub(loc,4,v.length/4).put(v); return self(); }
    /** Bulk-writes vec3s of normalized unsigned bytes for {@code loc} — {@code v.length/3} vertices. */
    default T attrib3ubv(GLAttrib loc, byte... v) { bufferub(loc,3,v.length/3).put(v); return self(); }
    /** Bulk-writes vec2s of normalized unsigned bytes for {@code loc} — {@code v.length/2} vertices. */
    default T attrib2ubv(GLAttrib loc, byte... v) { bufferub(loc,2,v.length/2).put(v); return self(); }
    /** Bulk-writes single normalized unsigned bytes for {@code loc} — {@code v.length} vertices. */
    default T attrib1ubv(GLAttrib loc, byte... v) { bufferub(loc,1,v.length).put(v); return self(); }

    /** Readable literals for the {@code normalized} flag in {@link #buffer} calls. */
    final static boolean NO = false, YES = true;
}
