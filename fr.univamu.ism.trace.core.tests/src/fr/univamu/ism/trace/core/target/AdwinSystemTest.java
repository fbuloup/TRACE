package fr.univamu.ism.trace.core.target;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import fr.univamu.ism.trace.core.transport.TransportKind;

class AdwinSystemTest {

	@Test
	void proIOnlySupportsCan() {
		assertTrue(AdwinSystem.PRO_I.supports(TransportKind.CAN));
		assertFalse(AdwinSystem.PRO_I.supports(TransportKind.RS485));
	}

	@Test
	void goldIISupportsCanAndRs485() {
		assertTrue(AdwinSystem.GOLD_II.supports(TransportKind.CAN));
		assertTrue(AdwinSystem.GOLD_II.supports(TransportKind.RS485));
	}
}
