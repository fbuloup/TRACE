package fr.univamu.ism.trace.core.model;

/**
 * A piece of data produced by a source and sent to the ADwin system.
 */
public sealed interface Sample permits MarkersFrame, ImuSample, TimeStampSample {

	/**
	 * @return the value of {@link System#nanoTime()} when the sample was
	 *         acquired by TRACE (used for statistics and latency measurements).
	 */
	long acquisitionNanoTime();
}
