package io.github.dualuse.glow.data;

import static android.opengl.GLES20.GL_UNSIGNED_BYTE;
import static android.opengl.GLES20.glDisableVertexAttribArray;
import static android.opengl.GLES20.glDrawArrays;
import static android.opengl.GLES20.glEnableVertexAttribArray;
import static android.opengl.GLES20.glVertexAttribPointer;
import static android.opengl.GLES32.GL_BYTE;
import static android.opengl.GLES32.GL_FLOAT;
import static android.opengl.GLES32.GL_INT;
import static android.opengl.GLES32.GL_SHORT;
import static android.opengl.GLES32.GL_UNSIGNED_INT;
import static android.opengl.GLES32.GL_UNSIGNED_SHORT;
import static java.nio.ByteBuffer.allocateDirect;
import static java.nio.ByteOrder.nativeOrder;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

import io.github.dualuse.glow.GLAttrib;

/**
 * Helper class that handles writes to internally managed ByteBuffer conveniently
 *
 * OpenGL ES-based rendering uses raw vertex data written to native memory along with
 * memory layout information according to shader program-dependent vertex attribute locations.
 * <p/>
 * This tedious and requires a lot of boiler plate code.<br/>
 * This interleaved vertex data buffer ...
 * <pre>
 * +----+----+----+----+----+----+----+----+----+----+----
 * | x0 | y0 | z0 | u0 | v0 | x1 | y1 | z1 | u1 | v1 | ...
 * +----+----+----+----+----+----+----+----+----+----+----
 *</pre>
 * ... corresponds to the following vertex buffer and attrib layout configuration:
 *
 * <code>
 *   ByteBuffer buffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
 *   buffer.putFloat(x0).putFloat(y0).putFloat(z0).putFloat(u0).putFloat(u1). ...
 *   //...
 *   glVertexAttribPointer(positionLoc, 3, GL_FLOAT, false, (3+2)*4, buffer.position(0*4));
 *   glVertexAttribPointer(texCoordLoc, 2, GL_FLOAT, false, (3+2)*4, buffer.position(3*4));
 *   glDrawArray(GL_TRIANGLES,0,n);
 * </code>
 *
 * Instead VertexArray accepts typed vertex attribute data and internally records all
 * vertex data in one automatically reallocated ByteBuffer, as well as all type and layout
 * information needed to directly call glDrawArray: <br/>
 *
 * <code>
 *   VertexData a = new VertexData(GL_TRIANGLES)
 *       .attrib3f(positionLoc, x0, y0, z0).attrib2f(texCoordLoc, u0, v0)...
 *       .attrib3f(positionLoc, x1, y1, z1).attrib2f(texCoordLoc, v1, v1)...
 *   //...
 *   a.drawArrays();
 * </code>
 *
 **/
public class VertexData extends VertexWriter {
    static final int MAX_ATTRIBS = 32, GROWTH_FACTOR = 2, INITIAL = 16*4, INVALID_MODE = -1;
    static ByteBuffer malloc(int size) { return allocateDirect(size).order(nativeOrder()); }
    static<T> T[] fill(T[] t, Supplier<T> s) { for (int i = 0; i<t.length; i++) t[i]=s.get(); return t; }

    ////////////////////////////////////////////////////////////////////////////////////////////////

    public VertexData() { this.mode = INVALID_MODE; } //TODO also allow VertexData without initialized mode
    public VertexData(int mode) { this.mode = mode; } //TODO also allow VertexData without initialized mode

    /*******/
    private ByteBuffer buffer = malloc(INITIAL); // the ByteBuffer written to
    private AttribLayout[] attributes = fill(new AttribLayout[MAX_ATTRIBS], AttribLayout::new);
    private static class AttribLayout { GLAttrib attribute; int last, stride, count, dim, type; boolean norm; }
    /*******/

    private int mode;

