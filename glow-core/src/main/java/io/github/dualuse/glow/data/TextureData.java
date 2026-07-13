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
	/** The source image size in pixels. */
	final public int width, height;
	/** The channel layout of the client data. */
	final public PixelType format;
	/** The per-component data type of the client data. */
	final public ComponentType type;
	/** Bytes per pixel of the client data. */
	final public int bytesPerPixel;

	/** Describes a client-side image: size, pixel stride, and GL format/type. */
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
