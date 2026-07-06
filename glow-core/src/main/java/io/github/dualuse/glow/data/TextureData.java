package io.github.dualuse.glow.data;

import io.github.dualuse.glow.model.ComponentType;
import io.github.dualuse.glow.model.PixelType;

/**
 * Convenience base for {@link TextureSource} implementations backed by a fixed-size image:
 * carries the dimensions, the client-side {@link PixelType channel layout} and
 * {@link ComponentType component type}, and the pixel stride in bytes. Subclasses only need to
 * implement {@link #grab}.
 */
public abstract class TextureData implements TextureSource {
	final public int width, height;
	final public PixelType format;
	final public ComponentType type;
	final public int bytesPerPixel;

	protected TextureData(int width, int height, int bytesPerPixel, PixelType format, ComponentType type) {
		this.width = width;
		this.height = height;
		this.bytesPerPixel = bytesPerPixel;
		this.format = format;
		this.type = type;
	}

	@Override public int getTextureWidth() { return width; }
	@Override public int getTextureHeight() { return height; }
	@Override public int getPixelStride() { return bytesPerPixel; }
	@Override public int getScanlineStride() { return width * bytesPerPixel; }
	@Override public PixelType getFormat() { return format; }
	@Override public ComponentType getType() { return type; }
}