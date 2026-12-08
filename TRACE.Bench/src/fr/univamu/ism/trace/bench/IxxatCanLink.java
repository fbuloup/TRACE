package fr.univamu.ism.trace.bench;

import de.ixxat.vci3.IVciDevice;
import de.ixxat.vci3.IVciDeviceManager;
import de.ixxat.vci3.IVciEnumDevice;
import de.ixxat.vci3.VciDeviceInfo;
import de.ixxat.vci3.VciServer;
import de.ixxat.vci3.bal.IBalObject;
import de.ixxat.vci3.bal.IBalResource;
import de.ixxat.vci3.bal.can.CanBitrate;
import de.ixxat.vci3.bal.can.CanLineStatus;
import de.ixxat.vci3.bal.can.CanMessage;
import de.ixxat.vci3.bal.can.ICanChannel;
import de.ixxat.vci3.bal.can.ICanControl;
import de.ixxat.vci3.bal.can.ICanMessageWriter;
import de.ixxat.vci3.bal.can.ICanSocket;

/**
 * IXXAT USB-to-CAN adapter (VCI 3 Java API). Unlike the old bridge, the transmit FIFO of the
 * channel is large and every frame that cannot be queued is counted instead of being silently lost.
 */
public final class IxxatCanLink implements AutoCloseable {

	private VciServer server;
	private IVciDeviceManager deviceManager;
	private IVciEnumDevice devices;
	private IVciDevice device;
	private IBalObject bal;
	private ICanControl control;
	private ICanSocket socket;
	private ICanChannel channel;
	private ICanMessageWriter writer;
	private final CanMessage message = new CanMessage();
	private String description = "";

	public static int toCiaBitrate(int bitrate) {
		return switch (bitrate) {
		case 1_000_000 -> CanBitrate.Cia1000KBit;
		case 800_000 -> CanBitrate.Cia800KBit;
		case 500_000 -> CanBitrate.Cia500KBit;
		case 250_000 -> CanBitrate.Cia250KBit;
		case 125_000 -> CanBitrate.Cia125KBit;
		default -> throw new IllegalArgumentException("Unsupported CAN bitrate : " + bitrate);
		};
	}

	/**
	 * @param deviceIndex   0 for the first IXXAT device found
	 * @param canNumber     CAN line of the device (0 for the first one)
	 * @param bitrate       bit/s (1000000, 800000, 500000, 250000 or 125000)
	 * @param txFifoSize    number of frames of the transmit FIFO of the channel
	 */
	public void open(int deviceIndex, int canNumber, int bitrate, int txFifoSize) throws Exception {
		try {
			server = new VciServer();
			deviceManager = server.GetDeviceManager();
			devices = deviceManager.EnumDevices();
			VciDeviceInfo info = null;
			for (int i = 0; i <= deviceIndex; i++) info = devices.Next();
			description = info.m_strDescription + " (" + info.m_strUniqueHardwareId + ")";
			device = deviceManager.OpenDevice(info.m_qwVciObjectId);
			bal = device.OpenBusAccessLayer();
			control = (ICanControl) bal.OpenSocket(canNumber, IBalResource.IID_ICanControl);
			socket = (ICanSocket) bal.OpenSocket(canNumber, IBalResource.IID_ICanSocket);
			channel = socket.CreateChannel(false);
			channel.Initialize((short) 16, (short) txFifoSize);
			channel.Activate();
			writer = channel.GetMessageWriter();
			control.InitLine(ICanControl.CAN_OPMODE_STANDARD, new CanBitrate(toCiaBitrate(bitrate)));
			control.StartLine();
		} catch (Throwable t) {
			close();
			throw t instanceof Exception e ? e : new Exception(t);
		}
		message.m_dwTimestamp = 0;
		message.m_fExtendedFrameFormat = false;
		message.m_fRemoteTransmissionRequest = false;
		message.m_fSelfReception = false;
		message.m_bDataLength = (byte) CanBenchFrame.LENGTH;
	}

	public String description() {
		return description;
	}

	/** Queues one frame. Returns false, without blocking, when the transmit FIFO is full. */
	public boolean send(int identifier, byte[] data) throws Exception {
		try {
			if (writer.GetFreeCount() <= 0) return false;
			message.m_dwIdentifier = identifier;
			message.m_abData = data;
			writer.WriteMessage(message);
			return true;
		} catch (Throwable t) {
			throw t instanceof Exception e ? e : new Exception(t);
		}
	}

	public int fifoFillCount() {
		try {
			return writer.GetFillCount();
		} catch (Throwable t) {
			return -1;
		}
	}

	public String lineStatus() {
		try {
			CanLineStatus s = control.GetLineStatus();
			return "busload " + (s.m_bBusLoad & 0xFF) + " %" + (s.m_fTxPending ? ", tx pending" : "")
					+ (s.m_fWarningLevel ? ", ERROR WARNING LEVEL" : "") + (s.m_fBusOff ? ", BUS OFF" : "")
					+ (s.m_fRxOverrun ? ", rx overrun" : "");
		} catch (Throwable t) {
			return "line status unavailable (" + t + ")";
		}
	}

	@Override
	public void close() {
		try { if (control != null) { control.StopLine(); control.ResetLine(); } } catch (Throwable t) { /* closing */ }
		dispose(writer);
		dispose(channel);
		dispose(socket);
		dispose(control);
		dispose(bal);
		dispose(device);
		dispose(devices);
		dispose(deviceManager);
		dispose(server);
		writer = null; channel = null; socket = null; control = null; bal = null;
		device = null; devices = null; deviceManager = null; server = null;
	}

	private static void dispose(de.ixxat.vci3.IDisposable disposable) {
		try {
			if (disposable != null) disposable.Dispose();
		} catch (Throwable t) {
			// closing
		}
	}
}
