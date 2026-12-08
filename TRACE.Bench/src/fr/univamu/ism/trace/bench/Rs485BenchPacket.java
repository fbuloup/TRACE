/*******************************************************************************
 * Copyright or © or Copr. Institut des Sciences du Mouvement 
 * (CNRS & Aix Marseille Université)
 * 
 * TRACE (Transmission of Real-time Acquisitions over CAN & EIA-485) streams
 * motion capture data (Codamotion or Optitrack), XSens inertial data and time
 * stamps to a real time data acquisition system marketed by ADwin (ADwin Pro I
 * and Gold II), where DOCoMETRe inserts them in its real time process. This
 * software has been created within the Institute of Movement Sciences.
 * 
 * This software is governed by the CeCILL-B license under French law and
 * abiding by the rules of distribution of free software.  You can  use, 
 * modify and/ or redistribute the software under the terms of the CeCILL-B
 * license as circulated by CEA, CNRS and INRIA at the following URL
 * "http://www.cecill.info". 
 * 
 * As a counterpart to the access to the source code and  rights to copy,
 * modify and redistribute granted by the license, users are provided only
 * with a limited warranty  and the software's author,  the holder of the
 * economic rights,  and the successive licensors  have only  limited
 * liability. 
 * 
 * In this respect, the user's attention is drawn to the risks associated
 * with loading,  using,  modifying and/or developing or reproducing the
 * software by the user in light of its specific status of free software,
 * that may mean  that it is complicated to manipulate,  and  that  also
 * therefore means  that it is reserved for developers  and  experienced
 * professionals having in-depth computer knowledge. Users are therefore
 * encouraged to load and test the software's suitability as regards their
 * requirements in conditions enabling the security of their systems and/or 
 * data to be ensured and,  more generally, to use and operate it in the 
 * same conditions as regards security. 
 * 
 * The fact that you are presently reading this means that you have had
 * knowledge of the CeCILL-B license and that you accept its terms.
 * 
 * Contributors:
 *  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]
 ******************************************************************************/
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
