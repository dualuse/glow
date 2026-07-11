package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;
import io.github.dualuse.glow.data.VertexSource;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Per-draw vertex pointers — the GL&nbsp;2.x / ES&nbsp;2.0 drawing model, named for the classic
 * {@code gl*Pointer} family ({@code glVertexPointer}, {@code glColorPointer},
 * {@code glTexCoordPointer}) that defined it. Their modern generic successor,
 * {@code glVertexAttribPointer}, is (re)applied at <em>every</em> draw, and each composed
 * {@link VertexSource} independently supplies its pointers. <b>All GL work lives here</b> — the
 * sources themselves are pure data: a {@link GLBuffer} source (which retains a full recording
 * from its {@code bufferData} handoff) is bound and pointered by byte <em>offset</em>; a
 * {@link VertexData} source is pointered into its live <em>client memory</em>; freely mixed:
 * <pre>
 *   GLBuffer   cornerBuf = new GLBuffer().bufferData(corners, GLBuffer.Usage.STATIC_DRAW);
 *   VertexData colors    = new VertexData();
 *   GLVertexAttribPointer mesh = new GLVertexAttribPointer(cornerBuf, colors);
 *
 *   // per frame: respecify the dynamic part, draw the composition
 *   colors.reset().attrib3f(color, r, g, b). ... ;
 *   mesh.drawArrays(GL_TRIANGLES);            // static VBO corners + live client-memory colors
 * </pre>
 * The drawable vertex count is the minimum over the sources' counts, evaluated <em>live</em> at
 * each draw — re-recorded client sources contribute their current content. There is no GL object
 * behind this class (pointer state is context state), so there is nothing to bind or delete.
 * <p>
 * <b>Profile note (your contract with GL, not enforced by Glow):</b> core profiles (desktop
 * 3.2+) accept neither client-memory pointers nor VAO-less drawing — there, use the sibling
 * {@link GLVertexArray}, which captures an all-VBO composition into a true VAO (both are
 * {@link GLDrawable}s; only the mechanism differs). On ES&nbsp;3.x this class is default-VAO
 * (VAO&nbsp;0) usage; on GL&nbsp;2.x / ES&nbsp;2.0 / compatibility contexts it <em>is</em> the
 * native drawing model, including all-VBO compositions.
 */
public class GLVertexAttribPointer implements GLDrawable {

    /** The composed sources, applied in order at every draw. */
    protected final VertexSource[] sources;
    /** The element (index) buffer used by {@link #drawElements(int)}, or {@code null}. */
    protected GLBuffer elements = null;

    /** Composes the given sources — any mix of {@link GLBuffer} and {@link VertexData} (or your own {@link VertexSource}). */
    public GLVertexAttribPointer(VertexSource... sources) {
        this.sources = sources.clone();
    }

    /**
     * Uses this element (index) buffer for {@link #drawElements(int)}. Its retained recording
     * (count/index type from the {@code bufferData} handoff) drives the {@link #drawElements(int)}
     * convenience; a raw-bytes element buffer draws via {@link #drawElements(int, int, int)}.
     */
    public GLVertexAttribPointer elementArrayBuffer(GLBuffer elements) {
        this.elements = elements;
        return this;
    }

    //////////////////// DRAWING (pointers applied per draw) //////////////////////////////////////

    /** Applies all pointers and draws the composition's complete vertices (min over the sources, live). */
    @Override
    public GLVertexAttribPointer drawArrays(int mode) {
        int count = bindSources();
        try {
            glDrawArrays(mode, 0, count);
        } finally {
            unbindSources();
        }
        return this;
    }

    /** Applies all pointers and invokes glDrawArrays with an explicit range. */
    @Override
    public GLVertexAttribPointer drawArrays(int mode, int first, int count) {
        bindSources();
        try {
            glDrawArrays(mode, first, count);
        } finally {
            unbindSources();
        }
        return this;
    }

    /** Applies all pointers, binds the configured element buffer, and draws its retained recording. */
    @Override
    public GLVertexAttribPointer drawElements(int mode) {
        requireElements();
        return drawElements(mode, elements.stagedElementCount(), elements.stagedElementType());
    }

