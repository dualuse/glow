package io.github.dualuse.glow.data;


import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import io.github.dualuse.glow.GLAttrib;
import io.github.dualuse.glow.GLConstants;

import static io.github.dualuse.glow.GLConstants.*;
import static io.github.dualuse.glow.GLConstants.GL_FLOAT;

// VertexWriter trait to encapsulate-away vertex data specification from external accessors
public interface VertexWriter {
    public ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count);

    private ByteBuffer bufferub(GLAttrib loc, int dim, int count) { return buffer(loc, GL_UNSIGNED_BYTE,YES,dim,count); }
    private ByteBuffer bufferf(GLAttrib loc, int dim, int count) { return buffer(loc,GL_FLOAT,NO,dim,count); }
    private void bufferfv(GLAttrib loc, int dim, float[] values) {
        assert values.length % dim == 0;
        ByteBuffer b = bufferf(loc,dim,values.length/dim);
        b.position(b.position()+values.length*Float.BYTES);
        b.asFloatBuffer().put(values);
    }

    // todo add more typed attrib specifying functions here, see https://www.khronos.org/registry/OpenGL-Refpages/gl4/html/glVertexAttrib.xhtml
    ///////// FLOATS

    //convenience methods for doubles
    default VertexWriter attrib4f(GLAttrib loc, double x, double y, double z, double w) { bufferf(loc,4,1).putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat((float)w); return this; };
    default VertexWriter attrib3f(GLAttrib loc, double x, double y, double z) { bufferf(loc,3,1).putFloat((float)x).putFloat((float)y).putFloat((float)z); return this; };
    default VertexWriter attrib2f(GLAttrib loc, double x, double y) { bufferf(loc,2,1).putFloat((float)x).putFloat((float)y); return this; };
    default VertexWriter attrib1f(GLAttrib loc, double x)  { bufferf(loc,1,1).putFloat((float)x); return this; };

    //single element methods
    default VertexWriter attrib4f(GLAttrib loc, float x, float y, float z, float w) { bufferf(loc,4,1).putFloat(x).putFloat(y).putFloat(z).putFloat(w); return this; };
    default VertexWriter attrib3f(GLAttrib loc, float x, float y, float z) { bufferf(loc,3,1).putFloat(x).putFloat(y).putFloat(z); return this; };
    default VertexWriter attrib2f(GLAttrib loc, float x, float y) { bufferf(loc,2,1).putFloat(x).putFloat(y); return this; };
    default VertexWriter attrib1f(GLAttrib loc, float x)  { bufferf(loc,1,1).putFloat(x); return this; };

    //varargs/array elements methods
    default VertexWriter attrib4fv(GLAttrib loc, float... v) { bufferfv(loc,4,v); return this; }
    default VertexWriter attrib3fv(GLAttrib loc, float... v) { bufferfv(loc,3,v); return this; }
    default VertexWriter attrib2fv(GLAttrib loc, float... v) { bufferfv(loc,2,v); return this; }
    default VertexWriter attrib1fv(GLAttrib loc, float... v) { bufferfv(loc,1,v); return this; }

    ///////// UNSIGNED BYTES
    //single element methods
    default VertexWriter attrib4ub(GLAttrib loc, int x, int y, int z, int w) { bufferub(loc,4,1).put((byte)x).put((byte)y).put((byte)z).put((byte)w); return this; }
    default VertexWriter attrib3ub(GLAttrib loc, int x, int y, int z) { bufferub(loc,3,1).put((byte)x).put((byte)y).put((byte)z); return this; }
    default VertexWriter attrib2ub(GLAttrib loc, int x, int y) { bufferub(loc,2,1).put((byte)x).put((byte)y); return this; }
    default VertexWriter attrib1ub(GLAttrib loc, int x) { bufferub(loc,1,1).put((byte)x); return this; }

    //varargs/array elements methods
    default VertexWriter attrib4ubv(GLAttrib loc, byte... v) { bufferub(loc,4,v.length/4).put(v); return this; }
    default VertexWriter attrib3ubv(GLAttrib loc, byte... v) { bufferub(loc,3,v.length/3).put(v); return this; }
    default VertexWriter attrib2ubv(GLAttrib loc, byte... v) { bufferub(loc,2,v.length/2).put(v); return this; }
    default VertexWriter attrib1ubv(GLAttrib loc, byte... v) { bufferub(loc,1,v.length).put(v); return this; }

    final static boolean NO = false, YES = true;
}
