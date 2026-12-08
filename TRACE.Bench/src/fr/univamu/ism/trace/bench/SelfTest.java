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

import java.nio.charset.StandardCharsets;
import java.util.Random;

/** Checks the bench encoders without any hardware. */
final class SelfTest {

	private static boolean ok = true;

	private SelfTest() {
	}

	static boolean run() {
		ok = true;
		byte[] check = "123456789".getBytes(StandardCharsets.US_ASCII);
		expect("CRC-8 check value", 0xF4, Crc8.compute(check, 0, check.length));

		// 1000 packets of random length, sequence wraps around 255 -> 0
		Random random = new Random(1);
		Rs485PacketDecoder decoder = new Rs485PacketDecoder();
		byte[] buffer = new byte[Rs485BenchPacket.size(Rs485BenchPacket.MAX_PAYLOAD)];
		for (int seq = 0; seq < 1000; seq++) {
			int length = Rs485BenchPacket.encode(buffer, 0, seq, 4 + random.nextInt(Rs485BenchPacket.MAX_PAYLOAD - 3), random.nextInt());
			decoder.accept(buffer, 0, length);
		}
		expect("RS485 packets decoded", 1000, decoder.packets);
		expect("RS485 no loss", 0, decoder.lostPackets + decoder.crcErrors + decoder.discardedBytes + decoder.lengthErrors);

		// 3 packets skipped, 1 corrupted, noise between packets
		decoder = new Rs485PacketDecoder();
		for (int seq = 0; seq < 20; seq++) {
			if (seq == 5 || seq == 6 || seq == 12) continue;
			int length = Rs485BenchPacket.encode(buffer, 0, seq, 20, seq);
			if (seq == 15) buffer[10] ^= 0x01;
			if (seq == 8) decoder.accept(new byte[] { 1, 2, 3 }, 0, 3);
			decoder.accept(buffer, 0, length);
		}
		expect("RS485 valid packets", 16, decoder.packets);
		expect("RS485 CRC errors", 1, decoder.crcErrors);
		expect("RS485 lost packets (3 skipped + 1 corrupted)", 4, decoder.lostPackets);
		expect("RS485 discarded noise bytes", 3, decoder.discardedBytes);

		byte[] frame = new byte[CanBenchFrame.LENGTH];
		CanBenchFrame.encode(frame, 0xCAFEBABEL, 123);
		expect("CAN sequence", 0xCAFEBABEL, CanBenchFrame.sequence(frame));

		expect("UART FIFO fill time at 2304000 baud (us)", 278, Math.round(1e6 * LinkBudget.uartFifoFillTime(2_304_000)));
		expect("CAN load of 7400 frames/s at 1 Mbit/s (%)", 100, Math.round(100 * LinkBudget.canLoad(7400, 1_000_000)));

		System.out.println(ok ? "SELF TEST OK" : "SELF TEST FAILED");
		return ok;
	}

	private static void expect(String what, long expected, long actual) {
		boolean success = expected == actual;
		ok &= success;
		System.out.printf("%s  %s : expected %d, got %d%n", success ? "[ OK ]" : "[FAIL]", what, expected, actual);
	}
}
