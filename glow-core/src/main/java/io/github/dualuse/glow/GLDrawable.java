package io.github.dualuse.glow;

/**
 * Something that can be drawn — the {@code drawArrays}/{@code drawElements} surface shared by
 * every vertex-drawing strategy: {@link GLVertexAttribPointer} (pointers applied per draw, the
 * GL&nbsp;2.x / ES&nbsp;2.0 model) and {@link GLVertexArray} (a true VAO, captured once) are both
 * {@code GLDrawable}s that differ only in <em>how</em> the vertex sources reach the pipeline.
 * Hold this type where the strategy shouldn't matter:
 * <pre>
 *   GLDrawable mesh = coreProfile ? new GLVertexArray(vbo)
 *                                 : new GLVertexAttribPointer(vbo);
 *   // per frame:
 *   mesh.drawArrays(GL_TRIANGLES);
 * </pre>
 * (This is the draw-call surface — not to be confused with an EGL/GLX "drawable", which is a
 * render surface.)
 */
public interface GLDrawable {

    /** Draws the composition's complete vertices ({@code glDrawArrays} over all of them). */
    GLDrawable drawArrays(int mode);

    /** Invokes {@code glDrawArrays} with an explicit range. */
    GLDrawable drawArrays(int mode, int first, int count);

    /** Draws the configured element buffer's retained recording ({@code glDrawElements}). */
    GLDrawable drawElements(int mode);

    /** Invokes {@code glDrawElements} from the configured element buffer, explicitly. */
    GLDrawable drawElements(int mode, int count, int type);
}
