/*
 * Copyright (C) 2026 favdb
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */
package dico;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import storybook.tools.file.EnvUtil;

/**
 * Build deutsch thesaurus dictionary for oStorybook (including synonyms and antonyms)
 *
 * @author favdb
 */
public class De_ThesaurusBuild {

	private static final Map<String, Set<String>> synonymsMap = new HashMap<>(),
			antonymesMap = new HashMap<>();
	private static final Map<String, String> flexionsMap = new TreeMap<>();

	// Patterns Regex to extract JSON datas
	private static final Pattern WORD_PATTERN = Pattern.compile("\"word\"\\s*:\\s*\"([^\"]+)\""),
			ANTONYMS_BLOCK_PATTERN = Pattern.compile("\"antonyms\"\\s*:\\s*\\[(.*?)\\]"),
			FORMS_BLOCK_PATTERN = Pattern.compile("\"forms\"\\s*:\\s*\\[(.*?)\\]"),
			FORM_VALUE_PATTERN = Pattern.compile("\"form\"\\s*:\\s*\"([^\"]+)\"");
	private static File openThesaurus;
	private static File wiktextract;
	private static File outFile;

	//todo call a JDialog to select input files
	public static void main(String[] args) {
		openThesaurus = new File(EnvUtil.getHomeDir(), "dic/openthesaurus.txt");
		wiktextract = new File(EnvUtil.getHomeDir(), "dic/kaikki.org-dictionary-German.jsonl");
		outFile = new File(EnvUtil.getHomeDir(), "dic/thesaurus_de.txt");
		exec();
	}

	/**
	 * exec build
	 */
	public static void exec() {
		try {
			System.out.println("1. compiling OpenThesaurus...");
			loadOpenThesaurus(openThesaurus);
			System.out.println("2. compiling Wiktextract (JSONL)...");
			loadWiktextract(wiktextract);
			System.out.println("3. Generate final file");
			writeFinalFile(outFile);
			System.out.println("Successfull generated file : "
					+ outFile.getAbsolutePath());
		} catch (IOException e) {
			e.printStackTrace(System.err);
		}
	}

	/**
	 * check for valid word
	 *
	 * @param word
	 * @return
	 */
	private static boolean isValidWord(String word) {
		if (word == null || word.isEmpty()) {
			return false;
		}
		if (word.contains(" ")) {
			// containing a space not allowed
			return false;
		}
		char firstChar = word.charAt(0);
		if (!Character.isLetter(firstChar)) {
			return false;
		}
		return word.matches("^[a-zA-ZäöüÄÖÜß\\s-]+$");
	}

	/**
	 * load openthesaurus
	 *
	 * @param file
	 * @throws IOException
	 */
	private static void loadOpenThesaurus(File file) throws IOException {
		try (BufferedReader reader
				= new BufferedReader(new InputStreamReader(new FileInputStream(file),
						StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				String cleanLine = line.replaceAll("\\([^)]*\\)", "").trim();
				String[] terms = cleanLine.split(";");
				List<String> validTerms = new ArrayList<>();
				for (String t : terms) {
					String termClean = t.trim();
					if (isValidWord(termClean)) {
						validTerms.add(termClean);
					}
				}
				for (String word : validTerms) {
					synonymsMap.putIfAbsent(word, new LinkedHashSet<>());
					for (String syn : validTerms) {
						if (!word.equalsIgnoreCase(syn)) {
							synonymsMap.get(word).add(syn);
						}
					}
				}
			}
		}
	}

	/**
	 * add antonym
	 *
	 * @param lemma
	 * @param antWord
	 */
	private static void addAntonym(String lemma, String antWord) {
		if (isValidWord(antWord) && !antWord.equalsIgnoreCase(lemma)) {
			antonymesMap.putIfAbsent(lemma, new LinkedHashSet<>());
			antonymesMap.get(lemma).add(antWord);
			antonymesMap.putIfAbsent(antWord, new LinkedHashSet<>());
			antonymesMap.get(antWord).add(lemma);
		}
	}

	/**
	 * load Wiktionary extract file
	 *
	 * @param file
	 * @throws IOException
	 */
	private static void loadWiktextract(File file) throws IOException {
		try (BufferedReader reader
				= new BufferedReader(new InputStreamReader(new FileInputStream(file),
						StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isEmpty()) {
					continue;
				}
				// 1. Principal word (lemma)
				Matcher matcherWord = WORD_PATTERN.matcher(line);
				if (!matcherWord.find()) {
					continue;
				}
				String lemma = matcherWord.group(1).trim();
				if (!isValidWord(lemma)) {
					continue;
				}
				// 2. Extract all blocs "antonyms" in the line (including "senses")
				Matcher matcherAntBlock = ANTONYMS_BLOCK_PATTERN.matcher(line);
				while (matcherAntBlock.find()) {
					String antBlock = matcherAntBlock.group(1);
					Matcher matcherAntWord = WORD_PATTERN.matcher(antBlock);
					while (matcherAntWord.find()) {
						String antWord = matcherAntWord.group(1).trim();
						addAntonym(lemma, antWord);
					}
				}
				// 3. Extract flexions
				Matcher matcherFormsBlock = FORMS_BLOCK_PATTERN.matcher(line);
				if (matcherFormsBlock.find()) {
					String formsBlock = matcherFormsBlock.group(1);
					Matcher matcherFormValue = FORM_VALUE_PATTERN.matcher(formsBlock);
					while (matcherFormValue.find()) {
						String formWord = matcherFormValue.group(1).trim();
						if (isValidWord(formWord) && !formWord.equalsIgnoreCase(lemma)) {
							flexionsMap.putIfAbsent(formWord, lemma);
						}
					}
				}
			}
		}
	}

	/**
	 * write final File
	 *
	 * @param outputFile
	 * @throws IOException
	 */
	private static void writeFinalFile(File outputFile) throws IOException {
		Set<String> allLemmas = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		allLemmas.addAll(synonymsMap.keySet());
		allLemmas.addAll(antonymesMap.keySet());
		try (BufferedWriter writer
				= new BufferedWriter(
						new OutputStreamWriter(
								new FileOutputStream(outputFile), StandardCharsets.UTF_8))) {
			// 1. Flexions (as "flex_word=word_root")
			for (Map.Entry<String, String> entry : flexionsMap.entrySet()) {
				if (isValidWord(entry.getKey()) && isValidWord(entry.getValue())) {
					writer.write(entry.getKey() + "=" + entry.getValue());
					writer.newLine();
				}
			}
			// 2. Mains word (limited to 3 max)
			for (String lemma : allLemmas) {
				Set<String> syns = synonymsMap.getOrDefault(lemma, Collections.emptySet());
				Set<String> ants = antonymesMap.getOrDefault(lemma, Collections.emptySet());
				if (syns.isEmpty() && ants.isEmpty()) {
					continue;
				}
				StringBuilder sb = new StringBuilder();
				sb.append(lemma).append("@");
				sb.append(joinSet(syns, 3));
				sb.append("#");
				sb.append(joinSet(ants, 3));
				writer.write(sb.toString());
				writer.newLine();
			}
		}
	}

	/**
	 * join maximum elements of a set in a String
	 *
	 * @param set
	 * @param maxElements
	 * @return
	 */
	private static String joinSet(Set<String> set, int maxElements) {
		if (set == null || set.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (String item : set) {
			if (count >= maxElements) {
				break;
			}
			if (count > 0) {
				sb.append("|");
			}
			sb.append(item);
			count++;
		}
		return sb.toString();
	}

}
