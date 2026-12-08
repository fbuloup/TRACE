package fr.univamu.ism.trace.bench;

import java.util.concurrent.locks.LockSupport;

/**
 * Paces a loop at a fixed frequency without cumulative drift : the deadline of period n is
 * {@code start + n * period}. The thread sleeps until 200 us before the deadline, then spins.
 */
public final class PeriodicClock {

	private static final long SPIN_NANOS = 200_000;

	private final long periodNanos;
	private final long startNanos;
	private long periods;
	private long lateness;

	public PeriodicClock(double frequency) {
		if (frequency <= 0) throw new IllegalArgumentException("Frequency must be > 0 : " + frequency);
		periodNanos = Math.round(1e9 / frequency);
		startNanos = System.nanoTime();
	}

	/** Waits for the next deadline. */
	public void awaitNextPeriod() {
		periods++;
		long deadline = startNanos + periods * periodNanos;
		long remaining;
		while ((remaining = deadline - System.nanoTime()) > SPIN_NANOS) {
			LockSupport.parkNanos(remaining - SPIN_NANOS);
		}
		while ((remaining = deadline - System.nanoTime()) > 0) {
			Thread.onSpinWait();
		}
		lateness = Math.max(lateness, -remaining);
	}

	/** Microseconds elapsed since the clock creation. */
	public long micros() {
		return (System.nanoTime() - startNanos) / 1000;
	}

	public double elapsedSeconds() {
		return (System.nanoTime() - startNanos) / 1e9;
	}

	/** Worst delay observed after a deadline (microseconds), then reset. */
	public long takeMaxLatenessMicros() {
		long value = lateness / 1000;
		lateness = 0;
		return value;
	}
}
