package io.github.dualuse.glow.data;

import static java.lang.Math.max;
import static java.lang.Math.min;

public interface FlowControl {
	double allocate(double requested);

	static public class Limit implements FlowControl {
		public double uploadLimit;

		public Limit(double batchlimit) {
			this.uploadLimit = batchlimit;
		}

		public double allocate(double howmuch) {
			return min(uploadLimit,howmuch);
		}
	}
		
	static public class Gate implements FlowControl {
		private int permits = 0;
		public Gate(int permittedFlow) { this.permits = permittedFlow; }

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
	 * Constrained bandwith (volume per time).
	 *
	 * keep in mind, modern PCI Express has multiple GB/s in upload speed, which we cant use fully for texture upload
	 * so 1GB/s means 1000/60 = 16MB per frame (or 8MB per frame if you have a gamer's 120Hz display). 
	 * If exceeded, there will be frame rate drops. and couple of MB/s is nothing.
	 */
	static class Bandwidth implements FlowControl {
		public int bandwidth, min, max;
		private double timestamp = 0;

		public Bandwidth(int bytesPerSecond, int minBlockSize, int maxBlockSize) {
			this.bandwidth = bytesPerSecond;
			this.min = minBlockSize;
			this.max = maxBlockSize;
		}
		
		public Bandwidth(int bytesPerSecond) {
			this.bandwidth = bytesPerSecond;
			this.min = 1; // ~50% of a 256x256 tile, sounds like a reasonble number
			this.max = Integer.MAX_VALUE;
			this.timestamp = Double.POSITIVE_INFINITY;
		}
		
		@Override
		public double allocate(double howmuch) {
			double now = System.nanoTime()/1e9;
			double permits = max( (now-timestamp)*bandwidth, 0);
			double toBeSpent = min( permits, howmuch );
			
			if (toBeSpent <= min) {
				if (timestamp > now)
					timestamp = now;

				return 0;
			} else {
				double remaining = permits-toBeSpent; //toBeSpent can't be larger than permits, so its >= 0

				//set timestamp, such that another call to allocate would yield the remaining permits
				timestamp = now - remaining/bandwidth;

				return min(toBeSpent,max);
			}
		}
	}
}
