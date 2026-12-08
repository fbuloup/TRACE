package fr.univamu.ism.trace.core.source;

/**
 * A data source (Codamotion, Optitrack, XSens or time stamp generator). Each
 * source runs in its own thread between {@link #start(SampleListener)} and
 * {@link #stop()}.
 */
public interface Source {

	SourceKind kind();

	/**
	 * Connects to the device if needed and starts producing samples.
	 */
	void start(SampleListener listener) throws Exception;

	/**
	 * Stops producing samples and releases the device. Must be idempotent.
	 */
	void stop();
}
