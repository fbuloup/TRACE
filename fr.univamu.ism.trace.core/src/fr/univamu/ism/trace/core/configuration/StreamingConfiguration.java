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
