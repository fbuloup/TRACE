package fr.univamu.ism.trace.bench;

/**
 * Java copy of the byte parser of TraceBench_RS485_GoldII.bas (same states, same counters).
 * It is used by the self test to check the packets produced by {@link Rs485BenchPacket}, and
 * documents the algorithm that runs on the ADwin T11 processor.
 */
public final class Rs485PacketDecoder {

	private static final int WAIT_SYNC = 0, TYPE = 1, LENGTH = 2, SEQUENCE = 3, PAYLOAD = 4, CRC = 5;

	private int state = WAIT_SYNC;
	private int crc, length, sequence, index;
	private int lastSequence;

	/** Same meaning as Par_10 .. Par_14 of the ADbasic program. */
	public long packets, lostPackets, crcErrors, discardedBytes, lengthErrors;

	public void accept(int value) {
		int b = value & 0xFF;
		switch (state) {
		case WAIT_SYNC -> {
			if (b == Rs485BenchPacket.SYNC) {
				crc = 0;
				state = TYPE;
			} else {
				discardedBytes++;
			}
		}
		case TYPE -> {
			crc = Crc8.update(crc, b);
			state = LENGTH;
		}
		case LENGTH -> {
			if (b > Rs485BenchPacket.MAX_PAYLOAD) {
				lengthErrors++;
				state = WAIT_SYNC;
			} else {
				length = b;
				crc = Crc8.update(crc, b);
				state = SEQUENCE;
			}
		}
		case SEQUENCE -> {
			sequence = b;
			crc = Crc8.update(crc, b);
			index = 0;
			state = length > 0 ? PAYLOAD : CRC;
		}
		case PAYLOAD -> {
			crc = Crc8.update(crc, b);
			index++;
			if (index == length) state = CRC;
		}
		case CRC -> {
			if (b == crc) {
				if (packets > 0) {
					int gap = (sequence - lastSequence) & 0xFF;
					if (gap != 1) lostPackets += (gap - 1) & 0xFF;
				}
				lastSequence = sequence;
				packets++;
			} else {
				crcErrors++;
			}
			state = WAIT_SYNC;
		}
		default -> throw new IllegalStateException();
		}
	}

	public void accept(byte[] data, int offset, int length) {
		for (int i = offset; i < offset + length; i++) accept(data[i]);
	}
}
