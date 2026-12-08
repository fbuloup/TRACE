package fr.univamu.ism.trace.bench;

/**
 * CRC-8 (polynomial 0x07, initial value 0x00, no reflection, no final XOR), table driven.
 * The ADbasic bench program builds exactly the same table in its Init: section.
 */
public final class Crc8 {

	private static final int[] TABLE = new int[256];

	static {
		for (int i = 0; i < 256; i++) {
			int crc = i;
			for (int bit = 0; bit < 8; bit++) {
				crc = (crc & 0x80) != 0 ? ((crc << 1) ^ 0x07) & 0xFF : (crc << 1) & 0xFF;
			}
			TABLE[i] = crc;
		}
	}

	private Crc8() {
	}

	/** Updates a running CRC with one byte (0..255). */
	public static int update(int crc, int value) {
		return TABLE[(crc ^ value) & 0xFF];
	}

	/** CRC of {@code length} bytes of {@code data} starting at {@code offset}. */
	public static int compute(byte[] data, int offset, int length) {
		int crc = 0;
		for (int i = offset; i < offset + length; i++) {
			crc = update(crc, data[i] & 0xFF);
		}
		return crc;
	}
}
