package fr.univamu.ism.trace.core.model;

/**
 * One XSens inertial measurement.
 *
 * @param sequence            sample counter, incremented for each sample
 * @param accelerationX       X acceleration (m/s²)
 * @param accelerationY       Y acceleration (m/s²)
 * @param angularVelocityZ    Z angular velocity (deg/s)
 * @param acquisitionNanoTime see {@link Sample#acquisitionNanoTime()}
 */
public record ImuSample(long sequence, double accelerationX, double accelerationY, double angularVelocityZ,
		long acquisitionNanoTime) implements Sample {
}
