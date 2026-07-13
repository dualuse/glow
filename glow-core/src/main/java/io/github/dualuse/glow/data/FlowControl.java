package io.github.dualuse.glow.data;

import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * A byte budget for GPU uploads — the strategy behind {@code GLTexture.setFlow(...)} streaming.
 * <p>
 * Every flush that wants to move data asks {@link #allocate(double)} for a number of bytes and is
 * granted some or all of them; whatever the budget refuses is re-enqueued by the caller and asked
 * for again on the next flush. That single method is enough to express one-shot caps, manually
 * refilled quotas, and continuous bandwidth limits — and to keep a large upload from stalling a
 * frame: at 60&nbsp;fps even a multi-GB/s bus only has a few MB of headroom per frame before the
 * frame rate pays for it.
 * <p>
 * Like everything in Glow this is opt-in and visible: the default flow control grants every
 * request in full.
 */
public interface FlowControl {

	/**
	 * Requests an upload budget.
	 *
	 * @param requested how many bytes the caller wants to move now
	 * @return how many bytes may actually be moved — between {@code 0} and {@code requested}
	 */
	double allocate(double requested);

	/** A fixed per-request cap: every allocation is granted, but never more than the limit at once. */
	static public class Limit implements FlowControl {
		/** The per-flush byte budget. */
		public double uploadLimit;

		/** @param batchlimit the fixed number of bytes allowed per flush */
		public Limit(double batchlimit) {
			this.uploadLimit = batchlimit;
		}

		public double allocate(double howmuch) {
			return min(uploadLimit,howmuch);
		}
	}

	/**
	 * A manually refilled quota: allocations drain a pool of permits, {@link #permit(int)} refills
	 * it — e.g. once per frame, or when the application decides bandwidth is available.
	 */
	static public class Gate implements FlowControl {
		private int permits = 0;
		/** @param permittedFlow the initial number of permitted bytes; extend with {@link #permit} */
		public Gate(int permittedFlow) { this.permits = permittedFlow; }

		/** Adds {@code howmuch} bytes to the pool of allocatable permits. */
		public void permit(int howmuch) {
			permits +=howmuch;
		}

		public double allocate(double howmuch) {
			double allocated = min(permits,howmuch);
			permits -= allocated;
			return allocated;
		}
	}

	/**
	 * A continuous bandwidth limit (bytes per second): permits accrue with wall-clock time and are
	 * spent by allocations, so uploads self-pace to the configured rate regardless of frame timing.
	 * <p>
	 * Sizing intuition: even with multiple GB/s of PCIe upload bandwidth, a 60&nbsp;Hz frame only
	 * has ~16&nbsp;ms — budgeting a few MB per frame (i.e. a few hundred MB/s) keeps texture
	 * streaming invisible; exceeding it shows up directly as dropped frames.
	 */
	static class Bandwidth implements FlowControl {
		/** Bytes per second, and the smallest/largest single allocation handed out per flush. */
		public int bandwidth, min, max;
		private double timestamp = 0;

		/**
		 * @param bytesPerSecond the sustained upload budget
		 * @param minBlockSize hold allocations back until this many bytes can go in one block —
		 *                     or the whole remaining request, if that is smaller — so slices never
		 *                     dribble and small requests cannot starve
		 * @param maxBlockSize never grant more than this in a single allocation
		 */
		public Bandwidth(int bytesPerSecond, int minBlockSize, int maxBlockSize) {
			this.bandwidth = bytesPerSecond;
			this.min = minBlockSize;
			this.max = maxBlockSize;
			this.timestamp = Double.POSITIVE_INFINITY; // starts empty, exactly like the 1-arg constructor
		}

		/** Starts empty (first allocation returns 0) and accrues permits from then on. */
		public Bandwidth(int bytesPerSecond) {
			this.bandwidth = bytesPerSecond;
			this.min = 1;
			this.max = Integer.MAX_VALUE;
			this.timestamp = Double.POSITIVE_INFINITY;
		}

		@Override
		public double allocate(double howmuch) {
			double now = System.nanoTime()/1e9;
			double permits = max( (now-timestamp)*bandwidth, 0);
			double affordable = min( permits, howmuch );

			// hold back until a worthwhile block can go at once: minBlockSize, or the whole
			// (smaller) request — comparing against the request keeps sub-min-block uploads
			// from waiting on permits they can never spend
			if (affordable <= 0 || affordable < min(this.min, howmuch)) {
				if (timestamp > now)
					timestamp = now;

				return 0;
			}

			double toBeSpent = min(affordable, this.max); //cap the block before charging, so clamped permits aren't lost
			double remaining = permits-toBeSpent; //toBeSpent can't be larger than permits, so its >= 0

			//set timestamp, such that another call to allocate would yield the remaining permits
			timestamp = now - remaining/bandwidth;

			return toBeSpent;
		}
	}
}
