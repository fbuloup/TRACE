package fr.univamu.ism.trace.core.model;

import java.util.List;
import java.util.Objects;

import fr.univamu.ism.trace.core.source.SourceKind;

/**
 * One frame of a motion capture system (Codamotion or Optitrack).
 *
 * @param source              {@link SourceKind#CODAMOTION} or {@link SourceKind#OPTITRACK}
 * @param frameId             frame number given by the motion capture system
 * @param markers             markers of this frame, ordered by number
 * @param acquisitionNanoTime see {@link Sample#acquisitionNanoTime()}
 */
public record MarkersFrame(SourceKind source, long frameId, List<Marker> markers, long acquisitionNanoTime)
		implements Sample {

	public MarkersFrame {
		Objects.requireNonNull(source, "source");
		if (!source.isMotionCapture()) throw new IllegalArgumentException("Not a motion capture source : " + source);
		markers = List.copyOf(markers);
	}
}