    /** Applies all pointers, binds the configured element buffer, and invokes glDrawElements explicitly. */
    @Override
    public GLVertexAttribPointer drawElements(int mode, int count, int type) {
        requireElements();
        bindSources();
        try {
            elements.bindBuffer(GLBuffer.Target.ELEMENT_ARRAY_BUFFER); //flushes its pending upload
            glDrawElements(mode, count, type, 0L);
        } finally {
            unbindSources();
        }
        return this;
    }

    /**
     * Applies all pointers and draws with <em>client-memory</em> indices (e.g. an
     * {@link ElementData} recording) — binding element buffer {@code 0} first, since bound EBOs
     * would reinterpret the index pointer as an offset. GL&nbsp;2.x style throughout.
     */
    public GLVertexAttribPointer drawElements(int mode, ElementSource indices) {
        bindSources();
        try {
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
            glDrawElements(mode, indices.count(), indices.type(), indices.data());
        } finally {
            unbindSources();
        }
        return this;
    }

    //////////////////// SHARED MACHINERY (also the VAO capture in GLVertexArray) //////////////////

    /**
     * Applies every source's pointers in order.
     *
     * @return the drawable vertex count: the minimum over the sources' counts
     */
    protected int bindSources() {
        int count = Integer.MAX_VALUE;
        for (VertexSource source : sources)
            count = Math.min(count, bindPointers(source));

        return sources.length == 0 ? 0 : count;
    }

    /** Disables every source's attribute arrays. */
    protected void unbindSources() {
        for (VertexSource source : sources)
            source.layout((attrib, dim, type, normalized, stride, offset) ->
                    glDisableVertexAttribArray(attrib.location));
    }

    /**
     * Binds one source's {@code GL_ARRAY_BUFFER} state and applies its pointers: a
     * {@link GLBuffer} is bound (flushing its pending upload) with offset pointers; anything else
     * is client memory — buffer {@code 0} is bound first (a client pointer set with a VBO bound
     * would be read as an offset), with a zero-allocation fast path for {@link VertexData}.
     *
     * @return the source's complete-vertex count, read live
     */
    private int bindPointers(VertexSource source) {
        if (source instanceof GLBuffer) {
            return bindBufferPointers((GLBuffer) source);
        } else if (source instanceof VertexData) {
            glBindBuffer(GL_ARRAY_BUFFER, 0);

            ByteBuffer raw = ((VertexData) source).raw();
            int cursor = raw.position();
            try {
                source.layout((attrib, dim, type, normalized, stride, offset) -> {
                    glEnableVertexAttribArray(attrib.location);
                    glVertexAttribPointer(attrib.location, dim, type, normalized, stride, raw.position(offset));
                });
            } finally {
                raw.position(cursor); //a throwing pointer call must not leave the recording cursor misplaced
            }
        } else {
            glBindBuffer(GL_ARRAY_BUFFER, 0);

            ByteBuffer data = source.data(); //the generic path: one read-only view per draw
            source.layout((attrib, dim, type, normalized, stride, offset) -> {
                glEnableVertexAttribArray(attrib.location);
                glVertexAttribPointer(attrib.location, dim, type, normalized, stride, data.position(offset));
            });
        }
        return source.count();
    }

    /**
     * Binds a VBO to {@code GL_ARRAY_BUFFER} (flushing its pending upload) and applies its
     * retained handoff layout as offset pointers — shared with {@link GLVertexArray}'s VAO
     * capture, which is the same pointer application performed once, inside the bound VAO.
     *
     * @return the buffer's retained vertex count
     */
    static int bindBufferPointers(GLBuffer buffer) {
        if (buffer.stagedAttribs() == 0)
            throw new IllegalStateException("the buffer holds no recorded layout — hand a VertexData/VertexSource to bufferData(...) first");

        buffer.bindBuffer(GLBuffer.Target.ARRAY_BUFFER);
        buffer.layout((attrib, dim, type, normalized, stride, offset) -> {
            glEnableVertexAttribArray(attrib.location);
            glVertexAttribPointer(attrib.location, dim, type, normalized, stride, (long) offset);
        });
        return buffer.stagedVertexCount();
    }

    private void requireElements() {
        if (elements == null)
            throw new IllegalStateException("no element buffer configured — elementArrayBuffer(...) first");
    }
}
