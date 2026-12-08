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
