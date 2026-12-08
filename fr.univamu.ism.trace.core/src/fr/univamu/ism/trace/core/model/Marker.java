package fr.univamu.ism.trace.core.model;

/**
 * Position of one marker, in millimeters, in the motion capture system frame.
 *
 * @param number  marker number, starting at 1
 * @param x       X coordinate (mm)
 * @param y       Y coordinate (mm)
 * @param z       Z coordinate (mm)
 * @param visible false if the marker is occluded in this frame
 */
public record Marker(int number, double x, double y, double z, boolean visible) {

	public Marker {
		if (number < 1) throw new IllegalArgumentException("Marker number must be >= 1 : " + number);
	}
}
