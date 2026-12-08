package fr.univamu.ism.trace.core.transport;

/**
 * Counters of a transport since it was opened.
 *
 * @param sentMessages number of CAN frames or RS485 packets written
 * @param lostMessages number of messages that could not be written (output
 *                     buffer full, bus off...)
 * @param sentBytes    number of payload bytes written
 */
public record TransportStatistics(long sentMessages, long lostMessages, long sentBytes) {

	public static final TransportStatistics EMPTY = new TransportStatistics(0, 0, 0);
}
