package io.github.dualuse.glow.data;

import org.junit.Test;

import static org.junit.Assert.*;

/** Verifies the {@link FlowControl} upload-budget strategies. */
public class FlowControlTest {

    @Test
    public void limitCapsEveryAllocation() {
        FlowControl.Limit limit = new FlowControl.Limit(100);

        assertEquals(100, limit.allocate(500), 0);
        assertEquals(100, limit.allocate(100), 0);
        assertEquals(42, limit.allocate(42), 0);
    }

    @Test
    public void gateDepletesAndRefills() {
        FlowControl.Gate gate = new FlowControl.Gate(10);

        assertEquals(4, gate.allocate(4), 0);   // 6 left
        assertEquals(6, gate.allocate(10), 0);  // depleted
        assertEquals(0, gate.allocate(5), 0);

        gate.permit(3);
        assertEquals(3, gate.allocate(5), 0);
        assertEquals(0, gate.allocate(1), 0);
    }

    @Test
    public void bandwidthStartsEmptyAndAccumulates() throws InterruptedException {
        FlowControl bandwidth = new FlowControl.Bandwidth(1_000_000_000); // 1 GB/s

        assertEquals(0, bandwidth.allocate(1000), 0);  // no time elapsed yet

        Thread.sleep(20);                              // ~20ms at 1GB/s ≈ 20MB of permits
        assertTrue("permits should accumulate over time", bandwidth.allocate(1000) > 0);
    }

    @Test
    public void bandwidthEventuallyGrantsRequestsSmallerThanTheMinBlock() throws InterruptedException {
        // a request below minBlockSize must not starve: it goes through in one block
        // as soon as the permits cover the whole (small) request
        FlowControl.Bandwidth bandwidth = new FlowControl.Bandwidth(1_000_000, 64 * 1024, 4 << 20);

        assertEquals("the explicit min/max constructor starts empty too", 0, bandwidth.allocate(32 * 1024), 0);

        Thread.sleep(50);                              // ~50 KB of permits at 1 MB/s — covers the 32 KB request
        assertEquals(32 * 1024, bandwidth.allocate(32 * 1024), 0);
    }

    @Test
    public void bandwidthHoldsBackUntilAMinimumBlockAccrues() throws InterruptedException {
        FlowControl.Bandwidth bandwidth = new FlowControl.Bandwidth(100_000, 50_000, 4 << 20); // 100 KB/s, 50 KB blocks

        assertEquals(0, bandwidth.allocate(1 << 20), 0);   // starts empty
        Thread.sleep(10);                                  // ~1 KB — far below the 50 KB minimum block
        assertEquals("below minBlockSize nothing is granted", 0, bandwidth.allocate(1 << 20), 0);

        Thread.sleep(600);                                 // ~60 KB — over the minimum now
        double granted = bandwidth.allocate(1 << 20);
        assertTrue("a block of at least minBlockSize is granted, was " + granted, granted >= 50_000);
    }

    @Test
    public void bandwidthNeverGrantsMoreThanTheMaxBlock() throws InterruptedException {
        FlowControl.Bandwidth bandwidth = new FlowControl.Bandwidth(10_000_000, 1, 8 * 1024); // plenty of flow, 8 KB blocks

        assertEquals(0, bandwidth.allocate(1 << 20), 0);   // starts empty — and starts the clock
        Thread.sleep(20);                                  // ~200 KB of permits — far over the block cap
        assertEquals(8 * 1024, bandwidth.allocate(1 << 20), 0);
        assertEquals("clamped permits are not lost", 8 * 1024, bandwidth.allocate(1 << 20), 0);
    }
}