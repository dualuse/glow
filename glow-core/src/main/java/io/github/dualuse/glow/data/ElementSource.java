package io.github.dualuse.glow.data;

import java.nio.ByteBuffer;

/**
 * A CPU-side provider of element (index) data for indexed drawing — the index-side sibling of
 * {@link VertexSource}. Consumed by {@link io.github.dualuse.glow.GLBuffer#bufferData GLBuffer}
 * (upload into an {@code ELEMENT_ARRAY_BUFFER}) and by
 * {@link io.github.dualuse.glow.GLVertexArray GLVertexArray} ({@code glDrawElements} sugar) —
 * or drawn directly from client memory.
 */
public interface ElementSource {

	/** @return a read-only view of the packed index bytes, positioned at 0. */
	ByteBuffer data();

	/** @return the number of indices. */
	int count();

	/** @return the GL index type the data is packed as ({@code GL_UNSIGNED_SHORT} or {@code GL_UNSIGNED_INT}). */
	int type();
}