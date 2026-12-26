/*
 * Copyright (C) 2026 favdb
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package spell.sifter;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * One rule defined in a XML file : regex + message + suggestions (remplacement template).
 */
public class SifterPattern {

	private final String id;
	private final Pattern pattern;
	private final String message;
	private final List<String> replacements; // empty = no suggestion
	private final int exceptGroup; // tested group for exceptions (0 = none)
	private final Set<String> exceptions; // lowercase
	private final List<String[]> examples; // {incorrect, correct}

	public SifterPattern(String id, String regex, String message, List<String> replacements,
			int exceptGroup, Set<String> exceptions, List<String[]> examples) {
		this.id = id;
		this.pattern = Pattern.compile(regex);
		this.message = message;
		this.replacements = replacements;
		this.exceptGroup = exceptGroup;
		this.exceptions = exceptions;
		this.examples = examples;
	}

	// Getters
	public String idGet() {
		return id;
	}

	public Pattern patternGet() {
		return pattern;
	}

	public String messageGet() {
		return message;
	}

	public List<String> replacementsGet() {
		return replacements;
	}

	public int exceptGroupGet() {
		return exceptGroup;
	}

	public Set<String> exceptionsGet() {
		return exceptions;
	}

	public List<String[]> examplesGet() {
		return examples;
	}
}
