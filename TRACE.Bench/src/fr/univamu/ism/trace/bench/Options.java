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
