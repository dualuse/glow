package io.github.dualuse.glow.data;

import java.nio.ByteBuffer;

import static io.github.dualuse.glow.GLConstants.GL_RGBA;
import static io.github.dualuse.glow.GLConstants.GL_UNSIGNED_BYTE;

public class TextureDataRGBA extends TextureData {

	public final int rgba[];
	public final int offset, scan;

	public TextureDataRGBA(int textureWidth, int textureHeight, int rgba[], int textureOffset, int textureScan) {
		super(textureWidth, textureHeight, 32, GL_RGBA, GL_UNSIGNED_BYTE);

		this.rgba = rgba;
		this.offset = textureOffset;
		this.scan = textureScan;
	}

	public ByteBuffer grab(int startX, int startY, int width, int height, ByteBuffer buffer, int bytesPerLine) {
		int o = startX + startY * this.height + this.offset;
		if (this.width == width && this.scan * 4 == bytesPerLine)
			buffer.asIntBuffer().put(rgba, this.offset, this.scan * height);
		else
			for (int y = 0, p = buffer.position(); y < height; y++, o += this.scan, p += bytesPerLine) {
				buffer.position(p);
				buffer.asIntBuffer().put(rgba, o, width);
			}

		buffer.position(buffer.position()+height*bytesPerLine);
		return buffer;
	}
	
}