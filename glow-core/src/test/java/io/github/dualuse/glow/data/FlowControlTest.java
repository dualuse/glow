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
}