package io.github.dualuse.glow;

import io.github.dualuse.glow.data.VertexSource;
import io.github.dualuse.glow.data.VertexWriter;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;
import static java.nio.ByteBuffer.allocateDirect;
import static java.nio.ByteOrder.nativeOrder;

/**
 * The fluent vertex recorder: typed attribute writes into one internally managed, interleaved
 * native buffer, with the memory layout (stride/offset/type per attribute) <b>inferred from the
 * write calls themselves</b>.
 * <p>
 * OpenGL rendering needs raw vertex data in native memory plus layout bookkeeping per vertex
 * attribute location. Doing that by hand is tedious boilerplate. This interleaved buffer ...
 * <pre>
 * +----+----+----+----+----+----+----+----+----+----+----
 * | x0 | y0 | z0 | u0 | v0 | x1 | y1 | z1 | u1 | v1 | ...
 * +----+----+----+----+----+----+----+----+----+----+----
 * </pre>
 * ... corresponds to the following manual buffer and attrib layout configuration:
 * <pre>
 *   ByteBuffer buffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
 *   buffer.putFloat(x0).putFloat(y0).putFloat(z0).putFloat(u0).putFloat(v0). ...
 *   glVertexAttribPointer(positionLoc, 3, GL_FLOAT, false, (3+2)*4, buffer.position(0));
 *   glVertexAttribPointer(texCoordLoc, 2, GL_FLOAT, false, (3+2)*4, buffer.position(3*4));
 *   glDrawArrays(GL_TRIANGLES, 0, n);
 * </pre>
 * Instead, {@code VertexData} accepts typed attribute values and records data and layout in one go:
 * <pre>
 *   VertexData triangle = new VertexData(GL_TRIANGLES)
 *       .attrib3f(position, x0, y0, z0).attrib2f(texCoord, u0, v0)
 *       .attrib3f(position, x1, y1, z1).attrib2f(texCoord, u1, v1)
 *       ...;
 *   triangle.drawArrays();                       // client arrays, the GL 2.x way
 * </pre>
 * As a {@link VertexSource} the same recording can instead be uploaded into a
 * {@link GLBuffer VBO} and wired into a {@link GLVertexArray VAO} for core-profile drawing —
 * one recorder, both worlds:
 * <pre>
 *   GLBuffer vbo      = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
 *   GLVertexArray vao = new GLVertexArray(vbo, triangle);
 *   vao.drawArrays(GL_TRIANGLES);
 * </pre>
 * Attribute locations are read at draw/configure time; use the program once
 * ({@link GLProgram#useProgram()}) beforehand so its {@link GLAttrib} handles are resolved —
 * exactly the ordering raw OpenGL requires of {@code glVertexAttribPointer}.
 */
public class VertexData implements VertexWriter<VertexData>, VertexSource {
    static final int MAX_ATTRIBS = 32, GROWTH_FACTOR = 2, INITIAL = 16*4, INVALID_MODE = -1;
    static ByteBuffer malloc(int size) { return allocateDirect(size).order(nativeOrder()); }
    static<T> T[] fill(T[] t, Supplier<T> s) { for (int i = 0; i<t.length; i++) t[i]=s.get(); return t; }

    ////////////////////////////////////////////////////////////////////////////////////////////////

    /** Creates a recorder without a primitive mode; pass one to {@link #drawArrays(int)} or {@link #begin(int)}. */
    public VertexData() { this.mode = INVALID_MODE; }
    /** Creates a recorder with a default primitive mode (e.g. {@code GL_TRIANGLES}) used by {@link #end()}/{@link #drawArrays()}. */
    public VertexData(int mode) { this.mode = mode; }

    /*******/
    private ByteBuffer buffer = malloc(INITIAL); // the ByteBuffer written to
    private AttribLayout[] attributes = fill(new AttribLayout[MAX_ATTRIBS], AttribLayout::new);
    private static class AttribLayout { GLAttrib attribute; int last, stride, count, dim, type; boolean norm; }
    /*******/

