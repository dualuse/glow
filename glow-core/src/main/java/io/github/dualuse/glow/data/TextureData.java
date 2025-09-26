package io.github.dualuse.glow.data;

public abstract class TextureData implements TextureSource {
	final public int width, height;
	final public int format, type;
	final public int bitsPerPixel;
	
	TextureData(int width, int height, int bitsPerPixel, int format, int type) {
		this.width = width; 
		this.height = height;
		this.bitsPerPixel = bitsPerPixel;
		this.format = format;
		this.type = type;
	}
	
	@Override public int getTextureWidth() { return width; }
	@Override public int getTextureHeight() { return height; }
	@Override public int getBitsPerPixel() { return bitsPerPixel; }
	@Override public int getFormat() { return format; }
	@Override public int getType() { return type; }
}