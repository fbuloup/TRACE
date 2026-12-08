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

import java.util.Locale;

/** Theoretical load of the CAN bus or of the RS485 line, and minimal ADwin process frequency. */
public final class LinkBudget {

	/** Input FIFO of the TL16C754 UART of the ADwin Gold II (bytes). */
	public static final int UART_FIFO_SIZE = 64;
	/** Start bit + 8 data bits + stop bit. */
	public static final int BITS_PER_BYTE = 10;

	private LinkBudget() {
	}

	/** CAN bus load (0..1) in the worst case (bit stuffing), for {@code framesPerSecond} frames of 8 bytes. */
	public static double canLoad(double framesPerSecond, int bitrate) {
		return framesPerSecond * CanBenchFrame.WORST_CASE_BITS / bitrate;
	}

	/** RS485 line load (0..1) for {@code bytesPerSecond}. */
	public static double rs485Load(double bytesPerSecond, int baud) {
		return bytesPerSecond * BITS_PER_BYTE / baud;
	}

	/** Time to fill the 64 bytes UART input FIFO at full line speed (seconds). */
	public static double uartFifoFillTime(int baud) {
		return (double) UART_FIFO_SIZE * BITS_PER_BYTE / baud;
	}

	/**
	 * Minimal ADwin process frequency (Hz) so that the UART input FIFO never overflows, even when the
	 * sender writes back-to-back bytes at full line speed. A 2x safety margin is applied.
	 */
	public static double minimalRs485ProcessFrequency(int baud) {
		return 2.0 / uartFifoFillTime(baud);
	}

	public static String describeCan(int framesPerPeriod, double periodsPerSecond, int bitrate) {
		double fps = framesPerPeriod * periodsPerSecond;
		double load = canLoad(fps, bitrate);
		double best = fps * CanBenchFrame.BEST_CASE_BITS / bitrate;
		return String.format(Locale.ROOT,
				"CAN : %d frame(s) x %.1f Hz = %.0f frames/s at %d bit/s -> bus load %.1f %% (worst case) / %.1f %% (no stuffing)%s",
				framesPerPeriod, periodsPerSecond, fps, bitrate, 100 * load, 100 * best,
				load > 1 ? "  ** IMPOSSIBLE **" : load > 0.7 ? "  ** above 70 %, risky **" : "");
	}

	public static String describeRs485(int packetsPerPeriod, int payload, double periodsPerSecond, int baud) {
		double bytesPerSecond = packetsPerPeriod * Rs485BenchPacket.size(payload) * periodsPerSecond;
		double load = rs485Load(bytesPerSecond, baud);
		return String.format(Locale.ROOT,
				"RS485 : %d packet(s) of %d bytes x %.1f Hz = %.0f bytes/s at %d baud -> line load %.1f %%%s%n"
						+ "        64 bytes UART FIFO filled in %.0f us at full speed -> ADwin process frequency >= %.0f Hz (x2 margin)",
				packetsPerPeriod, Rs485BenchPacket.size(payload), periodsPerSecond, bytesPerSecond, baud, 100 * load,
				load > 1 ? "  ** IMPOSSIBLE **" : load > 0.7 ? "  ** above 70 %, risky **" : "",
				1e6 * uartFifoFillTime(baud), minimalRs485ProcessFrequency(baud));
	}
}