    /** Prepares the VertexData to write a specified attribute type to it and returns the buffer to write to*/
    public ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count) {
        // re-allocate if necessary
        final int size = dim * sizeOf(type), position = buffer.position(), required = position + size * count;
        if (buffer.capacity() < required) // if capacity is not enough -> reallocate
            buffer = malloc(required * GROWTH_FACTOR).put((ByteBuffer) buffer.flip());

        //lookup the attribute memory layout for the provided attrib loc
        int index = 0;
        for (index=0; attributes[index].attribute != loc; index++)
            if (attributes[index].attribute == null) //if reaching uninitialized
                attributes[index--].attribute = loc; //initiatlize it and make sure the loop condition finds it

        //memorize attribute memory layout
        final AttribLayout layout = attributes[index];

        layout.stride = count>1?size:layout.count==0?0:position-layout.last; //stride = current and previous buffer access position

        layout.norm = normalized;
        layout.type = type;
        layout.dim = dim;
        layout.count += count;

        layout.last = position+size*(count-1); //the starting position of this attrib's most recent buffer access

        //XXX repeated accesses to the same attrib should never happen: attribXYv writes multiple vertices in one call
        //swap attribute to start of list = less for-loop lookup in case of repeated access
        //attributes[index] = attributes[0];
        //attributes[0] = layout;

        return buffer;
    }

    /** apply a specified amount of data present in the buffer to be VertexData */
    protected VertexData apply(int bytes) {
        buffer.position(buffer.position()+bytes );
        return this;
    }

    /** clears the contents and starts a new vertex data recording with a specified primitive mode in mind */
    public VertexData begin(int mode) { return reset(mode); }
    public VertexData begin() { return reset(mode); }

    /** ends a vertex data recording and immediately issues a draw call if a primitive mode has been configured */
    public void end() { close(); if (mode>=0) drawArrays(mode,0,count()); }

    public void close() { }

    /** clears the VertexData's underlying ByteBuffer as well as all attribute layout information */
    public VertexData reset() { return reset(mode); };
    public VertexData reset(int mode) {
        buffer.clear();
        this.mode = mode;
        for (AttribLayout a: attributes) // revert all to initial values, loc = -1
            a.attribute = (a.last = a.stride = a.count = a.dim = a.type = 0)==0?null:null;

        return this;
    }

    /** returns the largest number of recorded vertices for which full attribute data has been specified */
    public int count() {
        int count = attributes[0].count;
        for (int i = 1; attributes[i].attribute != null; i++)
            count = count<attributes[i].count?count:attributes[i].count;

        return count;
    }




    //////////////////// DRAWING ///////////////////////////////////////////////////////////////////


    public VertexData drawArrays() { return drawArrays(mode,0,count()); }
    public VertexData drawArrays(int mode) { return drawArrays(this.mode=mode,0,count()); }


    /** Invokes glDrawArrays using the ByteBuffer's data and the stored vertex attribute layout */
    public VertexData drawArrays(int mode, int first, int count) {
        if (count>count()) throw new ArrayIndexOutOfBoundsException(count);

        int last = buffer.position();
        for (AttribLayout a : attributes)
            if (a.attribute != null) {
                glEnableVertexAttribArray(a.attribute.location);
                glVertexAttribPointer(a.attribute.location, a.dim, a.type, a.norm, a.stride,
                        buffer.position(a.last -(a.count-1)*a.stride));
            }

        glDrawArrays(mode, first, count);

        for (AttribLayout a : attributes)
            if (a.attribute != null)
                glDisableVertexAttribArray(a.attribute.location);

        buffer.position(last);
        return this;
    }




    //////////////////// HELPER METHODS ////////////////////////////////////////////////////////////


    public String toString() {
        StringBuilder sb = new StringBuilder("VertexData{");

        for (int i = 0; attributes[i].attribute !=null; i++) {
            AttribLayout layout = attributes[i];
            int offset = layout.last - (layout.count-1) * layout.stride;

            sb.append(i==0?"":",").append("\"").append(layout.attribute.name).append("\":");
            sb.append("{")
                    .append("type:").append(layout.type).append(layout.dim).append(",")
                    .append("offset:").append(offset).append(",")
                    .append("stride:").append(layout.stride).append(",")

                    .append("data:[");
            for (int j=0,n=layout.count;j<n;j++) {
                sb.append(j==0?"":",").append("[");
                for (int k=0,m=layout.dim;k<m;k++) {
                    int position = offset+layout.stride *j+sizeOf(layout.type)*k ;
                    sb.append(k==0?"":",").append( decode(layout.type,buffer,position));
                }
                sb.append("]");
            }

            sb.append("]");
            sb.append("}");
        }

        return sb.append("}").toString();
    }


    private static Number decode(int type, ByteBuffer data, int position) {
        switch (type) {
            case GL_BYTE: return data.get(position);
            case GL_SHORT: return data.getShort(position);
            case GL_INT: return data.getInt(position);
            case GL_FLOAT: return data.getFloat(position);

            case GL_UNSIGNED_BYTE: return data.get(position)&0xFF;
            case GL_UNSIGNED_SHORT: return data.getShort(position)&0xFFFF;
            default: return null;
        }
    }

    private static int sizeOf(int type) {
        switch(type) {
            case GL_UNSIGNED_BYTE:
            case GL_BYTE: return 1;

            case GL_UNSIGNED_SHORT:
            case GL_SHORT: return 2;

            case GL_FLOAT:
            case GL_UNSIGNED_INT:
            case GL_INT: return 4;

            default: return 0;
        }
    };



}
