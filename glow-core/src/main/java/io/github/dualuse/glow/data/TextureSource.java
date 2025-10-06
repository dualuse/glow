package io.github.dualuse.glow.data;

import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;

import java.nio.ByteBuffer;

public interface TextureSource {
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