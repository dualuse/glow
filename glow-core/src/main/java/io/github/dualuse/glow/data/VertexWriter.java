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
    private void bufferfv(GLAttrib loc, int dim, float[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferf(loc,dim,values.length/dim);
        b.asFloatBuffer().put(values); // the view is anchored at the reserved slot — write first,
        b.position(b.position()+values.length*Float.BYTES); // then advance the recording cursor past it
    }

    // todo add more typed attrib specifying functions here, see https://www.khronos.org/registry/OpenGL-Refpages/gl4/html/glVertexAttrib.xhtml
    ///////// FLOATS

    //convenience methods for doubles
    default T attrib4f(GLAttrib loc, double x, double y, double z, double w) { bufferf(loc,4,1).putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat((float)w); return self(); };
    default T attrib3f(GLAttrib loc, double x, double y, double z) { bufferf(loc,3,1).putFloat((float)x).putFloat((float)y).putFloat((float)z); return self(); };
    default T attrib2f(GLAttrib loc, double x, double y) { bufferf(loc,2,1).putFloat((float)x).putFloat((float)y); return self(); };
    default T attrib1f(GLAttrib loc, double x)  { bufferf(loc,1,1).putFloat((float)x); return self(); };

    //single element methods
    default T attrib4f(GLAttrib loc, float x, float y, float z, float w) { bufferf(loc,4,1).putFloat(x).putFloat(y).putFloat(z).putFloat(w); return self(); };
    default T attrib3f(GLAttrib loc, float x, float y, float z) { bufferf(loc,3,1).putFloat(x).putFloat(y).putFloat(z); return self(); };
    default T attrib2f(GLAttrib loc, float x, float y) { bufferf(loc,2,1).putFloat(x).putFloat(y); return self(); };
    default T attrib1f(GLAttrib loc, float x)  { bufferf(loc,1,1).putFloat(x); return self(); };

    //varargs/array elements methods
    default T attrib4fv(GLAttrib loc, float... v) { bufferfv(loc,4,v); return self(); }
    default T attrib3fv(GLAttrib loc, float... v) { bufferfv(loc,3,v); return self(); }
    default T attrib2fv(GLAttrib loc, float... v) { bufferfv(loc,2,v); return self(); }
    default T attrib1fv(GLAttrib loc, float... v) { bufferfv(loc,1,v); return self(); }

    ///////// UNSIGNED BYTES
    //single element methods
    default T attrib4ub(GLAttrib loc, int x, int y, int z, int w) { bufferub(loc,4,1).put((byte)x).put((byte)y).put((byte)z).put((byte)w); return self(); }
    default T attrib3ub(GLAttrib loc, int x, int y, int z) { bufferub(loc,3,1).put((byte)x).put((byte)y).put((byte)z); return self(); }
    default T attrib2ub(GLAttrib loc, int x, int y) { bufferub(loc,2,1).put((byte)x).put((byte)y); return self(); }
    default T attrib1ub(GLAttrib loc, int x) { bufferub(loc,1,1).put((byte)x); return self(); }

    //varargs/array elements methods
    default T attrib4ubv(GLAttrib loc, byte... v) { bufferub(loc,4,v.length/4).put(v); return self(); }
    default T attrib3ubv(GLAttrib loc, byte... v) { bufferub(loc,3,v.length/3).put(v); return self(); }
    default T attrib2ubv(GLAttrib loc, byte... v) { bufferub(loc,2,v.length/2).put(v); return self(); }
    default T attrib1ubv(GLAttrib loc, byte... v) { bufferub(loc,1,v.length).put(v); return self(); }

    final static boolean NO = false, YES = true;
}