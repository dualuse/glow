package io.github.dualuse.glow.data;

import static android.opengl.GLES32.GL_FLOAT;
import static android.opengl.GLES32.GL_UNSIGNED_BYTE;

import java.io.Closeable;
import java.nio.ByteBuffer;

import io.github.dualuse.glow.GLAttrib;

// VertexDataWriter trait to encapsulate-away inner organs of VertexData from external accessors
public abstract class VertexWriter implements Closeable {
    public abstract ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int len);
    protected abstract VertexData apply(int bytes);
    protected VertexData apply() { return apply(0); }

    private ByteBuffer floats(GLAttrib loc, int dim, int len) { return buffer(loc,GL_FLOAT,NO,dim,len); }
    private ByteBuffer ubytes(GLAttrib loc, int dim, int len) { return buffer(loc,GL_UNSIGNED_BYTE,YES,dim,len); }

    // ... add more typed attrib specifying functions here
    // see https://www.khronos.org/registry/OpenGL-Refpages/gl4/html/glVertexAttrib.xhtml
    
    public VertexData attrib4f(GLAttrib loc, float x, float y, float z, float w) { floats(loc,4,1).putFloat(x).putFloat(y).putFloat(z).putFloat(w); return apply(); };
    public VertexData attrib3f(GLAttrib loc, float x, float y, float z) { floats(loc,3,1).putFloat(x).putFloat(y).putFloat(z); return apply(); };
    public VertexData attrib2f(GLAttrib loc, float x, float y) { floats(loc,2,1).putFloat(x).putFloat(y); return apply(); };
    public VertexData attrib1f(GLAttrib loc, float x)  { floats(loc,1,1).putFloat(x); return apply(); };

    public VertexData attrib4fv(GLAttrib loc, float... v) { floats(loc,4,v.length/4).asFloatBuffer().put(v); return apply(v.length*Float.BYTES); }
    public VertexData attrib3fv(GLAttrib loc, float... v) { floats(loc,3,v.length/3).asFloatBuffer().put(v); return apply(v.length*Float.BYTES); }
    public VertexData attrib2fv(GLAttrib loc, float... v) { floats(loc,2,v.length/2).asFloatBuffer().put(v); return apply(v.length*Float.BYTES); }
    public VertexData attrib1fv(GLAttrib loc, float... v) { floats(loc,1,v.length).asFloatBuffer().put(v); return apply(v.length*Float.BYTES); }


    public VertexData attrib4ub(GLAttrib loc, int x, int y, int z, int w) { ubytes(loc,4,1).put((byte)x).put((byte)y).put((byte)z).put((byte)w); return apply(); }
    public VertexData attrib3ub(GLAttrib loc, int x, int y, int z) { ubytes(loc,3,1).put((byte)x).put((byte)y).put((byte)z); return apply(); }
    public VertexData attrib2ub(GLAttrib loc, int x, int y) { ubytes(loc,2,1).put((byte)x).put((byte)y); return apply(); }
    public VertexData attrib1ub(GLAttrib loc, int x) { ubytes(loc,1,1).put((byte)x); return apply(); }

    public VertexData attrib4ubv(GLAttrib loc, byte... v) { ubytes(loc,4,v.length/4).put(v); return apply(); }
    public VertexData attrib3ubv(GLAttrib loc, byte... v) { ubytes(loc,3,v.length/3).put(v); return apply(); }
    public VertexData attrib2ubv(GLAttrib loc, byte... v) { ubytes(loc,2,v.length/2).put(v); return apply(); }
    public VertexData attrib1ubv(GLAttrib loc, byte... v) { ubytes(loc,1,v.length).put(v); return apply(); }


    final static boolean NO = false, YES = true;
}
