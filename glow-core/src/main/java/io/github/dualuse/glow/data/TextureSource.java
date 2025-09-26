package io.github.dualuse.glow.data;

import java.nio.ByteBuffer;

public interface TextureSource {
	ByteBuffer grab(int x, int y, int width, int height, ByteBuffer to, int bytesPerLine);
	
	int getTextureWidth();
	int getTextureHeight();
	int getBitsPerPixel();


	int getFormat(); //XXX enum!!!
	int getType(); //enum!!
	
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
			public int getBitsPerPixel() { return src.getBitsPerPixel(); }
			public int getFormat() { return src.getFormat(); }
			public int getType() { return src.getType(); }
		};
	}
}