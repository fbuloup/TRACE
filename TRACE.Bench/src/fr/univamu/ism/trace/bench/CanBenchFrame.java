package fr.univamu.ism.trace.bench;

/**
 * CAN bench frame : 8 data bytes, standard 11 bits identifier.
 * <ul>
 * <li>bytes 0..3 : sequence number of this identifier (32 bits, big endian), incremented by one
 * for each frame sent with this identifier ;</li>
 * <li>bytes 4..7 : sender time in microseconds (32 low bits, big endian).</li>
 * </ul>
 */
public final class CanBenchFrame {

	public static final int LENGTH = 8;
	/** Worst case length of a standard data frame with 8 bytes, bit stuffing included, plus interframe space (bits). */
	public static final int WORST_CASE_BITS = 135;
	/** Same frame without any stuffing bit (bits). */
	public static final int BEST_CASE_BITS = 111;

	private CanBenchFrame() {
	}

	public static void encode(byte[] data, long sequence, long senderMicros) {
		data[0] = (byte) (sequence >>> 24);
		data[1] = (byte) (sequence >>> 16);
		data[2] = (byte) (sequence >>> 8);
		data[3] = (byte) sequence;
		data[4] = (byte) (senderMicros >>> 24);
		data[5] = (byte) (senderMicros >>> 16);
		data[6] = (byte) (senderMicros >>> 8);
		data[7] = (byte) senderMicros;
	}

	public static long sequence(byte[] data) {
		return ((data[0] & 0xFFL) << 24) | ((data[1] & 0xFFL) << 16) | ((data[2] & 0xFFL) << 8) | (data[3] & 0xFFL);
	}
}
