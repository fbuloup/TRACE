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

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.univamu.ism.trace.core.source.SourceKind;
import fr.univamu.ism.trace.core.target.AdwinSystem;
import fr.univamu.ism.trace.core.transport.TransportKind;

/**
 * What is streamed, and where to.
 *
 * @param adwinSystem ADwin system receiving the stream
 * @param transport   physical link
 * @param sources     streamed sources
 */
public record StreamingConfiguration(AdwinSystem adwinSystem, TransportKind transport, Set<SourceKind> sources) {

	public StreamingConfiguration {
		Objects.requireNonNull(adwinSystem, "adwinSystem");
		Objects.requireNonNull(transport, "transport");
		sources = Collections.unmodifiableSet(sources.isEmpty() ? EnumSet.noneOf(SourceKind.class) : EnumSet.copyOf(sources));
	}

	/**
	 * @return the problems preventing this configuration from being streamed ;
	 *         empty if the configuration is valid.
	 */
	public List<String> validate() {
		List<String> problems = new ArrayList<>();
		if (sources.isEmpty())
			problems.add("No source selected.");
		if (sources.contains(SourceKind.CODAMOTION) && sources.contains(SourceKind.OPTITRACK))
			problems.add("Codamotion and Optitrack cannot be streamed at the same time.");
		if (!adwinSystem.supports(transport))
			problems.add(transport + " is not available on " + adwinSystem + ".");
		return problems;
	}

	public boolean isValid() {
		return validate().isEmpty();
	}
}
