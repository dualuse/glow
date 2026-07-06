package io.github.dualuse.glow.data;

/**
 * Fluent recording of element (index) data — the index-side sibling of {@link VertexWriter}.
 * <p>
 * The single fundamental operation is {@link #index(int...)}; everything else is syntactic sugar
 * that expands common face definitions into plain {@code GL_TRIANGLES} indices: {@link #face} for
 * triangles, {@link #quad} for quadrilaterals (two triangles), {@link #polygon} for convex
 * polygon rims (a triangle fan, flattened). No state is kept between calls — each helper is a pure
 * expansion, so recorded data is exactly what you wrote.
 *
 * <pre>
 *   ElementData faces = new ElementData()
 *       .quad(0, 1, 2, 3)            // -&gt; 0,1,2  0,2,3
 *       .face(4, 5, 6)
 *       .polygon(7, 8, 9, 10, 11);   // fan around 7
 * </pre>
 *
 * @param <T> the concrete writer type, so chained calls keep their full API
 */
public interface IndexWriter<T extends IndexWriter<T>> {

	/** Appends raw indices verbatim. */
	T index(int... indices);

	/** Appends one triangle. */
	default T face(int a, int b, int c) { return index(a, b, c); }

	/** Appends one quadrilateral as two triangles: {@code abc}, {@code acd}. */
	default T quad(int a, int b, int c, int d) { return index(a, b, c, a, c, d); }

	/**
	 * Appends a convex polygon rim as a triangle fan around its first vertex —
	 * {@code (r0,r1,r2) (r0,r2,r3) ...} — flattened to plain triangles.
	 */
	default T polygon(int... rim) {
		final int n = Math.max(rim.length - 2, 0);
		final int[] triangles = new int[n * 3];
		for (int i = 0; i < n; i++) {
			triangles[i * 3] = rim[0];
			triangles[i * 3 + 1] = rim[i + 1];
			triangles[i * 3 + 2] = rim[i + 2];
		}
		return index(triangles);
	}
}