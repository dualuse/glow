package io.github.dualuse.glow;

import io.github.dualuse.glow.data.ElementSource;
import io.github.dualuse.glow.data.IndexWriter;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static io.github.dualuse.glow.GLConstants.*;
import static java.nio.ByteBuffer.allocateDirect;
import static java.nio.ByteOrder.nativeOrder;

/**
 * The fluent index recorder for indexed-face drawing — the element-side sibling of
 * {@link VertexData}.
 * <p>
 * Faces are recorded through the {@link IndexWriter} sugar ({@code face}, {@code quad},
 * {@code polygon}, raw {@code index}) and packed on demand with the <b>index type chosen
 * automatically</b> from the largest recorded index: {@code GL_UNSIGNED_SHORT} while every index
 * fits 16 bits, {@code GL_UNSIGNED_INT} beyond. ({@code GL_UNSIGNED_BYTE} is deliberately never
 * chosen — byte indices are a slow path on modern hardware.)
 * <pre>
 *   ElementData faces = new ElementData()
 *       .quad(0, 1, 2, 3)
 *       .quad(4, 5, 6, 7);
 *
 *   mesh.drawElements(GL_TRIANGLES, faces);            // client-side, GL 2.x style
 *   // — or upload once and draw from a VAO, core-profile style:
 *   GLBuffer ebo = new GLBuffer().bufferData(faces, GLBuffer.Usage.STATIC_DRAW);
 *   vao.elementArrayBuffer(ebo).drawElements(GL_TRIANGLES); // the ebo retained count + index type
 * </pre>
 * Like {@code VertexData}, this is a <b>pure data holder</b> — no GL call anywhere: recording is
 * pure CPU work, the packed buffer is (re)built lazily when {@link #data()} is asked for and
 * cached until the next write, and drawing is the business of the composition classes
 * ({@code GLVertexAttrib} and friends).
 */
public class ElementData implements IndexWriter<ElementData>, ElementSource {
    private static final int INITIAL = 64, GROWTH_FACTOR = 2;

    private int[] indices = new int[INITIAL];
    private int count = 0;
    private int max = -1;

    private ByteBuffer packed = null; // lazily (re)built cache of the packed indices

    /** Creates an empty index recorder. */
    public ElementData() { }
    /** Creates a recorder pre-filled with the given indices. */
    public ElementData(int... indices) { index(indices); }

    /** Appends raw indices verbatim (the {@link IndexWriter} fundamental). */
    @Override
    public ElementData index(int... ix) {
        for (int i : ix) //validate before mutating: a rejected call must leave the recording untouched
            if (i < 0) throw new IllegalArgumentException("negative vertex index "+i+" — GL indices are unsigned and would silently pack as a huge value");

        if (count + ix.length > indices.length)
            indices = Arrays.copyOf(indices, Math.max(indices.length * GROWTH_FACTOR, count + ix.length));

        for (int i : ix) {
            indices[count++] = i;
            if (i > max) max = i;
        }

        packed = null;
        return this;
    }

    /** Clears all recorded indices. */
    public ElementData reset() {
        count = 0;
        max = -1;
        packed = null;
        return this;
    }

    //////////////////// ElementSource ////////////////////////////////////////////////////////////

    /** @return the number of recorded indices */
    @Override public int count() { return count; }

    /** @return the automatically selected GL index type for the recorded range */
    @Override public int type() { return max <= 0xFFFF ? GL_UNSIGNED_SHORT : GL_UNSIGNED_INT; }

    /** @return a read-only view of the indices packed as {@link #type()} (position 0, limit = byte size) */
    @Override
    public ByteBuffer data() {
        if (packed == null) {
            final int type = type();
            packed = allocateDirect(count * (type == GL_UNSIGNED_SHORT ? Short.BYTES : Integer.BYTES)).order(nativeOrder());

            if (type == GL_UNSIGNED_SHORT)
                for (int i = 0; i < count; i++) packed.putShort((short) indices[i]);
            else
                for (int i = 0; i < count; i++) packed.putInt(indices[i]);

            packed.flip();
        }

        return packed.asReadOnlyBuffer().order(packed.order()); // actually read-only — and the view resets byte order: restore it
    }
}
