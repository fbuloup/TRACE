package fr.univamu.ism.trace.core.transport;

/**
 * Physical links between TRACE and the ADwin system.
 */
public enum TransportKind {

	/** IXXAT USB-to-CAN interface, ADwin CAN module (82527 controller). */
	CAN,

	/** USB-to-RS485 adapter (FTDI, 2 wires), ADwin Gold II RSxxx interface. */
	RS485
}
