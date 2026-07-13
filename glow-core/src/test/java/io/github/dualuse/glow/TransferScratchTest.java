package io.github.dualuse.glow;

import org.junit.Test;

import java.nio.ByteBuffer;

import static org.junit.Assert.*;

/**
 * The per-thread texture upload scratch (M15): lazily allocated, grow-only, one per (GL) thread
 * with no lock — a GL thread is a heavyweight, long-lived thing, so its scratch lives and dies
 * with it. Outgrown buffers are dropped for the GC, never copied (scratch content does not
 * survive an upload).
 */
public class TransferScratchTest {

    @Test
    public void exactFitAndSmallerRequestsReuseTheBuffer() {
        ByteBuffer first = GLTexture.transferBuffer(4096);
        assertTrue(first.capacity() >= 4096);

        assertSame("an exact fit must not reallocate", first, GLTexture.transferBuffer(first.capacity()));
        assertSame(first, GLTexture.transferBuffer(16));
    }

    @Test
    public void outgrownBuffersAreReplacedNotCopied() {
        ByteBuffer small = GLTexture.transferBuffer(16);
        small.putInt(0xCAFEBABE);

        ByteBuffer grown = GLTexture.transferBuffer(small.capacity() + 1);
        assertNotSame("too small: reallocate, drop the old one to the GC", small, grown);
        assertTrue(grown.capacity() >= small.capacity() + 1);
        assertEquals("no stale bytes are copied over — fresh direct memory is zeroed", 0, grown.getInt(0));
    }

    @Test
    public void theScratchComesBackCleared() {
        GLTexture.transferBuffer(64).putLong(-1L).limit(8);

        ByteBuffer again = GLTexture.transferBuffer(64);
        assertEquals(0, again.position());
        assertEquals(again.capacity(), again.limit());
    }

    @Test
    public void eachThreadKeepsItsOwnScratch() throws InterruptedException {
        ByteBuffer mine = GLTexture.transferBuffer(64);

        ByteBuffer[] theirs = new ByteBuffer[1];
        Thread renderThread = new Thread(() -> theirs[0] = GLTexture.transferBuffer(64));
        renderThread.start();
        renderThread.join();

        assertNotSame("one scratch per thread — contexts on separate threads never share", mine, theirs[0]);
    }
}
