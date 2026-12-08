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
