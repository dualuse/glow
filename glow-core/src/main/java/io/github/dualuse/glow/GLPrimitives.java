package io.github.dualuse.glow;

/**
 * The full old-school {@code glBegin}/{@code glEnd} experience, rebuilt from regular Glow parts.
 * Classic immediate mode did three things at once, and this class reunites them:
 * <ol>
 *   <li><b>the primitive mode</b> — {@link #begin(int)} takes it (even {@code GL_QUADS} works
 *       where the context supports it: the mode is passed through, your contract with GL);</li>
 *   <li><b>a scoped specification that draws at the end</b> — {@code begin()} hands out the
 *       {@link PrimitivePainter}, whose {@link PrimitivePainter#end() end()} <em>is</em> the
 *       draw call;</li>
 *   <li><b>the fixed-function vertex vocabulary</b> — {@code vertex3f}, {@code color3f},
 *       {@code texCoord2f}, {@code normal3f}, mapped onto modern attributes via
 *       {@link #position(GLAttrib)}, {@link #color(GLAttrib)}, {@link #texCoord(GLAttrib)},
 *       {@link #normal(GLAttrib)}.</li>
 * </ol>
 * <pre>
 *   // one reusable definition: an explicit backing store + the classic-role mappings
 *   GLPrimitives gl = new GLPrimitives(new VertexData())
 *       .position(positionAttrib).color(colorAttrib);
 *
 *   // per frame, on the GL thread (locations resolved — useProgram first):
 *   program.useProgram();
 *   gl.begin(GL_TRIANGLES)
 *       .vertex2f(x0, y0).color3f(1, 0, 0)
 *       .vertex2f(x1, y1).color3f(0, 1, 0)
 *       .vertex2f(x2, y2).color3f(0, 0, 1)
 *       .end();                              // glEnd: draws NOW, returns this GLPrimitives
 * </pre>
 * Internally this is nothing exotic: it extends {@link GLVertexAttribPointers} as a single-source
 * composition over the given {@link VertexData}, which {@code begin()} resets and the painter
 * writes into; {@code end()} validates the painting (no mid-vertex endings) and issues the
 * inherited {@code drawArrays(mode)}. One pre-allocated {@link PrimitivePainter} is reused by
 * every {@code begin()} — steady-state painting allocates nothing. Unmapped classic roles throw
 * at the write; generic {@code attrib*} calls work alongside the classic vocabulary for any extra
 * attributes. Misuse of the scope throws: a second {@code begin()} while painting (a forgotten
 * {@code end()}), an {@code end()} without a {@code begin()}, writes outside the scope.
 */
public class GLPrimitives extends GLVertexAttribPointers {
    final VertexData store;                             // the explicit backing store — nothing secret
    GLAttrib position, color, texCoord, normal;         // the classic-role mappings (read by the painter)

    private final PrimitivePainter painter = new PrimitivePainter(this);
    private int mode;
    private boolean painting = false;

    /** Creates the primitives object over an explicit backing store, as a single-source composition. */
    public GLPrimitives(VertexData data) {
        super(data);
        this.store = data;
    }

    /** Maps the classic {@code glVertex*} role ({@code vertex2f/3f/4f}) onto a modern attribute. */
    public GLPrimitives position(GLAttrib attrib) { this.position = attrib; return this; }
    /** Maps the classic {@code glColor*} role ({@code color3f/4f}) onto a modern attribute. */
    public GLPrimitives color(GLAttrib attrib) { this.color = attrib; return this; }
    /** Maps the classic {@code glTexCoord*} role ({@code texCoord2f}) onto a modern attribute. */
    public GLPrimitives texCoord(GLAttrib attrib) { this.texCoord = attrib; return this; }
    /** Maps the classic {@code glNormal*} role ({@code normal3f}) onto a modern attribute. */
    public GLPrimitives normal(GLAttrib attrib) { this.normal = attrib; return this; }

    /**
     * The glBegin: resets the backing store, memorizes the primitive mode, and hands out the
     * painter — the {@link PrimitivePainter}'s {@code end()} draws and returns here for the next
     * {@code begin()}.
     */
    public PrimitivePainter begin(int mode) {
        if (painting)
            throw new IllegalStateException("already painting — end() first (or a forgotten end() last frame?)");

        store.reset();
        this.mode = mode;
        painting = true;
        return painter;
    }

    boolean painting() { return painting; }

    /** The glEnd, called by {@link PrimitivePainter#end()}: validates and draws the painting. */
    GLPrimitives endPainting() {
        if (!painting)
            throw new IllegalStateException("no painting in progress — begin(mode) first");

        painting = false;         // closed even if validation/draw throws: the next begin() starts clean
        store.requireRegular();   // ending mid-vertex is always a bug in immediate mode
        drawArrays(mode);         // inherited: pointers over the store, glDrawArrays — the draw
        return this;
    }
}
