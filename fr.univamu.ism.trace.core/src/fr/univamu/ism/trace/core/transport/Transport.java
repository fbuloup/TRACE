package fr.univamu.ism.trace.core.transport;

import java.io.IOException;

import fr.univamu.ism.trace.core.model.Sample;

/**
 * Sends samples to the ADwin system over a physical link. A transport is used
 * by a single writer thread.
 */
public interface Transport extends AutoCloseable {

	TransportKind kind();

	void open() throws IOException;

	/**
	 * Encodes the sample with the transport protocol and writes it.
	 */
	void send(Sample sample) throws IOException;

	TransportStatistics statistics();

	@Override
	void close();
}
