package fr.univamu.ism.trace.core.target;

import java.util.EnumSet;
import java.util.Set;

import fr.univamu.ism.trace.core.transport.TransportKind;

/**
 * ADwin systems receiving the TRACE stream, with the links they support. The
 * stream is always read by the main processor (T11 on Gold II) : the TiCo
 * co-processor is not used.
 */
public enum AdwinSystem {

	/** ADwin-Pro I with a Pro-CAN module. */
	PRO_I(EnumSet.of(TransportKind.CAN)),

	/** ADwin-Gold II with the Gold II-CAN option (2 CAN + 2 RS232/RS485 interfaces). */
	GOLD_II(EnumSet.of(TransportKind.CAN, TransportKind.RS485));

	private final Set<TransportKind> supportedTransports;

	AdwinSystem(Set<TransportKind> supportedTransports) {
		this.supportedTransports = supportedTransports;
	}

	public Set<TransportKind> supportedTransports() {
		return EnumSet.copyOf(supportedTransports);
	}

	public boolean supports(TransportKind transportKind) {
		return supportedTransports.contains(transportKind);
	}
}
