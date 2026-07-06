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
	 */
	ByteBuffer grab(int x, int y, int width, int height, ByteBuffer to, int bytesPerLine);
	
	int getTextureWidth();
	int getTextureHeight();
	int getPixelStride();
    int getScanlineStride();

	PixelType getFormat(); //XXX enum!!!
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