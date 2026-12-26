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

import i18n.I18N;
import java.text.BreakIterator;
import java.util.*;
import java.util.regex.Pattern;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import spell.sifter.Rule.CATEGORY;

/**
 * Repetition generic rule, language aware: word segmentation follows the given Locale and the stop
 * words are read from the &lt;stopwords&gt; elements of the Sifter XML files (sifter.xml,
 * sifter_fr.xml, sifter_fr-CA.xml..., resources then user).
 *
 * @author favdb
 */
public class RuleRepetition implements SifterRule {

	private static final String FILE = "sifter.xml";
	private static final int MIN_LENGTH = 4; // Ignore words under 4 letters
	private static final int MAX_DISTANCE = 6; // maximum distance to detect repetition
	private static final Pattern WORD_SEP = Pattern.compile("[,;\\s]+");

	private final Map<String, Set<String>> cache = new HashMap<>();

	@Override
	public String ruleIdGet() {
		return "STYLE_WORD_REPETITION";
	}

	@Override
	public CATEGORY categoryGet() {
		return CATEGORY.STYLE; // This is a style/vocabulary rule
	}

	/**
	 * Clear the cache (modified user file).
	 */
	public synchronized void reload() {
		cache.clear();
	}

	/**
	 * Stop words of the given language: sifter.xml, then sifter_fr.xml, then sifter_fr-CA.xml, each
	 * time resources then user. A &lt;stopwords&gt; element adds words, with remove="true" it
	 * removes them. Stop words are language dependent, so the language files are always read,
	 * whatever the typography mode.
	 */
	private synchronized Set<String> stopWordsFor(Locale lc) {
		String key = lc.getLanguage() + "-" + lc.getCountry();
		Set<String> cached = cache.get(key);
		if (cached != null) {
			return cached;
		}
		Set<String> set = new HashSet<>();
		for (Document doc : SifterResources.load(FILE, lc, true)) {
			NodeList nl = doc.getElementsByTagName("stopwords");
			for (int i = 0; i < nl.getLength(); i++) {
				Element e = (Element) nl.item(i);
				boolean remove = "true".equalsIgnoreCase(e.getAttribute("remove"));
				for (String w : WORD_SEP.split(e.getTextContent())) {
					w = w.trim().toLowerCase(lc);
					if (w.isEmpty()) {
						continue;
					}
					if (remove) {
						set.remove(w);
					} else {
						set.add(w);
					}
				}
			}
		}
		cache.put(key, set);
		return set;
	}

	@Override
	public List<Rule> analyze(String text, Locale locale) {
		List<Rule> matches = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			return matches;
		}
		Locale lc = SifterResources.effective(locale);
		Set<String> stop = stopWordsFor(lc);

		// List of words with their positions
		List<WordToken> tokens = tokenize(text, lc);

		// Analyze distances between same word
		for (int i = 0; i < tokens.size(); i++) {
			WordToken current = tokens.get(i);

			if (current.word.length() < MIN_LENGTH || stop.contains(current.word)) {
				continue;
			}

			// Look ahead in the windowing distance
			for (int j = i + 1; j < tokens.size() && (j - i) <= MAX_DISTANCE; j++) {
				WordToken next = tokens.get(j);

				if (current.word.equals(next.word)) {
					matches.add(new Rule(
							ruleIdGet(),
							categoryGet(),
							next.startOffset,
							next.endOffset,
							I18N.getMsg("sifter.ck_repeat", next.original),
							Collections.emptyList() // No automatic suggestion
					));
					break; // simply signals this word
				}
			}
		}

		return matches;
	}

	/**
	 * tokenize the given text with the rules of the given language
	 *
	 * @param text
	 * @param locale
	 * @return
	 */
	private List<WordToken> tokenize(String text, Locale locale) {
		List<WordToken> tokens = new ArrayList<>();
		BreakIterator wordIterator = BreakIterator.getWordInstance(locale);
		wordIterator.setText(text);

		int start = wordIterator.first();
		int end = wordIterator.next();

		while (end != BreakIterator.DONE) {
			String wordPiece = text.substring(start, end);
			// check if a word is alphabetical
			if (Character.isLetter(wordPiece.charAt(0))) {
				tokens.add(new WordToken(
						wordPiece.toLowerCase(locale),
						wordPiece,
						start,
						end
				));
			}
			start = end;
			end = wordIterator.next();
		}
		return tokens;
	}

	private static class WordToken {

		final String word;
		final String original;
		final int startOffset;
		final int endOffset;

		WordToken(String word, String original, int startOffset, int endOffset) {
			this.word = word;
			this.original = original;
			this.startOffset = startOffset;
			this.endOffset = endOffset;
		}
	}

}
