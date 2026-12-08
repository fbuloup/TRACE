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
