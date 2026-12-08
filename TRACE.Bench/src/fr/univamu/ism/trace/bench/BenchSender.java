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

/**
 * TRACE step 0 bench sender : sends numbered test frames to an ADwin system that runs one of the
 * TraceBench_*.bas programs, in order to measure what the CAN and RS485 links really sustain.
 */
public final class BenchSender {

	private static volatile boolean running = true;

	private BenchSender() {
	}

	public static void main(String[] args) throws Exception {
		Locale.setDefault(Locale.ROOT);
		if (args.length == 0) {
			usage();
			return;
		}
		Runtime.getRuntime().addShutdownHook(new Thread(() -> running = false));
		Options options = new Options(args, 1);
		switch (args[0]) {
		case "can" -> sendCan(options);
		case "rs485" -> sendRs485(options);
		case "budget" -> budget(options);
		case "ports" -> {
			for (String port : SerialRs485Link.availablePorts()) System.out.println(port);
		}
		case "selftest" -> System.exit(SelfTest.run() ? 0 : 1);
		case "dump" -> dump(options);
		default -> usage();
		}
	}

	private static void usage() {
		System.out.println("""
				TRACE bench sender (step 0)

				  can      --rate <Hz> --ids <n> [--frames <frames per period, default = ids>] [--base-id 0x100]
				           [--bitrate 1000000] [--duration <s>, default 30] [--device 0] [--line 0] [--tx-fifo 1024]
				  rs485    --port <COMx> --rate <Hz> [--payload <bytes>, default 74] [--packets <per period>, default 1]
				           [--baud 2304000] [--duration <s>, default 30]
				  budget   same options as can (add --can) or rs485 (add --rs485) : theoretical load only
				  ports    lists the serial ports
				  selftest checks the encoders against the Java copy of the ADwin parser
				  dump     --out <file> [--count <packets>, default 1000] [--payload 74] : writes RS485 packets to a file

				Each period, "can" sends <frames> frames ; frame j uses the identifier base-id + (j mod ids).
				Each identifier has its own 32 bits sequence number (bytes 0..3).
				Each period, "rs485" writes <packets> packets [A5][7E][LEN][SEQ][payload][CRC-8] in one write.
				""");
	}

	private static void budget(Options o) {
		if (o.flag("rs485")) {
			System.out.println(LinkBudget.describeRs485(o.integer("packets", 1), o.integer("payload", 74), o.decimal("rate", 100), o.integer("baud", 2_304_000)));
		} else {
			int ids = o.integer("ids", 1);
			System.out.println(LinkBudget.describeCan(o.integer("frames", ids), o.decimal("rate", 100), o.integer("bitrate", 1_000_000)));
		}
	}

	private static void dump(Options o) throws Exception {
		int count = o.integer("count", 1000);
		int payload = o.integer("payload", 74);
		byte[] buffer = new byte[count * Rs485BenchPacket.size(payload)];
		int length = 0;
		for (int seq = 0; seq < count; seq++) length += Rs485BenchPacket.encode(buffer, length, seq, payload, 1000L * seq);
		java.nio.file.Files.write(java.nio.file.Path.of(o.string("out", "packets.bin")), buffer);
		System.out.println(count + " packets, " + length + " bytes");
	}

