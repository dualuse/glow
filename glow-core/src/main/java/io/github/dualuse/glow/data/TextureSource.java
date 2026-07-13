package io.github.dualuse.glow.data;

import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;

import java.nio.ByteBuffer;

/**
 * A CPU-side provider of pixel data, decoupled from any GL texture object. A {@link io.github.dualuse.glow.GLTexture}
 * pulls from a {@code TextureSource} during (possibly partial, streamed) uploads by asking it to
 * {@link #grab} a sub-rectangle into a transfer buffer.
 * <p>
 * Keeping the data source separate from the GPU object is deliberate: the same source can feed
 * different textures, be {@link #crop cropped} for resumable streaming, or be backed by anything
 * from an {@code int[]} to a decoded image or a live stream.
 */
public interface TextureSource {
	/**
	 * Copies the given sub-rectangle of this source into {@code to}, packing each row to
	 * {@code bytesPerLine}, and returns the buffer written to (which may or may not be {@code to}).
	 * <p>
	 * <b>Position/limit contract:</b> the returned buffer comes back <em>unflipped</em> — the
	 * payload occupies it from index {@code 0} to its {@code position}, which sits at the end of
	 * the written bytes. The caller ({@code GLTexture}) flips it before handing it to GL; a source
	 * returning an already-flipped, read-ready buffer (position {@code 0}) would be silently
	 * truncated to a zero-byte upload by that flip. The buffer must also be a <em>direct</em> NIO
	 * buffer — it goes straight into {@code glTexImage2D}/{@code glTexSubImage2D}.
	 */
	ByteBuffer grab(int x, int y, int width, int height, ByteBuffer to, int bytesPerLine);
	
	/** @return the source image width in pixels */
	int getTextureWidth();
	/** @return the source image height in pixels */
	int getTextureHeight();
	/** @return bytes per pixel of the client data */
	int getPixelStride();
    /** @return bytes per source scanline */
    int getScanlineStride();

	/** @return the GL pixel format of the client data */
	PixelType getFormat();
	/** @return the GL component type of the client data */
	ComponentType getType(); //enum!!
	
	//////////////////////////////////////////////
	
	//public void close();

	default TextureSource crop(int cropX, int cropY, int cropWidth, int cropHeight) {
		TextureSource src = this;
		return new TextureSource() {
			public ByteBuffer grab(int x, int y, int width, int height, ByteBuffer to, int bytesPerLine) {
				return src.grab(cropX+x, cropY+y, width, height, to, bytesPerLine);
			}

			public int getTextureWidth() { return cropWidth; }
			public int getTextureHeight() { return cropHeight; }
			public int getPixelStride() { return src.getPixelStride(); }
            public int getScanlineStride() { return src.getScanlineStride(); }

			public PixelType getFormat() { return src.getFormat(); }
			public ComponentType getType() { return src.getType(); }
		};
	}
}
