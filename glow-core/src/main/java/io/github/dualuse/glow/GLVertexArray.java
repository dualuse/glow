package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;

import static io.github.dualuse.glow.GLMethods.*;
import static io.github.dualuse.glow.GLConstants.*;

/**
 * A wrapped OpenGL vertex array object (VAO) — the GL&nbsp;3.x / ES&nbsp;3.x way of remembering
 * vertex attribute pointers and the element buffer binding.
 * <p>
 * Constructing a {@code GLVertexArray} is the commitment to VBOs: the constructor accepts only
 * {@link GLBuffer}s (a real VAO cannot hold client-memory pointers). The first
 * {@link #bindVertexArray()} <b>captures once</b> — each buffer's retained handoff layout as
 * offset pointers, plus the {@link #elementArrayBuffer element buffer} binding — exactly when raw
 * GL would capture the state; every later bind or draw just binds the VAO:
 * <pre>
 *   VertexData triangle = new VertexData()
 *       .attrib2f(position, -0.6, -0.6).attrib3f(color, 1, 0, 0)
 *       .attrib2f(position,  0.6, -0.6).attrib3f(color, 0, 1, 0)
 *       .attrib2f(position,  0.0,  0.6).attrib3f(color, 0, 0, 1);
 *
 *   GLBuffer vbo      = new GLBuffer().bufferData(triangle, GLBuffer.Usage.STATIC_DRAW);
 *   GLVertexArray vao = new GLVertexArray(vbo);   // layout + count ride along in the vbo
 *   triangle.reset();                             // safe: the handoff copied everything
 *
 *   // per frame:
 *   program.useProgram();
 *   vao.drawArrays(GL_TRIANGLES);
 * </pre>
 * On contexts without VAOs (GL&nbsp;2.x / ES&nbsp;2.0), use the superclass
 * {@link GLVertexAttribPointers} — the same buffers compose either way; which one is legal on
 * your context is your contract with GL, not enforced by Glow. Exotic layouts remain raw-GL
 * territory: bind the VAO first, then issue plain {@code glVertexAttribPointer} calls — the bound
 * VAO captures them naturally.
 * <p>
 * As in raw OpenGL, attribute <em>locations</em> must be resolved before the pointers are
 * captured: use the program once ({@link GLProgram#useProgram()}) before the VAO's first bind.
 * Glow deliberately does not reorder this for you — no hidden magic, the GL rules you know apply.
 */
public class GLVertexArray extends GLVertexAttribPointers {
    private static final int UNINITIALIZED = -1;

    private final int[] name = { UNINITIALIZED };
    private boolean captured = false;
    private int vertexCount = 0;                                   // snapshot at capture time
    private int elementCount = 0, elementType = GL_UNSIGNED_SHORT; // snapshot at capture time

    /** Creates a VAO over VBOs only — each buffer's retained handoff layout is captured at first bind. */
    public GLVertexArray(GLBuffer... buffers) {
        super(buffers);
    }

    /** @return this VAO's GL name, generating it lazily on first access. */
    public int get() {
        if (name[0] == UNINITIALIZED)
            glGenVertexArrays(1, name, 0);

        return name[0];
    }

    /**
     * Binds this vertex array (generating it lazily) and, on the first bind, captures the
     * composition: every buffer's pointers and the element buffer binding — leaves it bound.
     */
    public GLVertexArray bindVertexArray() {
        glBindVertexArray(get());

        if (!captured) {
            vertexCount = bindSources();  // offset pointers — captured into the bound VAO
            if (elements != null) {
                elements.bindBuffer(GLBuffer.Target.ELEMENT_ARRAY_BUFFER); // captured EBO binding (flushes its upload)
                elementCount = elements.stagedElementCount();
                elementType = elements.stagedElementType();
            }
            captured = true;
        }
        return this;
    }

    @Override
    public GLVertexArray elementArrayBuffer(GLBuffer elements) {
        super.elementArrayBuffer(elements);
        return this;
    }

    //////////////////// DRAWING (the VAO remembers — no per-draw re-pointering) //////////////////

    /** Binds (capturing on first use) and draws the captured vertex count. */
    @Override
    public GLVertexArray drawArrays(int mode) {
        bindVertexArray();
        glDrawArrays(mode, 0, vertexCount);
        return this;
    }

    /** Binds (capturing on first use) and invokes glDrawArrays. */
    @Override
    public GLVertexArray drawArrays(int mode, int first, int count) {
        bindVertexArray();
        glDrawArrays(mode, first, count);
        return this;
    }

    /** Binds (capturing on first use) and draws the captured element recording. */
    @Override
    public GLVertexArray drawElements(int mode) {
        bindVertexArray();
        glDrawElements(mode, elementCount, elementType, 0L);
        return this;
    }

    /** Binds (capturing on first use) and invokes glDrawElements from the captured element buffer. */
    @Override
    public GLVertexArray drawElements(int mode, int count, int type) {
        bindVertexArray();
        glDrawElements(mode, count, type, 0L);
        return this;
    }

    /**
     * Not on a VAO: client-memory indices need element buffer {@code 0}, and a bound VAO would
     * capture that unbind — clobbering its own element binding. Use an EBO
     * ({@link #elementArrayBuffer} + {@link #drawElements(int)}) or raw GL.
     */
    @Override
    public GLVertexArray drawElements(int mode, ElementSource indices) {
        throw new IllegalStateException("client-memory indices don't mix with a bound VAO — use an EBO (elementArrayBuffer + drawElements(mode)) or raw GL");
    }

    /**
     * Releases this wrapper (the same contract as every Glow wrapper's {@code delete()}): deletes
     * the GL name if generated and forgets the captured state — the wrapper is blank afterwards;
     * binding it again generates a fresh VAO and re-captures the composition. Call on the GL
     * thread, like every {@code glDelete*}.
     */
    public void delete() {
        if (name[0] != UNINITIALIZED) {
            glDeleteVertexArrays(1, name, 0);
            name[0] = UNINITIALIZED;
        }
        captured = false;
        vertexCount = elementCount = 0;
        elementType = GL_UNSIGNED_SHORT;
    }
}
