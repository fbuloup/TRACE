package fr.univamu.ism.trace.bench;

/**
 * RS485 bench packet : {@code [SYNC 0xA5][TYPE][LEN][SEQ][payload : LEN bytes][CRC-8]}.
 * <ul>
 * <li>TYPE is {@link #BENCH_TYPE} for the bench.</li>
 * <li>SEQ is an 8 bits counter incremented by one for each packet.</li>
 * <li>CRC-8 ({@link Crc8}) covers TYPE, LEN, SEQ and the payload (not SYNC).</li>
 * <li>Payload bytes 0..3 : sender time in microseconds (32 low bits, big endian), then a
 * test pattern {@code (index + SEQ) & 0xFF}.</li>
 * </ul>
 */
public final class Rs485BenchPacket {

	public static final int SYNC = 0xA5;
	public static final int BENCH_TYPE = 0x7E;
	/** SYNC + TYPE + LEN + SEQ + CRC. */
	public static final int OVERHEAD = 5;
	public static final int MIN_PAYLOAD = 4;
	/** Must be the same value as MAX_PAYLOAD in TraceBench_RS485_GoldII.bas. */
	public static final int MAX_PAYLOAD = 250;

	private Rs485BenchPacket() {
	}

	public static int size(int payloadLength) {
		return payloadLength + OVERHEAD;
	}

	/** Writes one packet in {@code buffer} at {@code offset} and returns the number of bytes written. */
	public static int encode(byte[] buffer, int offset, int sequence, int payloadLength, long senderMicros) {
		if (payloadLength < MIN_PAYLOAD || payloadLength > MAX_PAYLOAD) {
			throw new IllegalArgumentException("Payload length must be in [" + MIN_PAYLOAD + ", " + MAX_PAYLOAD + "] : " + payloadLength);
		}
		int seq = sequence & 0xFF;
		int i = offset;
		buffer[i++] = (byte) SYNC;
		buffer[i++] = (byte) BENCH_TYPE;
		buffer[i++] = (byte) payloadLength;
		buffer[i++] = (byte) seq;
		buffer[i++] = (byte) (senderMicros >>> 24);
		buffer[i++] = (byte) (senderMicros >>> 16);
		buffer[i++] = (byte) (senderMicros >>> 8);
		buffer[i++] = (byte) senderMicros;
		for (int k = MIN_PAYLOAD; k < payloadLength; k++) {
			buffer[i++] = (byte) (k + seq);
		}
		buffer[i] = (byte) Crc8.compute(buffer, offset + 1, payloadLength + 3);
		return payloadLength + OVERHEAD;
	}
}
