package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;
import io.github.dualuse.glow.data.VertexSource;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * A wrapped OpenGL buffer object (VBO). Uploads ({@link #bufferData}, {@link #bufferSubData}) are
 * recorded on {@link GLObject}'s deferred queue and applied when the buffer is next bound via
 * {@link #bindBuffer(Target)} — so a buffer can be fully described before any GL context exists.
 * <p>
 * Data can come from a raw {@link ByteBuffer} or from Glow's CPU-side recorders: a
 * {@link VertexSource} (e.g. {@link VertexData}) for {@code ARRAY_BUFFER} content or an
 * {@link ElementSource} (e.g. {@link ElementData}) for {@code ELEMENT_ARRAY_BUFFER} content.
 * <p>
 * A recorder overload is a <b>handoff</b>: the recording's bytes, layout, and counts are copied
 * into the buffer's own pre-allocated staging space at the call — the recorder may be
 * {@code reset()} and refilled immediately, and a {@link GLVertexArray} wired to this buffer
 * configures itself from the retained layout. Steady-state handoffs allocate nothing (the
 * staging space grows to the largest recording and is reused). The raw {@link ByteBuffer}
 * overloads instead keep a <em>reference</em>, read at flush time — keep such a buffer unchanged
 * until the bind that applies it, and make it <em>direct</em> (heap buffers are rejected by the
 * LWJGL backends; see the GLAM contract's conventions).
 * <pre>
 *   GLBuffer vbo = new GLBuffer().bufferData(vertices, GLBuffer.Usage.STATIC_DRAW);
 *   GLBuffer ebo = new GLBuffer().bufferData(faces,    GLBuffer.Usage.STATIC_DRAW);
 *   vertices.reset();                         // safe: the vbo retained bytes + layout
 * </pre>
 */
public class GLBuffer extends GLObject implements VertexSource {

    // GLObject's abstract overloads
    @Override protected void bind(int target, int name) { glBindBuffer(target, name); }
    @Override protected void generate(int[] names) { glGenBuffers(names.length, names, 0); }
    @Override protected void delete(int[] names) { glDeleteBuffers(names.length, names, 0); }
    @Override protected int binding(int target) { return glGetInteger(bindingParameterNameForTarget(target)); }

    /** Creates a buffer wrapper; the GL name is generated lazily at first bind. */
    public GLBuffer() { }
    /** An alias sharing {@code that}'s name cell — both wrappers drive the same GL buffer. */
    public GLBuffer(GLBuffer that) { super(that); }

    /** Binds this buffer to the given target and applies all pending updates (leaves it bound). */
    public GLBuffer bindBuffer(Target t) { blush(t.target); return this; }

    /** The buffer bind targets. */
    public enum Target {
        /** vertex attribute data */
        ARRAY_BUFFER(GL_ARRAY_BUFFER),
        /** element (index) data */
        ELEMENT_ARRAY_BUFFER(GL_ELEMENT_ARRAY_BUFFER);

        /** The raw GL target enum. */
        public final int target;
        Target(int target) { this.target = target; }
    }

    /** The usage hints handed to {@code glBufferData}. */
    public enum Usage {
        /** specified per frame, drawn once or twice */
        STREAM_DRAW(GL_STREAM_DRAW),
        /** specified once, drawn many times */
        STATIC_DRAW(GL_STATIC_DRAW),
        /** respecified repeatedly, drawn many times */
        DYNAMIC_DRAW(GL_DYNAMIC_DRAW);

        /** The raw GL usage enum. */
        public final int usage;
        Usage(int usage) { this.usage = usage; }
    }

    //////////////////// DATA UPLOAD (deferred until bind) /////////////////////////////////////////

    /** Allocates {@code size} bytes of uninitialized buffer storage. */
    public GLBuffer bufferData(int size, Usage usage) {
        return enqueue(target -> glBufferData(target, size, null, usage.usage));
    }

    /** Uploads the buffer's remaining bytes ({@code position()}..{@code limit()}), read at flush time. */
    public GLBuffer bufferData(ByteBuffer data, Usage usage) {
        return enqueue(target -> glBufferData(target, data.remaining(), data, usage.usage));
    }

    /**
     * Hands a vertex recording off to this buffer: its bytes, inferred layout, and vertex count
     * are copied into the buffer's staging space <em>now</em> — reset and refill the recorder
     * freely afterwards. The upload happens at the next bind; a {@link GLVertexArray} wired to
     * this buffer picks the layout and count up from here.
     */
    public GLBuffer bufferData(VertexSource vertices, Usage usage) {
        stage(vertices.data());
        attribs = 0;
        vertices.layout((attrib, dim, type, normalized, stride, offset) -> {
            AttribPointer p = layout[attribs++];
            p.attrib = attrib; p.dim = dim; p.type = type; p.normalized = normalized; p.stride = stride; p.offset = offset;
        });
        vertexCount = vertices.count();
        elementCount = 0;

        return enqueue(target -> glBufferData(target, staged.remaining(), staged, usage.usage));
    }

    /**
     * Hands an element recording off to this buffer: its packed indices, count, and index type
     * are copied into the staging space <em>now</em> — reset and refill the recorder freely
     * afterwards. A {@link GLVertexArray#elementArrayBuffer(GLBuffer)} picks count/type up from
     * here for its {@code drawElements(mode)} convenience.
     */
    public GLBuffer bufferData(ElementSource elements, Usage usage) {
        stage(elements.data());
        elementCount = elements.count();
        elementType = elements.type();
        attribs = 0; vertexCount = 0;

        return enqueue(target -> glBufferData(target, staged.remaining(), staged, usage.usage));
    }

    /** Updates a range of the buffer with the given bytes (read at flush time). */
    public GLBuffer bufferSubData(int offset, ByteBuffer data) {
        return enqueue(target -> glBufferSubData(target, offset, data.remaining(), data));
    }

    //////////////////// THE RETAINED HANDOFF //////////////////////////////////////////////////////
    // What the last recorder handoff left behind: staged bytes (grow-only scratch, reused across
    // handoffs) plus the layout/count metadata a GLVertexArray reads when wiring itself to this
    // buffer. All of it is decoupled from the recorder by copying at handoff time.

    private static class AttribPointer { GLAttrib attrib; int dim, type, stride, offset; boolean normalized; }

    private final AttribPointer[] layout = VertexData.fill(new AttribPointer[VertexData.MAX_ATTRIBS], AttribPointer::new);
    private int attribs = 0, vertexCount = 0;
    private int elementCount = 0, elementType = GL_UNSIGNED_SHORT;
    private ByteBuffer staged = null;

    private void stage(ByteBuffer data) {
        int size = data.remaining();
        if (staged == null || staged.capacity() < size)
            staged = ByteBuffer.allocateDirect(size).order(java.nio.ByteOrder.nativeOrder());

        staged.clear();
        staged.put(data);
        staged.flip();
    }

    //////////////////// VertexSource — the retained recording, standing in for one ////////////////
    // A GLBuffer that received a vertex-recording handoff IS a VertexSource: the staged bytes,
    // the retained layout, and the vertex count. That is what lets GLVertexAttrib (and
    // its GLVertexArray subclass) compose VBOs and client-memory recordings through one type.

    /** @return a read-only view of the staged handoff bytes */
    @Override
    public ByteBuffer data() {
        if (staged == null)
            throw new IllegalStateException("the buffer holds no recorded data — hand a VertexData/VertexSource to bufferData(...) first");

        return stagedData();
    }

    /** @return the retained vertex-recording handoff's complete-vertex count */
    @Override
    public int count() { return vertexCount; }

    /** Visits the layout retained from the last vertex-recording handoff. */
    @Override
    public void layout(VertexSource.Layout visitor) {
        for (int i = 0; i < attribs; i++) {
            AttribPointer p = layout[i];
            visitor.attrib(p.attrib, p.dim, p.type, p.normalized, p.stride, p.offset);
        }
    }

    int stagedAttribs() { return attribs; }
    int stagedVertexCount() { return vertexCount; }
    int stagedElementCount() { return elementCount; }
    int stagedElementType() { return elementType; }
    ByteBuffer stagedData() { return staged == null ? null : staged.asReadOnlyBuffer().order(staged.order()); }

    /** {@inheritDoc} Additionally forgets the retained handoff (layout, counts). */
    @Override
    public void delete() {
        super.delete();
        attribs = vertexCount = elementCount = 0;
        elementType = GL_UNSIGNED_SHORT;
    }

    //////////////////// HELPER FUNCTIONS //////////////////////////////////////////////////////////

    private static int bindingParameterNameForTarget(int target) {
        switch (target) {
            case GL_ARRAY_BUFFER: return GL_ARRAY_BUFFER_BINDING;
            case GL_ELEMENT_ARRAY_BUFFER: return GL_ELEMENT_ARRAY_BUFFER_BINDING;
            default:
                throw new IllegalArgumentException();
        }
    }
}
