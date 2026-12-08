package fr.univamu.ism.trace.core.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.univamu.ism.trace.core.source.SourceKind;
import fr.univamu.ism.trace.core.target.AdwinSystem;
import fr.univamu.ism.trace.core.transport.TransportKind;

class StreamingConfigurationTest {

	@Test
	void codamotionXSensAndTimeStampOverCanToProIIsValid() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.PRO_I, TransportKind.CAN,
				EnumSet.of(SourceKind.CODAMOTION, SourceKind.XSENS, SourceKind.TIMESTAMP));
		assertTrue(configuration.isValid(), configuration.validate().toString());
	}

	@Test
	void optitrackOverRs485ToGoldIIIsValid() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.GOLD_II, TransportKind.RS485,
				EnumSet.of(SourceKind.OPTITRACK));
		assertTrue(configuration.isValid(), configuration.validate().toString());
	}

	@Test
	void codamotionAndOptitrackTogetherAreRejected() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.GOLD_II, TransportKind.CAN,
				EnumSet.of(SourceKind.CODAMOTION, SourceKind.OPTITRACK));
		assertEquals(1, configuration.validate().size());
	}

	@Test
	void rs485ToProIIsRejected() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.PRO_I, TransportKind.RS485,
				EnumSet.of(SourceKind.TIMESTAMP));
		assertFalse(configuration.isValid());
	}

	@Test
	void emptySourcesAreRejected() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.PRO_I, TransportKind.CAN,
				Set.of());
		assertFalse(configuration.isValid());
	}

	@Test
	void sourcesCannotBeModified() {
		StreamingConfiguration configuration = new StreamingConfiguration(AdwinSystem.PRO_I, TransportKind.CAN,
				EnumSet.of(SourceKind.TIMESTAMP));
		assertThrows(UnsupportedOperationException.class, () -> configuration.sources().add(SourceKind.XSENS));
	}
}
