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

import java.util.HashMap;
import java.util.Map;

/** Minimal "--name value" command line parser. */
final class Options {

	private final Map<String, String> values = new HashMap<>();

	Options(String[] args, int first) {
		for (int i = first; i < args.length; i++) {
			if (!args[i].startsWith("--")) throw new IllegalArgumentException("Unexpected argument : " + args[i]);
			String name = args[i].substring(2);
			if (i + 1 < args.length && !args[i + 1].startsWith("--")) values.put(name, args[++i]);
			else values.put(name, "true");
		}
	}

	String string(String name, String defaultValue) {
		return values.getOrDefault(name, defaultValue);
	}

	int integer(String name, int defaultValue) {
		String v = values.get(name);
		if (v == null) return defaultValue;
		return v.toLowerCase().startsWith("0x") ? Integer.parseInt(v.substring(2), 16) : Integer.parseInt(v);
	}

	double decimal(String name, double defaultValue) {
		String v = values.get(name);
		return v == null ? defaultValue : Double.parseDouble(v);
	}

	boolean flag(String name) {
		return Boolean.parseBoolean(values.getOrDefault(name, "false"));
	}
}