    private int mode;

    /** Prepares the recorder to write a specified attribute type to it and returns the buffer to write to. */
    public ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count) {
        // re-allocate if necessary
        final int size = dim * sizeOf(type), position = buffer.position(), required = position + size * count;
        if (buffer.capacity() < required) // if capacity is not enough -> reallocate
            buffer = malloc(required * GROWTH_FACTOR).put((ByteBuffer) buffer.flip());

        //lookup the attribute memory layout for the provided attrib loc
        int index = 0;
        for (index=0; attributes[index].attribute != loc; index++)
            if (attributes[index].attribute == null) //if reaching uninitialized
                attributes[index--].attribute = loc; //initialize it and make sure the loop condition finds it

        //memorize attribute memory layout
        final AttribLayout layout = attributes[index];

        layout.stride = count>1?size:layout.count==0?0:position-layout.last; //stride = current and previous buffer access position

        layout.norm = normalized;
        layout.type = type;
        layout.dim = dim;
        layout.count += count;

        layout.last = position+size*(count-1); //the starting position of this attrib's most recent buffer access

        return buffer;
    }

    /** clears the contents and starts a new vertex data recording with a specified primitive mode in mind */
    public VertexData begin(int mode) { return reset(mode); }
    public VertexData begin() { return reset(mode); }

    /** ends a vertex data recording and immediately issues a draw call if a primitive mode has been configured */
    public void end() { if (mode>=0) drawArrays(mode,0,count()); }

    /** clears the recording's underlying ByteBuffer as well as all attribute layout information */
    public VertexData reset() { return reset(mode); };
    public VertexData reset(int mode) {
        buffer.clear();
        this.mode = mode;

        for (AttribLayout a: attributes) { // revert all to initial values
            a.last = a.stride = a.count = a.dim = a.type = 0;
            a.attribute = null;
        }

        return this;
    }


    //////////////////// VertexSource /////////////////////////////////////////////////////////////

    /** returns the largest number of recorded vertices for which full attribute data has been specified */
    @Override
    public int count() {
        int count = attributes[0].count;
        for (int i = 1; attributes[i].attribute != null; i++)
            count = Math.min(count, attributes[i].count);

        return count;
    }

    /** @return a read-only view of the recorded interleaved bytes (position 0, limit = bytes written) */
    @Override
    public ByteBuffer data() {
        ByteBuffer view = buffer.duplicate().order(buffer.order()); // duplicate() resets byte order — restore it
        view.flip();
        return view;
    }

    /** Visits every recorded attribute's inferred layout — the same values the draw methods use. */
    @Override
    public void layout(Layout visitor) {
        for (AttribLayout a : attributes)
            if (a.attribute != null)
                visitor.attrib(a.attribute, a.dim, a.type, a.norm, a.stride, a.last - (a.count-1)*a.stride);
    }


    //////////////////// DRAWING (client arrays, GL 2.x style) ////////////////////////////////////

    public VertexData drawArrays() { return drawArrays(mode,0,count()); }
    public VertexData drawArrays(int mode) { return drawArrays(this.mode=mode,0,count()); }

    /** Invokes glDrawArrays using the recorded data and layout, directly from client memory. */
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

    /** Invokes glDrawElements with the given index source, using the recorded data and layout from client memory. */
    public VertexData drawElements(int mode, io.github.dualuse.glow.data.ElementSource elements) {
        int last = buffer.position();
        for (AttribLayout a : attributes)
            if (a.attribute != null) {
                glEnableVertexAttribArray(a.attribute.location);
                glVertexAttribPointer(a.attribute.location, a.dim, a.type, a.norm, a.stride,
                        buffer.position(a.last -(a.count-1)*a.stride));
            }

        glDrawElements(mode, elements.count(), elements.type(), elements.data());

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