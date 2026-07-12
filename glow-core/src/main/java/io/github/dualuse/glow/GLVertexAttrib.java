package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;
import io.github.dualuse.glow.data.VertexSource;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * Per-draw vertex attributes — the GL&nbsp;2.x / ES&nbsp;2.0 drawing model, named for the
 * {@code glVertexAttrib*} function family this class is home to: {@code glVertexAttribPointer},
 * {@code glEnableVertexAttribArray}/{@code glDisableVertexAttribArray}, and the
 * {@code glVertexAttrib1f..4f} current-value setters behind
 * {@linkplain #constant3f constant attributes}. Pointers are (re)applied at <em>every</em> draw,
 * and each composed {@link VertexSource} independently supplies its own. <b>All GL work lives here</b> — the
 * sources themselves are pure data: a {@link GLBuffer} source (which retains a full recording
 * from its {@code bufferData} handoff) is bound and pointered by byte <em>offset</em>; a
 * {@link VertexData} source is pointered into its live <em>client memory</em>; freely mixed:
 * <pre>
 *   GLBuffer   cornerBuf = new GLBuffer().bufferData(corners, GLBuffer.Usage.STATIC_DRAW);
 *   VertexData colors    = new VertexData();
 *   GLVertexAttrib mesh = new GLVertexAttrib(cornerBuf, colors);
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
public class GLVertexAttrib implements GLDrawable {

    /** The composed sources, applied in order at every draw. */
    protected final VertexSource[] sources;
    /** The element (index) buffer used by {@link #drawElements(int)}, or {@code null}. */
    protected GLBuffer elements = null;

    /** Composes the given sources — any mix of {@link GLBuffer} and {@link VertexData} (or your own {@link VertexSource}). */
    public GLVertexAttrib(VertexSource... sources) {
        this.sources = sources.clone();
    }

    /**
     * Uses this element (index) buffer for {@link #drawElements(int)}. Its retained recording
     * (count/index type from the {@code bufferData} handoff) drives the {@link #drawElements(int)}
     * convenience; a raw-bytes element buffer draws via {@link #drawElements(int, int, int)}.
     */
    public GLVertexAttrib elementArrayBuffer(GLBuffer elements) {
        this.elements = elements;
        return this;
    }

    //////////////////// CONSTANT ATTRIBUTES (one value for every vertex) //////////////////////////
    // GL's designed mechanism for "all vertices share this value": with the attribute's array
    // DISABLED, every vertex reads the current generic attribute value (glVertexAttrib*f) — the
    // direct descendant of immediate mode's glColor3f-before-glBegin. Note: stride 0 does NOT do
    // this — the spec defines stride 0 as "tightly packed".

    /** All vertices read this single float for {@code attrib} — re-applied at every draw; re-registering updates the value (no allocation). */
    public GLVertexAttrib constant1f(GLAttrib attrib, double x) { return constant(attrib, 1, x, 0, 0, 1); }
    /** All vertices read these two floats for {@code attrib} — re-applied at every draw; re-registering updates the value (no allocation). */
    public GLVertexAttrib constant2f(GLAttrib attrib, double x, double y) { return constant(attrib, 2, x, y, 0, 1); }
    /** All vertices read these three floats for {@code attrib} — re-applied at every draw; re-registering updates the value (no allocation). */
    public GLVertexAttrib constant3f(GLAttrib attrib, double x, double y, double z) { return constant(attrib, 3, x, y, z, 1); }
    /** All vertices read these four floats for {@code attrib} — re-applied at every draw; re-registering updates the value (no allocation). */
    public GLVertexAttrib constant4f(GLAttrib attrib, double x, double y, double z, double w) { return constant(attrib, 4, x, y, z, w); }

    //array forms — the value is COPIED at registration (glVertexAttrib*fv semantics: read at call)
    /** All vertices read one float for {@code attrib}, copied from {@code v[0]} at registration. */
    public GLVertexAttrib constant1fv(GLAttrib attrib, float... v) { require(v.length, 1); return constant(attrib, 1, v[0], 0, 0, 1); }
    /** All vertices read two floats for {@code attrib}, copied from {@code v[0..1]} at registration. */
    public GLVertexAttrib constant2fv(GLAttrib attrib, float... v) { require(v.length, 2); return constant(attrib, 2, v[0], v[1], 0, 1); }
    /** All vertices read three floats for {@code attrib}, copied from {@code v[0..2]} at registration. */
    public GLVertexAttrib constant3fv(GLAttrib attrib, float... v) { require(v.length, 3); return constant(attrib, 3, v[0], v[1], v[2], 1); }
    /** All vertices read four floats for {@code attrib}, copied from {@code v[0..3]} at registration. */
    public GLVertexAttrib constant4fv(GLAttrib attrib, float... v) { require(v.length, 4); return constant(attrib, 4, v[0], v[1], v[2], v[3]); }

    //normalized unsigned bytes — ES 2.0 only has float current-value setters, so these normalize
    //to [0,1] floats at registration: exactly what a normalized ubyte array delivers to the shader
    /** All vertices read this normalized unsigned byte ({@code 0..255} → {@code [0,1]}) for {@code attrib}. */
    public GLVertexAttrib constant1ub(GLAttrib attrib, int x) { return constant(attrib, 1, ub(x), 0, 0, 1); }
    /** All vertices read these two normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code attrib}. */
    public GLVertexAttrib constant2ub(GLAttrib attrib, int x, int y) { return constant(attrib, 2, ub(x), ub(y), 0, 1); }
    /** All vertices read these three normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code attrib}. */
    public GLVertexAttrib constant3ub(GLAttrib attrib, int x, int y, int z) { return constant(attrib, 3, ub(x), ub(y), ub(z), 1); }
    /** All vertices read these four normalized unsigned bytes ({@code 0..255} → {@code [0,1]}) for {@code attrib}. */
    public GLVertexAttrib constant4ub(GLAttrib attrib, int x, int y, int z, int w) { return constant(attrib, 4, ub(x), ub(y), ub(z), ub(w)); }

    /** All vertices read one normalized unsigned byte for {@code attrib}, copied from {@code v[0]} at registration. */
    public GLVertexAttrib constant1ubv(GLAttrib attrib, byte... v) { require(v.length, 1); return constant(attrib, 1, ub(v[0]), 0, 0, 1); }
    /** All vertices read two normalized unsigned bytes for {@code attrib}, copied from {@code v[0..1]} at registration. */
    public GLVertexAttrib constant2ubv(GLAttrib attrib, byte... v) { require(v.length, 2); return constant(attrib, 2, ub(v[0]), ub(v[1]), 0, 1); }
    /** All vertices read three normalized unsigned bytes for {@code attrib}, copied from {@code v[0..2]} at registration. */
    public GLVertexAttrib constant3ubv(GLAttrib attrib, byte... v) { require(v.length, 3); return constant(attrib, 3, ub(v[0]), ub(v[1]), ub(v[2]), 1); }
    /** All vertices read four normalized unsigned bytes for {@code attrib}, copied from {@code v[0..3]} at registration. */
    public GLVertexAttrib constant4ubv(GLAttrib attrib, byte... v) { require(v.length, 4); return constant(attrib, 4, ub(v[0]), ub(v[1]), ub(v[2]), ub(v[3])); }

    private static void require(int length, int dim) {
        if (length < dim)
            throw new IllegalArgumentException("a " + dim + "-component constant needs " + dim + " array elements, got " + length);
    }

    private static float ub(int x) { return (x & 0xFF) / 255f; }

    private static class Constant { GLAttrib attrib; int dim; float x, y, z, w; }

    private final Constant[] constants = VertexData.fill(new Constant[VertexData.MAX_ATTRIBS], Constant::new);
    private int constantCount = 0;

    private GLVertexAttrib constant(GLAttrib attrib, int dim, double x, double y, double z, double w) {
        Constant slot = null;
        for (int i = 0; i < constantCount && slot == null; i++)
            if (constants[i].attrib == attrib) slot = constants[i]; // re-registration updates in place

        if (slot == null) slot = constants[constantCount++];

        slot.attrib = attrib; slot.dim = dim;
        slot.x = (float) x; slot.y = (float) y; slot.z = (float) z; slot.w = (float) w;
        return this;
    }

    /**
     * Applies every registered constant: disables the attribute's array (a lingering enable from
     * elsewhere would override the constant — GL reads the current value only while the array is
     * disabled) and sets the current generic attribute value. If one of this composition's own
     * sources supplies the same attribute, the enabled array wins, exactly as in raw GL.
     */
    protected void applyConstants() {
        for (int i = 0; i < constantCount; i++) {
            Constant c = constants[i];
            glDisableVertexAttribArray(c.attrib.location);
            switch (c.dim) {
                case 1: glVertexAttrib1f(c.attrib.location, c.x); break;
                case 2: glVertexAttrib2f(c.attrib.location, c.x, c.y); break;
                case 3: glVertexAttrib3f(c.attrib.location, c.x, c.y, c.z); break;
                case 4: glVertexAttrib4f(c.attrib.location, c.x, c.y, c.z, c.w); break;
            }
        }
    }

    int registeredConstants() { return constantCount; }

    //////////////////// DRAWING (pointers applied per draw) //////////////////////////////////////

    /** Applies all pointers and draws the composition's complete vertices (min over the sources, live). */
    @Override
    public GLVertexAttrib drawArrays(int mode) {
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
    public GLVertexAttrib drawArrays(int mode, int first, int count) {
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
    public GLVertexAttrib drawElements(int mode) {
        requireElements();
        return drawElements(mode, elements.stagedElementCount(), elements.stagedElementType());
    }

    /** Applies all pointers, binds the configured element buffer, and invokes glDrawElements explicitly. */
    @Override
    public GLVertexAttrib drawElements(int mode, int count, int type) {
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
    public GLVertexAttrib drawElements(int mode, ElementSource indices) {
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

        applyConstants(); //after the sources: an array enabled for the same attribute wins, as in raw GL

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
