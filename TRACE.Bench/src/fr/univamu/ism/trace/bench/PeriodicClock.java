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

import java.util.concurrent.locks.LockSupport;

/**
 * Paces a loop at a fixed frequency without cumulative drift : the deadline of period n is
 * {@code start + n * period}. The thread sleeps until 200 us before the deadline, then spins.
 */
public final class PeriodicClock {

	private static final long SPIN_NANOS = 200_000;

	private final long periodNanos;
	private final long startNanos;
	private long periods;
	private long lateness;

	public PeriodicClock(double frequency) {
		if (frequency <= 0) throw new IllegalArgumentException("Frequency must be > 0 : " + frequency);
		periodNanos = Math.round(1e9 / frequency);
		startNanos = System.nanoTime();
	}

	/** Waits for the next deadline. */
	public void awaitNextPeriod() {
		periods++;
		long deadline = startNanos + periods * periodNanos;
		long remaining;
		while ((remaining = deadline - System.nanoTime()) > SPIN_NANOS) {
			LockSupport.parkNanos(remaining - SPIN_NANOS);
		}
		while ((remaining = deadline - System.nanoTime()) > 0) {
			Thread.onSpinWait();
		}
		lateness = Math.max(lateness, -remaining);
	}

	/** Microseconds elapsed since the clock creation. */
	public long micros() {
		return (System.nanoTime() - startNanos) / 1000;
	}

	public double elapsedSeconds() {
		return (System.nanoTime() - startNanos) / 1e9;
	}

	/** Worst delay observed after a deadline (microseconds), then reset. */
	public long takeMaxLatenessMicros() {
		long value = lateness / 1000;
		lateness = 0;
		return value;
	}
}