	private static void sendCan(Options o) throws Exception {
		double rate = o.decimal("rate", 100);
		int ids = o.integer("ids", 1);
		int frames = o.integer("frames", ids);
		int baseId = o.integer("base-id", 0x100);
		int bitrate = o.integer("bitrate", 1_000_000);
		double duration = o.decimal("duration", 30);
		if (ids < 1 || ids > 15) throw new IllegalArgumentException("--ids must be in [1, 15] (message objects of the ADwin CAN controller)");
		if (baseId < 0 || baseId + ids - 1 > 0x7FF) throw new IllegalArgumentException("Identifiers must be 11 bits identifiers");
		System.out.println(LinkBudget.describeCan(frames, rate, bitrate));
		long[] sequences = new long[ids];
		long sent = 0, dropped = 0, sentSecond = 0, droppedSecond = 0;
		byte[] data = new byte[CanBenchFrame.LENGTH];
		try (IxxatCanLink link = new IxxatCanLink()) {
			link.open(o.integer("device", 0), o.integer("line", 0), bitrate, o.integer("tx-fifo", 1024));
			System.out.println("IXXAT : " + link.description());
			System.out.println("Identifiers 0x" + Integer.toHexString(baseId) + " .. 0x" + Integer.toHexString(baseId + ids - 1) + ", Ctrl+C to stop");
			PeriodicClock clock = new PeriodicClock(rate);
			double nextReport = 1;
			while (running && clock.elapsedSeconds() < duration) {
				clock.awaitNextPeriod();
				long micros = clock.micros();
				for (int j = 0; j < frames; j++) {
					int k = j % ids;
					sequences[k]++;
					CanBenchFrame.encode(data, sequences[k], micros);
					if (link.send(baseId + k, data)) sentSecond++;
					else droppedSecond++;
				}
				if (clock.elapsedSeconds() >= nextReport) {
					nextReport += 1;
					sent += sentSecond;
					dropped += droppedSecond;
					System.out.printf("t=%4.0f s  sent %6d/s  NOT SENT (tx FIFO full) %6d/s  FIFO fill %4d  late %5d us  %s%n",
							clock.elapsedSeconds(), sentSecond, droppedSecond, link.fifoFillCount(), clock.takeMaxLatenessMicros(), link.lineStatus());
					sentSecond = 0;
					droppedSecond = 0;
				}
			}
			sent += sentSecond;
			dropped += droppedSecond;
			System.out.println("Total : sent " + sent + ", not sent " + dropped + ". Last sequence per identifier :");
			for (int k = 0; k < ids; k++) System.out.printf("  0x%03X : %d%n", baseId + k, sequences[k]);
		}
	}

	private static void sendRs485(Options o) throws Exception {
		String port = o.string("port", null);
		if (port == null) throw new IllegalArgumentException("--port is required (see the \"ports\" command)");
		double rate = o.decimal("rate", 100);
		int packets = o.integer("packets", 1);
		int payload = o.integer("payload", 74);
		int baud = o.integer("baud", 2_304_000);
		double duration = o.decimal("duration", 30);
		System.out.println(LinkBudget.describeRs485(packets, payload, rate, baud));
		byte[] buffer = new byte[packets * Rs485BenchPacket.size(payload)];
		int sequence = 0;
		long sent = 0, sentSecond = 0;
		try (SerialRs485Link link = new SerialRs485Link()) {
			link.open(port, baud);
			System.out.println("Port " + port + " opened at " + baud + " baud, Ctrl+C to stop");
			PeriodicClock clock = new PeriodicClock(rate);
			double nextReport = 1;
			while (running && clock.elapsedSeconds() < duration) {
				clock.awaitNextPeriod();
				long micros = clock.micros();
				int length = 0;
				for (int p = 0; p < packets; p++) {
					length += Rs485BenchPacket.encode(buffer, length, sequence++, payload, micros);
				}
				link.write(buffer, length);
				sentSecond += packets;
				if (clock.elapsedSeconds() >= nextReport) {
					nextReport += 1;
					sent += sentSecond;
					System.out.printf("t=%4.0f s  sent %6d packets/s (%7d bytes/s)  driver tx buffer %5d bytes  late %5d us%n",
							clock.elapsedSeconds(), sentSecond, sentSecond * Rs485BenchPacket.size(payload), link.pendingBytes(), clock.takeMaxLatenessMicros());
					sentSecond = 0;
				}
			}
			sent += sentSecond;
			System.out.println("Total : " + sent + " packets sent, last SEQ " + ((sequence - 1) & 0xFF));
		}
	}
}
