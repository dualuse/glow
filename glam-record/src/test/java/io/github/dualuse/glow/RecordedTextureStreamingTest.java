package io.github.dualuse.glow;

import io.github.dualuse.glow.data.FlowControl;
import io.github.dualuse.glow.data.TextureDataRGBA;
import io.github.dualuse.glow.model.StorageType;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * The bandwidth-throttled, resumable texture upload (Glow's one substantial inherited behaviour,
 * and per the release review the most complex — and least tested — code in the library): with the
 * recording provider, the exact {@code glTexImage2D}/{@code glTexSubImage2D} sequence across
 * flushes becomes assertable — line math, resumption offsets, starvation re-queueing.
 */
public class RecordedTextureStreamingTest {

    @Before public void resetRecorder() { GLRecorder.reset(); }

    /** A w×h RGBA source: 4 bytes per pixel, one int per texel. */
    static TextureDataRGBA source(int w, int h) {
        return new TextureDataRGBA(w, h, new int[w * h], 0, w);
    }

    @Test
    public void anUnlimitedUploadHappensInOneBlow() {
        new GLTexture()
                .texImage2D(0, StorageType.RGBA, source(4, 4))
                .bindTexture(GLTexture.Target.TEXTURE_2D);

        List<String> uploads = GLRecorder.calls("glTexImage2D");
        assertEquals(1, uploads.size());
        assertTrue("all 64 bytes in one glTexImage2D", uploads.get(0).endsWith("bytes:64)"));
        assertTrue("no streaming detour", GLRecorder.calls("glTexSubImage2D").isEmpty());
    }

    @Test
    public void aThrottledUploadStreamsLineExactlyAcrossBinds() {
        GLTexture texture = new GLTexture()
                .setFlow(requested -> Math.min(requested, 32))     // half the 64-byte image per flush
                .texImage2D(0, StorageType.RGBA, source(4, 4));

        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // flush 1: allocate + first two lines

        assertTrue("storage is allocated data-less up front",
                GLRecorder.calls("glTexImage2D").get(0).endsWith("null)"));
        List<String> subs = GLRecorder.calls("glTexSubImage2D");
        assertEquals(1, subs.size());
        assertTrue("lines 0-1: yOffset 0, height 2, 32 bytes — " + subs.get(0),
                subs.get(0).contains(",0,0,4,2,") && subs.get(0).endsWith("bytes:32)"));

        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // flush 2: the re-enqueued remainder

        subs = GLRecorder.calls("glTexSubImage2D");
        assertEquals(2, subs.size());
        assertTrue("lines 2-3 resume at yOffset 2 — " + subs.get(1),
                subs.get(1).contains(",0,0,2,4,2,") && subs.get(1).endsWith("bytes:32)"));

        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // flush 3: nothing left
        assertEquals("the queue is drained", 2, GLRecorder.calls("glTexSubImage2D").size());
        assertEquals(1, GLRecorder.calls("glTexImage2D").size());
    }

    @Test
    public void starvationAllocatesRequeuesAndRecovers() {
        FlowControl.Gate gate = new FlowControl.Gate(0);
        GLTexture texture = new GLTexture()
                .setFlow(gate)
                .texImage2D(0, StorageType.RGBA, source(4, 4));

        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // no permits: allocate storage, defer pixels
        assertTrue(GLRecorder.calls("glTexImage2D").get(0).endsWith("null)"));
        assertTrue(GLRecorder.calls("glTexSubImage2D").isEmpty());

        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // still starved: keeps waiting, no GL spam
        assertTrue(GLRecorder.calls("glTexSubImage2D").isEmpty());

        gate.permit(64);
        texture.bindTexture(GLTexture.Target.TEXTURE_2D);          // permits arrive: the whole image lands

        List<String> subs = GLRecorder.calls("glTexSubImage2D");
        assertEquals(1, subs.size());
        assertTrue("full 4×4 upload at origin — " + subs.get(0),
                subs.get(0).contains(",0,0,0,4,4,") && subs.get(0).endsWith("bytes:64)"));
    }

    @Test
    public void aSmallerSourceInitializesTheRequestedSizeAndUploadsASubimage() {
        new GLTexture()
                .texImage2D(0, StorageType.RGBA, 8, 8, source(4, 4))
                .bindTexture(GLTexture.Target.TEXTURE_2D);

        String allocation = GLRecorder.calls("glTexImage2D").get(0);
        assertTrue("the texture is sized 8×8, data-less — " + allocation,
                allocation.contains(",8,8,") && allocation.endsWith("null)"));
        String sub = GLRecorder.calls("glTexSubImage2D").get(0);
        assertTrue("the 4×4 source lands as a subimage — " + sub,
                sub.contains(",0,0,4,4,") && sub.endsWith("bytes:64)"));
    }
}
