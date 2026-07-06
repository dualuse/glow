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
 * Source data is snapshotted at flush time — keep the source unchanged between the call and the
 * bind that applies it (the same contract {@code GLTexture} has with {@code TextureSource}).
 * <pre>
 *   GLBuffer vbo = new GLBuffer().bufferData(vertices, GLBuffer.Usage.STATIC_DRAW);
 *   GLBuffer ebo = new GLBuffer().bufferData(faces,    GLBuffer.Usage.STATIC_DRAW);
 * </pre>
 */
public class GLBuffer extends GLObject {

    // GLObject's abstract overloads
    @Override protected void bind(int target, int name) { glBindBuffer(target, name); }
    @Override protected void generate(int[] names) { glGenBuffers(names.length, names, 0); }
    @Override protected void delete(int[] names) { glDeleteBuffers(names.length, names, 0); }
    @Override protected int binding(int target) { return glGetInteger(bindingParameterNameForTarget(target)); }

    public GLBuffer() { }
    public GLBuffer(GLBuffer that) { super(that); }

    /** Binds this buffer to the given target and applies all pending updates (leaves it bound). */
    public GLBuffer bindBuffer(Target t) { blush(t.target); return this; }

    public enum Target {
        ARRAY_BUFFER(GL_ARRAY_BUFFER),
        ELEMENT_ARRAY_BUFFER(GL_ELEMENT_ARRAY_BUFFER);

        public final int target;
        Target(int target) { this.target = target; }
    }

    public enum Usage {
        STREAM_DRAW(GL_STREAM_DRAW),
        STATIC_DRAW(GL_STATIC_DRAW),
        DYNAMIC_DRAW(GL_DYNAMIC_DRAW);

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

    /** Uploads the recorded bytes of a vertex recording (snapshotted at flush time). */
    public GLBuffer bufferData(VertexSource vertices, Usage usage) {
        return enqueue(target -> {
            ByteBuffer data = vertices.data();
            glBufferData(target, data.remaining(), data, usage.usage);
        });
    }

    /** Uploads the packed indices of an element recording (snapshotted at flush time). */
    public GLBuffer bufferData(ElementSource elements, Usage usage) {
        return enqueue(target -> {
            ByteBuffer data = elements.data();
            glBufferData(target, data.remaining(), data, usage.usage);
        });
    }

    /** Updates a range of the buffer with the given bytes (read at flush time). */
    public GLBuffer bufferSubData(int offset, ByteBuffer data) {
        return enqueue(target -> glBufferSubData(target, offset, data.remaining(), data));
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