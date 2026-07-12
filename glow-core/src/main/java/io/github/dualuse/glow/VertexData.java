package io.github.dualuse.glow;

import io.github.dualuse.glow.data.VertexSource;
import io.github.dualuse.glow.data.VertexWriter;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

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
 * Instead, {@code VertexData} accepts typed attribute values and records data and layout in one
 * go. It is a <b>pure data holder</b> — it performs no GL call whatsoever; drawing is the
 * business of the composition classes it plugs into:
 * <pre>
 *   VertexData triangle = new VertexData()
 *       .attrib3f(position, x0, y0, z0).attrib2f(texCoord, u0, v0)
 *       .attrib3f(position, x1, y1, z1).attrib2f(texCoord, u1, v1)
 *       ...;
 *
 *   GLVertexAttrib mesh = new GLVertexAttrib(triangle);
 *   mesh.drawArrays(GL_TRIANGLES);               // client arrays, the GL 2.x way
 * </pre>
 * As a {@link VertexSource} the same recording can instead be uploaded into a
 * {@link GLBuffer VBO} and wired into a {@link GLVertexArray VAO} for core-profile drawing —
 * one recorder, both worlds:
 * <pre>
 *   GLBuffer vbo      = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
 *   GLVertexArray vao = new GLVertexArray(vbo);   // the vbo retained the layout at the handoff
 *   vao.drawArrays(GL_TRIANGLES);
 * </pre>
 * Attribute locations are read at draw/configure time; use the program once
 * ({@link GLProgram#useProgram()}) beforehand so its {@link GLAttrib} handles are resolved —
 * exactly the ordering raw OpenGL requires of {@code glVertexAttribPointer}.
 * <p>
 * The inference needs a <b>regular</b> recording: the same attribute-write sequence for every
 * vertex (or one contiguous bulk write per attribute). An irregular recording — attributes
 * reordered, skipped, or written twice per vertex — throws {@link IllegalStateException} at the
 * write that breaks the pattern, instead of silently inferring a broken layout. Attributes are
 * identified by handle identity; {@link GLProgram#getAttrib} returns the same handle for the
 * same name, so distinct handles for one location only arise when constructed by hand.
 * <p>
 * <b>Wrapping external memory.</b> A {@code VertexData} can instead wrap an externally supplied
 * buffer — typically a {@code FileChannel.map(...)} memory-mapped file — whose layout is
 * <em>declared</em> with the value-less attribute methods (and {@link #pad(int)}), not written:
 * <pre>
 *   VertexData mesh = new VertexData(mappedBuffer)     // wraps [position, limit) as of this call
 *       .attrib3f(position).attrib3f(normal).attrib2f(texCoord);
 *   // count() = window bytes / declared pattern; drawn zero-copy via GLVertexAttrib,
 *   // or handed to a GLBuffer like any recording
 * </pre>
 * The window is snapshotted at construction ({@code slice()}), so several views may slice one
 * mapping by re-positioning it between wraps — e.g. one {@code VertexData} per packed attribute
 * block, composed by a single {@link GLVertexAttrib}. A wrapped {@code VertexData} is
 * declaration-only (writes throw), and a recording cannot mix with a declared layout — either
 * mode announces the conflict with an {@link IllegalStateException}.
 */
public class VertexData implements VertexWriter<VertexData>, VertexSource {
    static final int MAX_ATTRIBS = 32, GROWTH_FACTOR = 2, INITIAL = 16*4;
    static ByteBuffer malloc(int size) { return allocateDirect(size).order(nativeOrder()); }
    static<T> T[] fill(T[] t, Supplier<T> s) { for (int i = 0; i<t.length; i++) t[i]=s.get(); return t; }

    ////////////////////////////////////////////////////////////////////////////////////////////////

    /** Creates a recorder — a pure data holder: the primitive mode belongs to the draw call. */
    public VertexData() { this.window = null; }

    /**
     * Wraps an externally supplied buffer — e.g. a {@code FileChannel.map(...)} mapping — whose
     * {@code [position, limit)} window is snapshotted <em>now</em> ({@code slice()}: the source
     * may be re-positioned afterwards to slice further views). The layout is declared with the
     * value-less attribute methods ({@link #attrib3f(GLAttrib)}, {@link #pad(int)}, ...); the
     * vertex count is how many times the declared pattern fits into the window.
     */
    public VertexData(ByteBuffer wrapped) {
        this.window = wrapped.slice().order(wrapped.order()); // slice() resets the byte order — restore it
        this.declared = true;                                 // wrapped memory is declaration-only
    }

    /*******/
    private ByteBuffer buffer = malloc(INITIAL); // the ByteBuffer written to (recording mode)
    private final ByteBuffer window;             // the wrapped external window, or null for the internal recorder
    private boolean declared = false;            // layout declared (value-less attrib*), not inferred from writes
    private int pattern = 0;                     // declared per-vertex byte size accumulated so far (incl. padding)
    private AttribLayout[] attributes = fill(new AttribLayout[MAX_ATTRIBS], AttribLayout::new);
    private static class AttribLayout { GLAttrib attribute; int last, stride, count, dim, type; boolean norm; }
    /*******/

    /** Prepares the recorder to write a specified attribute type to it and returns the buffer to write to. */
    public ByteBuffer buffer(GLAttrib loc, int type, boolean normalized, int dim, int count) {
        if (declared)
            throw new IllegalStateException(window != null
                    ? "this VertexData wraps an external buffer — its layout is declared (attrib3f(position), pad(...)), not recorded"
                    : "the layout was declared — recording writes would conflict with it (reset() to start over)");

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

        final int stride = count>1?size:layout.count==0?0:position-layout.last; //stride = current and previous buffer access position
        if (layout.count>1 && stride!=layout.stride) //an established stride must stay constant — anything else is an irregular recording the inference cannot represent
            throw new IllegalStateException("irregular recording for attribute '"+layout.attribute.name+"': stride changed from "
                    +layout.stride+" to "+stride+" — write the same attribute sequence for every vertex");
        layout.stride = stride;

        layout.norm = normalized;
        layout.type = type;
        layout.dim = dim;
        layout.count += count;

        layout.last = position+size*(count-1); //the starting position of this attrib's most recent buffer access

        return buffer;
    }

    //////////////////// DECLARED LAYOUTS (wrapped memory, or zero-filled internal storage) ////////

    /** Declares one float for {@code loc} at the current position of the per-vertex pattern (no data is written). */
    public VertexData attrib1f(GLAttrib loc) { return declare(loc, GL_FLOAT, false, 1); }
    /** Declares two floats for {@code loc} at the current position of the per-vertex pattern (no data is written). */
    public VertexData attrib2f(GLAttrib loc) { return declare(loc, GL_FLOAT, false, 2); }
    /** Declares three floats for {@code loc} at the current position of the per-vertex pattern (no data is written). */
    public VertexData attrib3f(GLAttrib loc) { return declare(loc, GL_FLOAT, false, 3); }
    /** Declares four floats for {@code loc} at the current position of the per-vertex pattern (no data is written). */
    public VertexData attrib4f(GLAttrib loc) { return declare(loc, GL_FLOAT, false, 4); }

    /** Declares one double for {@code loc} in the per-vertex pattern (GL_DOUBLE — desktop-only attribute type). */
    public VertexData attrib1d(GLAttrib loc) { return declare(loc, GL_DOUBLE, false, 1); }
    /** Declares two doubles for {@code loc} in the per-vertex pattern (GL_DOUBLE — desktop-only attribute type). */
    public VertexData attrib2d(GLAttrib loc) { return declare(loc, GL_DOUBLE, false, 2); }
    /** Declares three doubles for {@code loc} in the per-vertex pattern (GL_DOUBLE — desktop-only attribute type). */
    public VertexData attrib3d(GLAttrib loc) { return declare(loc, GL_DOUBLE, false, 3); }
    /** Declares four doubles for {@code loc} in the per-vertex pattern (GL_DOUBLE — desktop-only attribute type). */
    public VertexData attrib4d(GLAttrib loc) { return declare(loc, GL_DOUBLE, false, 4); }

    /** Declares one normalized unsigned short for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib1us(GLAttrib loc) { return declare(loc, GL_UNSIGNED_SHORT, true, 1); }
    /** Declares two normalized unsigned shorts for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib2us(GLAttrib loc) { return declare(loc, GL_UNSIGNED_SHORT, true, 2); }
    /** Declares three normalized unsigned shorts for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib3us(GLAttrib loc) { return declare(loc, GL_UNSIGNED_SHORT, true, 3); }
    /** Declares four normalized unsigned shorts for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib4us(GLAttrib loc) { return declare(loc, GL_UNSIGNED_SHORT, true, 4); }

    /** Declares one normalized unsigned int for {@code loc} in the per-vertex pattern (ES needs 3.0+). */
    public VertexData attrib1ui(GLAttrib loc) { return declare(loc, GL_UNSIGNED_INT, true, 1); }
    /** Declares two normalized unsigned ints for {@code loc} in the per-vertex pattern (ES needs 3.0+). */
    public VertexData attrib2ui(GLAttrib loc) { return declare(loc, GL_UNSIGNED_INT, true, 2); }
    /** Declares three normalized unsigned ints for {@code loc} in the per-vertex pattern (ES needs 3.0+). */
    public VertexData attrib3ui(GLAttrib loc) { return declare(loc, GL_UNSIGNED_INT, true, 3); }
    /** Declares four normalized unsigned ints for {@code loc} in the per-vertex pattern (ES needs 3.0+). */
    public VertexData attrib4ui(GLAttrib loc) { return declare(loc, GL_UNSIGNED_INT, true, 4); }

    /** Declares one normalized unsigned byte for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib1ub(GLAttrib loc) { return declare(loc, GL_UNSIGNED_BYTE, true, 1); }
    /** Declares two normalized unsigned bytes for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib2ub(GLAttrib loc) { return declare(loc, GL_UNSIGNED_BYTE, true, 2); }
    /** Declares three normalized unsigned bytes for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib3ub(GLAttrib loc) { return declare(loc, GL_UNSIGNED_BYTE, true, 3); }
    /** Declares four normalized unsigned bytes for {@code loc} in the per-vertex pattern (no data is written). */
    public VertexData attrib4ub(GLAttrib loc) { return declare(loc, GL_UNSIGNED_BYTE, true, 4); }

    /**
     * Padding in the per-vertex pattern: declared layouts grow their stride by {@code bytes}
     * without an attribute; a recording skips {@code bytes} in the buffer (the skipped bytes
     * participate in the inferred stride exactly like written ones).
     */
    public VertexData pad(int bytes) {
        if (declared) {
            pattern += bytes;
            return this;
        }

        int position = buffer.position(), required = position + bytes;
        if (buffer.capacity() < required)
            buffer = malloc(required * GROWTH_FACTOR).put((ByteBuffer) buffer.flip());
        buffer.position(position + bytes);
        return this;
    }

    private VertexData declare(GLAttrib loc, int type, boolean normalized, int dim) {
        if (!declared && attributes[0].attribute != null)
            throw new IllegalStateException("this VertexData already holds a written recording — declaring a layout would conflict with the inferred one (reset() to start over)");
        declared = true;

        //lookup the attribute slot, exactly like the write path
        int index = 0;
        for (index=0; attributes[index].attribute != loc; index++)
            if (attributes[index].attribute == null)
                attributes[index--].attribute = loc;

        final AttribLayout layout = attributes[index];
        if (layout.count != 0)
            throw new IllegalStateException("attribute '" + loc.name + "' is already declared");

        layout.norm = normalized;
        layout.type = type;
        layout.dim = dim;
        layout.count = 1;      // marker: declared once — per-vertex by definition
        layout.last = pattern; // the declared offset within the pattern

        pattern += dim * sizeOf(type);
        return this;
    }

    /** clears the recording's underlying ByteBuffer as well as all attribute layout information */
    public VertexData reset() {
        buffer.clear();
        pattern = 0;
        declared = window != null; // wrapped memory stays declaration-only; the recorder becomes writable again

        for (AttribLayout a: attributes) { // revert all to initial values
            a.last = a.stride = a.count = a.dim = a.type = 0;
            a.attribute = null;
        }

        return this;
    }

    /**
     * Throws unless every recorded attribute has the same vertex count — a recording that stops
     * mid-vertex is always a bug in begin/end-style use; {@link #count()} would silently drop the
     * incomplete tail. (Package-private: {@code GLPrimitives}' end-of-painting calls this before
     * drawing.)
     */
    void requireRegular() {
        int expected = 0;
        for (AttribLayout a : attributes)
            if (a.attribute != null && a.count > expected) expected = a.count;

        for (AttribLayout a : attributes)
            if (a.attribute != null && a.count != expected)
                throw new IllegalStateException("ended mid-vertex: attribute '" + a.attribute.name
                        + "' has " + a.count + " of " + expected + " vertices");
    }


    //////////////////// VertexSource /////////////////////////////////////////////////////////////

    /**
     * @return the number of complete vertices: for a recording, the largest count for which full
     *         attribute data has been specified; for a declared layout, how many times the
     *         declared pattern fits into the window ({@code windowBytes / stride})
     */
    @Override
    public int count() {
        if (declared)
            return pattern == 0 ? 0 : windowBytes() / pattern;

        int count = attributes[0].count;
        for (int i = 1; attributes[i].attribute != null; i++)
            count = Math.min(count, attributes[i].count);

        return count;
    }

    /** @return a read-only view of the vertex bytes: the recording (position 0, limit = bytes written) or the declared window */
    @Override
    public ByteBuffer data() {
        ByteBuffer base = window != null ? window : buffer;
        ByteBuffer view = base.asReadOnlyBuffer().order(base.order()); // actually read-only — and the view resets byte order: restore it
        if (!declared)
            view.flip(); // a recording's payload is [0, write cursor); a declared window is already [0, limit)
        return view;
    }

    /** Visits every recorded attribute's inferred (or declared) layout — the same values the draw paths use. */
    @Override
    public void layout(Layout visitor) {
        for (AttribLayout a : attributes)
            if (a.attribute != null) {
                int stride = declared ? pattern : a.stride;
                visitor.attrib(a.attribute, a.dim, a.type, a.norm, stride,
                        declared ? a.last : a.last - (a.count-1)*a.stride);
            }
    }


    /**
     * The raw vertex bytes — the internal recording buffer, or the wrapped external window — for
     * {@link GLVertexAttrib}'s zero-allocation client-pointer path (package-private on
     * purpose: {@code VertexData} itself performs no GL work — drawing this data is entirely the
     * composition classes' business).
     */
    ByteBuffer raw() { return window != null ? window : buffer; }

    private int windowBytes() { return window != null ? window.limit() : buffer.capacity(); }


    //////////////////// HELPER METHODS ////////////////////////////////////////////////////////////

    public String toString() {
        StringBuilder sb = new StringBuilder("VertexData{");

        ByteBuffer bytes = raw();
        int vertices = count();
        int[] nth = { 0 };
        layout((attrib, dim, type, norm, stride, offset) -> {
            sb.append(nth[0]++==0?"":",").append("\"").append(attrib.name).append("\":");
            sb.append("{")
                    .append("type:").append(type).append(",dim:").append(dim).append(",")
                    .append("offset:").append(offset).append(",")
                    .append("stride:").append(stride).append(",")

                    .append("data:[");
            for (int j = 0; j < vertices; j++) {
                sb.append(j==0?"":",").append("[");
                for (int k = 0; k < dim; k++) {
                    int position = offset + stride*j + sizeOf(type)*k;
                    sb.append(k==0?"":",").append(decode(type, bytes, position));
                }
                sb.append("]");
            }

            sb.append("]");
            sb.append("}");
        });

        return sb.append("}").toString();
    }


    private static Number decode(int type, ByteBuffer data, int position) {
        switch (type) {
            case GL_BYTE: return data.get(position);
            case GL_SHORT: return data.getShort(position);
            case GL_INT: return data.getInt(position);
            case GL_FLOAT: return data.getFloat(position);

            case GL_DOUBLE: return data.getDouble(position);

            case GL_UNSIGNED_BYTE: return data.get(position)&0xFF;
            case GL_UNSIGNED_SHORT: return data.getShort(position)&0xFFFF;
            case GL_UNSIGNED_INT: return data.getInt(position)&0xFFFFFFFFL;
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

            case GL_DOUBLE: return 8;

            default: return 0;
        }
    };

}