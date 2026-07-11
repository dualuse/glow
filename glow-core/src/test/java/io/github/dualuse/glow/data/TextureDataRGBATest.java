package io.github.dualuse.glow.data;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;

/** Verifies {@link TextureDataRGBA}'s pixel addressing (offset/scan) and {@code grab} semantics. */
public class TextureDataRGBATest {

    static ByteBuffer buffer(int bytes) {
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
    }

    @Test
    public void grabHonorsThePositionContract_payloadEndsAtPositionUnflipped() {
        TextureDataRGBA source = new TextureDataRGBA(2, 2, new int[]{ 1, 2, 3, 4 }, 0, 2);
        ByteBuffer target = buffer(64);

        ByteBuffer grabbed = source.grab(0, 0, 2, 2, target, 2 * Integer.BYTES);

        // the TextureSource contract: return unflipped, position at the end of the written
        // payload — GLTexture flips before upload, so a read-ready buffer would upload 0 bytes
        assertSame(target, grabbed);
        assertEquals(2 * 2 * Integer.BYTES, grabbed.position());
    }

    @Test
    public void fullWidthGrabIsVerbatim() {
        int[] rgba = { 1, 2, 3, 4 };                            // 2x2, scan == width
        TextureDataRGBA source = new TextureDataRGBA(2, 2, rgba, 0, 2);

        ByteBuffer grabbed = source.grab(0, 0, 2, 2, buffer(16), 8);
        grabbed.flip();

        assertEquals(16, grabbed.remaining());
        assertEquals(1, grabbed.getInt());
        assertEquals(2, grabbed.getInt());
        assertEquals(3, grabbed.getInt());
        assertEquals(4, grabbed.getInt());
    }

    @Test
    public void scanAndOffsetAddressSubImages() {
        // a 2x2 view into a 4x4 backing array, starting at pixel (1,1)
        int[] backing = new int[16];
        for (int i = 0; i < 16; i++) backing[i] = i;

        TextureDataRGBA source = new TextureDataRGBA(2, 2, backing, 1 + 1 * 4, 4);

        ByteBuffer grabbed = source.grab(0, 0, 2, 2, buffer(16), 8);
        grabbed.flip();

        assertEquals(5, grabbed.getInt());   // (1,1)
        assertEquals(6, grabbed.getInt());   // (2,1)
        assertEquals(9, grabbed.getInt());   // (1,2)
        assertEquals(10, grabbed.getInt());  // (2,2)
    }

    @Test
    public void cropComposesAddressing() {
        int[] backing = new int[16];
        for (int i = 0; i < 16; i++) backing[i] = i;

        TextureSource cropped = new TextureDataRGBA(4, 4, backing, 0, 4).crop(2, 2, 2, 2);

        assertEquals(2, cropped.getTextureWidth());
        assertEquals(2, cropped.getTextureHeight());

        ByteBuffer grabbed = cropped.grab(0, 0, 2, 2, buffer(16), 8);
        grabbed.flip();

        assertEquals(10, grabbed.getInt());  // (2,2)
        assertEquals(11, grabbed.getInt());  // (3,2)
        assertEquals(14, grabbed.getInt());  // (2,3)
        assertEquals(15, grabbed.getInt());  // (3,3)
    }
}