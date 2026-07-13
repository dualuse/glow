package io.github.dualuse.glow.data;

import io.github.dualuse.glow.GLAttrib;

import java.nio.ByteBuffer;

/**
 * A CPU-side provider of vertex data plus its memory layout, decoupled from any GL buffer object —
 * the vertex-side sibling of {@link TextureSource}.
 * <p>
 * A {@code VertexSource} is handed off to a {@link io.github.dualuse.glow.GLBuffer#bufferData
 * GLBuffer}, which copies the bytes <em>and</em> the layout/count into its own staging space —
 * a {@link io.github.dualuse.glow.GLVertexArray} then configures its attribute pointers from the
 * buffer alone, and the source is free to be reset and refilled. Or it is drawn directly from
 * client memory the GL&nbsp;2.x way, as {@link io.github.dualuse.glow.VertexData} does.
 */
public interface VertexSource {

	/** Visits one recorded attribute's memory layout; offsets/strides are in bytes. */
	interface Layout {
		/** One attribute's pointer description — the exact {@code glVertexAttribPointer} arguments. */
		void attrib(GLAttrib attrib, int dim, int type, boolean normalized, int stride, int offset);
	}

	/** @return a read-only view of the recorded interleaved vertex bytes, positioned at 0. */
	ByteBuffer data();

	/** @return the number of complete vertices (all attributes specified). */
	int count();

	/** Visits every recorded attribute's layout, in recording order. */
	void layout(Layout visitor);
}
