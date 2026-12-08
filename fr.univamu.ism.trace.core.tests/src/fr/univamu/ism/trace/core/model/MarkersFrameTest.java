package fr.univamu.ism.trace.core.model;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.univamu.ism.trace.core.source.SourceKind;

class MarkersFrameTest {

	@Test
	void onlyMotionCaptureSourcesProduceMarkers() {
		assertThrows(IllegalArgumentException.class,
				() -> new MarkersFrame(SourceKind.XSENS, 1, List.of(), System.nanoTime()));
	}

	@Test
	void markerNumbersStartAtOne() {
		assertThrows(IllegalArgumentException.class, () -> new Marker(0, 0, 0, 0, true));
	}
}
