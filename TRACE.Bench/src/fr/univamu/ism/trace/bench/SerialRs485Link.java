package fr.univamu.ism.trace.bench;

import jssc.SerialPort;
import jssc.SerialPortException;
import jssc.SerialPortList;

/**
 * USB-to-RS485 adapter seen as a serial port (FTDI virtual COM port), 8 data bits, no parity,
 * 1 stop bit, no handshake. With FTDI adapters, set the latency timer of the port to 1 ms
 * (Windows device manager > port > advanced settings).
 */
public final class SerialRs485Link implements AutoCloseable {

	private SerialPort port;

	public static String[] availablePorts() {
		return SerialPortList.getPortNames();
	}

	public void open(String portName, int baud) throws SerialPortException {
		port = new SerialPort(portName);
		port.openPort();
		port.setParams(baud, SerialPort.DATABITS_8, SerialPort.STOPBITS_1, SerialPort.PARITY_NONE);
		port.setFlowControlMode(SerialPort.FLOWCONTROL_NONE);
		port.purgePort(SerialPort.PURGE_TXCLEAR | SerialPort.PURGE_RXCLEAR);
	}

	public void write(byte[] data, int length) throws SerialPortException {
		if (length == data.length) {
			port.writeBytes(data);
		} else {
			byte[] copy = new byte[length];
			System.arraycopy(data, 0, copy, 0, length);
			port.writeBytes(copy);
		}
	}

	/** Bytes waiting in the driver transmit buffer, or -1 if unknown. */
	public int pendingBytes() {
		try {
			return port.getOutputBufferBytesCount();
		} catch (SerialPortException e) {
			return -1;
		}
	}

	@Override
	public void close() {
		try {
			if (port != null && port.isOpened()) port.closePort();
		} catch (SerialPortException e) {
			// closing
		}
		port = null;
	}
}
