package io.github.dualuse.glow.data;

import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;

import java.nio.ByteBuffer;

/**
 * A {@link TextureSource} over a plain {@code int[]} of packed RGBA pixels (one {@code int} per
 * pixel), with an arbitrary {@code offset} into the array and a {@code scan} (row-to-row distance
 * in pixels) — the same addressing scheme as {@code java.awt.image.BufferedImage} rasters, so an
 * image's backing array can be wrapped without copying.
 */
public class TextureDataRGBA extends TextureData {

	/** The backing pixels, one packed int per texel. */
	public final int rgba[];
	/** Where the image starts in {@link #rgba}, and ints per scanline. */
	public final int offset, scan;

	/** Wraps a packed-int RGBA image (a sub-window of a larger scan is fine). */
	public TextureDataRGBA(int textureWidth, int textureHeight, int rgba[], int textureOffset, int textureScan) {
		super(textureWidth, textureHeight, Integer.BYTES, PixelType.RGBA, ComponentType.UNSIGNED_BYTE);

		this.rgba = rgba;
		this.offset = textureOffset;
		this.scan = textureScan;
	}

	@Override public int getScanlineStride() { return scan * Integer.BYTES; }

	public ByteBuffer grab(int startX, int startY, int width, int height, ByteBuffer buffer, int bytesPerLine) {
		final int start = buffer.position();
		int o = startX + startY * this.scan + this.offset;

		if (this.scan == this.width && this.width == width && width * Integer.BYTES == bytesPerLine)
			buffer.asIntBuffer().put(rgba, o, width * height); // contiguous rows: one bulk copy
		else
			for (int y = 0, p = start; y < height; y++, o += this.scan, p += bytesPerLine) {
				buffer.position(p);
				buffer.asIntBuffer().put(rgba, o, width);
			}

		buffer.position(start + height * bytesPerLine);
		return buffer;
	}

}
