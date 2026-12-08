package fr.univamu.ism.trace.core.source;

/**
 * Kinds of data sources TRACE can stream.
 * <p>
 * Codamotion and Optitrack are motion capture systems : they are never used at
 * the same time, so they share the same transmission resources (CAN message
 * objects or RS485 packet type).
 */
public enum SourceKind {

	CODAMOTION(true),
	OPTITRACK(true),
	XSENS(false),
	TIMESTAMP(false);

	private final boolean motionCapture;

	SourceKind(boolean motionCapture) {
		this.motionCapture = motionCapture;
	}

	/**
	 * @return true for Codamotion and Optitrack, which stream markers.
	 */
	public boolean isMotionCapture() {
		return motionCapture;
	}
}
