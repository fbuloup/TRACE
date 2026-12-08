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
