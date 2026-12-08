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
