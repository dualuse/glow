package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;
import io.github.dualuse.glow.data.VertexSource;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * A wrapped OpenGL vertex array object (VAO) — the GL&nbsp;3.x way of remembering vertex attribute
 * pointers and the element buffer binding.
 * <p>
 * Configuration is recorded on {@link GLObject}'s deferred queue and applied on the first
 * {@link #bindVertexArray()}, with the VAO bound — exactly when raw GL would capture the state.
 * The layout can be spelled out pointer by pointer ({@link #vertexAttribPointer}), or wired in one
 * call from the layout a {@link VertexData} recording inferred ({@link #vertexAttribPointers}):
 * <pre>
 *   VertexData triangle = new VertexData()
 *       .attrib2f(position, -0.6, -0.6).attrib3f(color, 1, 0, 0)
 *       .attrib2f(position,  0.6, -0.6).attrib3f(color, 0, 1, 0)
 *       .attrib2f(position,  0.0,  0.6).attrib3f(color, 0, 0, 1);
 *
 *   GLBuffer vbo      = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
 *   GLVertexArray vao = new GLVertexArray(vbo, triangle);
 *
 *   // per frame:
 *   program.useProgram();
 *   vao.drawArrays(GL_TRIANGLES);
 * </pre>
 * As in raw OpenGL, attribute <em>locations</em> must be resolved before the pointers are
 * captured: use the program once ({@link GLProgram#useProgram()}) before the VAO's first bind.
 * Glow deliberately does not reorder this for you — no hidden magic, the GL rules you know apply.
 */
public class GLVertexArray extends GLObject {
    /** VAOs have no bind target; this placeholder feeds {@link GLObject}'s target-shaped plumbing. */
    private static final int NO_TARGET = 0;

    // GLObject's abstract overloads (the target parameter is meaningless for VAOs and ignored)
    @Override protected void bind(int target, int name) { glBindVertexArray(name); }
    @Override protected void generate(int[] names) { glGenVertexArrays(names.length, names, 0); }
    @Override protected void delete(int[] names) { glDeleteVertexArrays(names.length, names, 0); }
    @Override protected int binding(int target) { return glGetInteger(GL_VERTEX_ARRAY_BINDING); }

    private int vertexCount = 0;             // snapshot of the configured VertexSource's count at flush time
    private int elementCount = 0, elementType = GL_UNSIGNED_SHORT; // snapshot of the configured ElementSource

    public GLVertexArray() { }

    /** Creates a VAO wired to a VBO with the layout (and count) of the given vertex recording. */
    public GLVertexArray(GLBuffer vertices, VertexSource layout) {
        vertexAttribPointers(vertices, layout);
    }

    /** Creates a fully indexed VAO: vertex layout plus element buffer in one go. */
    public GLVertexArray(GLBuffer vertices, VertexSource layout, GLBuffer elements, ElementSource indices) {
        vertexAttribPointers(vertices, layout);
        elementArrayBuffer(elements, indices);
    }

    /** Binds this vertex array and applies all pending configuration (leaves it bound). */
    public GLVertexArray bindVertexArray() { blush(NO_TARGET); return this; }

    //////////////////// CONFIGURATION (deferred until bind) ///////////////////////////////////////

    /**
     * Records one attribute pointer into {@code buffer} — the plain {@code glVertexAttribPointer}
     * shape, deferred: at flush the buffer is bound (uploading its own pending data first) and the
     * pointer captured into this VAO.
     */
    public GLVertexArray vertexAttribPointer(GLAttrib attrib, int dim, int type, boolean normalized, int stride, GLBuffer buffer, long offset) {
        return enqueue(t -> {
            buffer.bindBuffer(GLBuffer.Target.ARRAY_BUFFER);
            glEnableVertexAttribArray(attrib.location);
            glVertexAttribPointer(attrib.location, dim, type, normalized, stride, offset);
        });
    }

    /**
     * Records all attribute pointers of a recorded layout into {@code vertices} — everything a
     * {@link VertexData} inferred (types, strides, offsets) is captured into this VAO in one call.
     * The vertex count is snapshotted at flush time for {@link #drawArrays(int)}.
     */
    public GLVertexArray vertexAttribPointers(GLBuffer vertices, VertexSource layout) {
        return enqueue(t -> {
            vertices.bindBuffer(GLBuffer.Target.ARRAY_BUFFER);
            layout.layout((attrib, dim, type, normalized, stride, offset) -> {
                glEnableVertexAttribArray(attrib.location);
                glVertexAttribPointer(attrib.location, dim, type, normalized, stride, (long) offset);
            });
            this.vertexCount = layout.count();
        });
    }

    /** Records the element (index) buffer binding into this VAO. */
    public GLVertexArray elementArrayBuffer(GLBuffer elements) {
        return enqueue(t -> elements.bindBuffer(GLBuffer.Target.ELEMENT_ARRAY_BUFFER));
    }

    /**
     * Records the element buffer binding and snapshots the index count/type of the recording at
     * flush time, enabling the {@link #drawElements(int)} convenience.
     */
    public GLVertexArray elementArrayBuffer(GLBuffer elements, ElementSource indices) {
        return enqueue(t -> {
            elements.bindBuffer(GLBuffer.Target.ELEMENT_ARRAY_BUFFER);
            this.elementCount = indices.count();
            this.elementType = indices.type();
        });
    }

    //////////////////// DRAWING ///////////////////////////////////////////////////////////////////

    /** Binds (flushing pending configuration) and draws the configured vertex count. */
    public GLVertexArray drawArrays(int mode) {
        blush(NO_TARGET);                        // flush first — the count snapshot is taken during flush
        return drawArrays(mode, 0, vertexCount);
    }

    /** Binds (flushing pending configuration) and invokes glDrawArrays. */
    public GLVertexArray drawArrays(int mode, int first, int count) {
        blush(NO_TARGET);
        glDrawArrays(mode, first, count);
        return this;
    }

    /** Binds and draws the configured element recording ({@link #elementArrayBuffer(GLBuffer, ElementSource)}). */
    public GLVertexArray drawElements(int mode) {
        blush(NO_TARGET);                        // flush first — the count/type snapshot is taken during flush
        return drawElements(mode, elementCount, elementType);
    }

    /** Binds (flushing pending configuration) and invokes glDrawElements from the captured element buffer. */
    public GLVertexArray drawElements(int mode, int count, int type) {
        blush(NO_TARGET);
        glDrawElements(mode, count, type, 0L);
        return this;
    }
}