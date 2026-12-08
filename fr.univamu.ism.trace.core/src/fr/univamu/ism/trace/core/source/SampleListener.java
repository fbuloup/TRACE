package fr.univamu.ism.trace.core.source;

import fr.univamu.ism.trace.core.model.Sample;

/**
 * Receives the samples produced by a {@link Source}. Called from the source's
 * own thread : implementations must be thread safe and must not block.
 */
@FunctionalInterface
public interface SampleListener {

	void sampleAvailable(Sample sample);
}
