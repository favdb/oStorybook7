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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import storybook.App;
import storybook.Pref;

public class Sifter {

	private final List<SifterRule> rules;

	public Sifter() {
		boolean[] r = App.pref.spellOptionsGet();
		rules = new ArrayList<>();
		// register the basic rules
		// typography patterns: r[2] = language-specific mode, else standard (universal)
		rules.add(new RulePattern("sifter", Rule.CATEGORY.ALL, r[2]));
		if (r[3]) {
			rules.add(new RuleRepetition());
		}
		if (r[4]) {
			rules.add(new RuleLongSentence());
		}
	}

	/**
	 * Sift an HTML text. The rules are applied on the plain text extracted from the HTML; each Rule
	 * gets its text offsets (in the plain text) and its html offsets (in the given HTML source).
	 *
	 * @param html the HTML source
	 * @param locale
	 * @return the sorted list of detected rules
	 */
	public List<Rule> sift(String html, Locale locale) {
		HtmlMapper ht = new HtmlMapper(html);
		List<Rule> all = siftText(ht.plainGet(), locale);
		for (Rule r : all) {
			r.startOffsetHtmlSet(ht.htmlStart(r.startOffsetTextGet()));
			r.endOffsetHtmlSet(ht.htmlEnd(r.endOffsetTextGet()));
		}
		return all;
	}

	/**
	 * Sift a plain text (html offsets are not set).
	 */
	public List<Rule> siftText(String text, Locale locale) {
		List<Rule> allMatches = new ArrayList<>();
		for (SifterRule rule : rules) {
			allMatches.addAll(rule.analyze(text, locale));
		}
		allMatches.sort(Comparator.comparingInt(Rule::startOffsetTextGet)
				.thenComparingInt(Rule::endOffsetTextGet));
		return allMatches;
	}

	/**
	 * Apply the first suggestion of each rule on the HTML source. Rules are skipped when they have
	 * no suggestion, overlap another rule already applied, or cover HTML tags (replacing would
	 * destroy the markup). After this call, offsets are no longer valid: sift again.
	 *
	 * @param html the HTML source used for sift()
	 * @param matches the result of sift(html, locale)
	 * @return the corrected HTML
	 */
	public String apply(String html, List<Rule> matches) {
		List<Rule> todo = new ArrayList<>(matches);
		todo.sort(Comparator.comparingInt(Rule::startOffsetHtmlGet).reversed()
				.thenComparing(Comparator.comparingInt(Rule::endOffsetHtmlGet).reversed()));
		StringBuilder sb = new StringBuilder(html);
		int limit = Integer.MAX_VALUE;
		for (Rule r : todo) {
			int s = r.startOffsetHtmlGet();
			int e = r.endOffsetHtmlGet();
			if (r.suggestionsGet() == null || r.suggestionsGet().isEmpty()
					|| s < 0 || e < s || e > limit || e > sb.length()) {
				continue;
			}
			if (sb.substring(s, e).indexOf('<') >= 0) {
				continue; // crosses a tag
			}
			sb.replace(s, e, escape(r.suggestionsGet().get(0)));
			limit = s;
		}
		return sb.toString();
	}

	/**
	 * apply the given Rule
	 *
	 * @param html
	 * @param r: the rule to apply
	 * @return
	 */
	public String apply(String html, Rule r) {
		StringBuilder sb = new StringBuilder(html);
		int s = r.startOffsetHtmlGet();
		int e = r.endOffsetHtmlGet();
		if (r.suggestionsGet() == null || r.suggestionsGet().isEmpty()
				|| s < 0 || e < s || e > sb.length()) {
			return html;
		}
		if (sb.substring(s, e).indexOf('<') >= 0) {
			return html;
		}
		sb.replace(s, e, escape(r.suggestionsGet().get(0)));
		return sb.toString();
	}

	/**
	 * Escape a plain text suggestion for insertion in HTML.
	 */
	static String escape(String s) {
		StringBuilder sb = new StringBuilder();
		for (char c : s.toCharArray()) {
			switch (c) {
				case '&':
					sb.append("&amp;");
					break;
				case '<':
					sb.append("&lt;");
					break;
				case '>':
					sb.append("&gt;");
					break;
				case '\u00A0':
					sb.append("&nbsp;");
					break;
				case '\u202F':
					sb.append("&#8239;");
					break;
				default:
					sb.append(c);
			}
		}
		return sb.toString();
	}

	/**
	 * Locale of the current language (Pref.KEY.LANGUAGE), french if empty or invalid.
	 */
	public static Locale localeGet() {
		String s = App.pref.getString(Pref.KEY.LANGUAGE);
		if (s == null || s.trim().isEmpty()) {
			return Locale.FRENCH;
		}
		Locale l = Locale.forLanguageTag(s.trim().replace('_', '-'));
		return l.getLanguage().isEmpty() ? Locale.FRENCH : l;
	}

}
