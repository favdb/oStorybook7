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
import java.util.*;
import java.util.regex.Matcher;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import spell.sifter.Rule.CATEGORY;
import storybook.tools.LOG;

/**
 * A generic rule driven by XML template files (sifter.xml). The engine does not contain any rules:
 * everything is in the files.
 *
 * Two modes: - standard (specific = false): only the universal file (sifter.xml); - specific
 * (specific = true): the universal file, then the language files (sifter_fr.xml,
 * sifter_fr-CA.xml...) which override the universal rules with the same id.
 *
 * Convention: Each suggestion exactly replaces the range [start, end] of the match.
 */
public class RulePattern implements SifterRule {

	private static final String TT = "PatternRule.";

	private final String fileName;
	private final CATEGORY category;
	private final boolean specific;
	private final Map<String, List<SifterPattern>> cache = new HashMap<>();

	/**
	 * Rule in specific mode (universal + language files).
	 */
	public RulePattern(String fileName, CATEGORY category) {
		this(fileName, category, true);
	}

	/**
	 * @param fileName name of the XML file without extension ("sifter")
	 * @param category category of the rule
	 * @param specific true: universal + language files, false: universal file only
	 */
	public RulePattern(String fileName, CATEGORY category, boolean specific) {
		this.fileName = fileName + ".xml";
		this.category = category;
		this.specific = specific;
	}

	/**
	 * get the rule ID
	 *
	 * @return
	 */
	@Override
	public String ruleIdGet() {
		return "PATTERN_RULE:" + fileName;
	}

	/**
	 * get category of the rule
	 *
	 * @return
	 */
	@Override
	public CATEGORY categoryGet() {
		return category;
	}

	/**
	 * Clear the cache (modified user file).
	 */
	public synchronized void reload() {
		cache.clear();
	}

	/**
	 * Key of Language ("fr", "fr-CA")
	 */
	private static String keyOf(Locale locale) {
		Locale l = SifterResources.effective(locale);
		return l.getCountry().isEmpty()
				? l.getLanguage() : l.getLanguage() + "-" + l.getCountry();
	}

	/**
	 * load patterns for the given language
	 *
	 * @param locale
	 * @return
	 */
	private synchronized List<SifterPattern> getPatternsFor(Locale locale) {
		String key = keyOf(locale);
		List<SifterPattern> cached = cache.get(key);
		if (cached != null) {
			return cached;
		}
		Map<String, SifterPattern> byId = new LinkedHashMap<>();
		int n = 0;
		for (Document doc : SifterResources.load(fileName, locale, specific)) {
			loadInto(byId, doc, fileName + "#" + (++n));
		}
		List<SifterPattern> list = new ArrayList<>(byId.values());
		cache.put(key, list);
		return list;
	}

	/**
	 * load the rules of a document into a Map (a rule with the same id replaces the previous one,
	 * enabled="false" removes it)
	 *
	 * @param byId
	 * @param doc
	 * @param origin
	 */
	private void loadInto(Map<String, SifterPattern> byId, Document doc, String origin) {
		NodeList nl = doc.getElementsByTagName("rule");
		for (int i = 0; i < nl.getLength(); i++) {
			Element e = (Element) nl.item(i);
			String id = e.getAttribute("id").trim();
			try {
				if (id.isEmpty()) {
					throw new IllegalArgumentException("attribut id missing");
				}
				if ("false".equalsIgnoreCase(e.getAttribute("enabled"))) {
					byId.remove(id);
					continue;
				}
				byId.put(id, parseRule(id, e));
			} catch (IllegalArgumentException ex) {
				LOG.err(TT + "rule '" + id + "' (" + origin + ")", ex);
			}
		}
	}

	/**
	 * parse a rule
	 *
	 * @param id
	 * @param e
	 * @return
	 */
	private SifterPattern parseRule(String id, Element e) {
		String regex = required(e, "regex");
		String rawMessage = required(e, "message").trim();
		String message = resolveMessage(id, rawMessage);
		List<String> replacements = new ArrayList<>();
		NodeList rl = e.getElementsByTagName("replacement");
		for (int i = 0; i < rl.getLength(); i++) {
			replacements.add(rl.item(i).getTextContent());
		}

		int exceptGroup = 0;
		Set<String> exceptions = new HashSet<>();
		NodeList xl = e.getElementsByTagName("except");
		if (xl.getLength() > 0) {
			Element x = (Element) xl.item(0);
			String g = x.getAttribute("group").trim();
			exceptGroup = g.isEmpty() ? 1 : Integer.parseInt(g);
			for (String w : x.getTextContent().split(",")) {
				if (!w.trim().isEmpty()) {
					exceptions.add(w.trim().toLowerCase(Locale.ROOT));
				}
			}
		}

		List<String[]> examples = new ArrayList<>();
		NodeList el = e.getElementsByTagName("example");
		for (int i = 0; i < el.getLength(); i++) {
			Element x = (Element) el.item(i);
			examples.add(new String[]{unescape(x.getAttribute("incorrect")),
				unescape(x.getAttribute("correct"))});
		}
		return new SifterPattern(id, regex, message, replacements,
				exceptGroup, exceptions, examples);
	}

	private static String resolveMessage(String id, String fallback) {
		String key = "sifter.rule." + id;
		String msg = I18N.getMsg(key);
		if (msg == null || msg.trim().isEmpty() || msg.equals(key) || msg.startsWith("!")) {
			return fallback;
		}
		return msg;
	}

	/**
	 * get required tag element
	 *
	 * @param e
	 * @param tag
	 * @return
	 */
	private static String required(Element e, String tag) {
		NodeList nl = e.getElementsByTagName(tag);
		if (nl.getLength() == 0) {
			throw new IllegalArgumentException("element <" + tag + "> missing");
		}
		return nl.item(0).getTextContent();
	}

	/**
	 * analyze the given text for the given language
	 *
	 * @param text
	 * @param locale
	 * @return
	 */
	@Override
	public List<Rule> analyze(String text, Locale locale) {
		List<Rule> matches = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			return matches;
		}
		for (SifterPattern p : getPatternsFor(locale)) {
			matches.addAll(find(p, text, locale));
		}
		return matches;
	}

	/**
	 * find rules
	 *
	 * @param p
	 * @param text
	 * @param locale
	 * @return
	 */
	private List<Rule> find(SifterPattern p, String text, Locale locale) {
		List<Rule> out = new ArrayList<>();
		Locale lc = locale != null ? locale : Locale.ROOT;
		Matcher m = p.patternGet().matcher(text);
		while (m.find()) {
			if (p.exceptGroupGet() > 0 && p.exceptGroupGet() <= m.groupCount()) {
				String g = m.group(p.exceptGroupGet());
				if (g != null && p.exceptionsGet().contains(g.toLowerCase(lc))) {
					continue;
				}
			}
			List<String> suggestions = new ArrayList<>();
			for (String tpl : p.replacementsGet()) {
				suggestions.add(expand(tpl, m));
			}
			out.add(new Rule(p.idGet(),
					category,
					m.start(),
					m.end(),
					p.messageGet(),
					suggestions));
		}
		return out;
	}

	/**
	 * Auto test to verify exemples. incorrect == correct tell "don't signal".
	 *
	 * @return the list of failures (empty if all is OK)
	 */
	public List<String> selfTest(Locale locale) {
		List<String> failures = new ArrayList<>();
		for (SifterPattern p : getPatternsFor(locale)) {
			for (String[] ex : p.examplesGet()) {
				List<Rule> ms = find(p, ex[0], locale);
				String result = ex[0];
				if (!ex[0].equals(ex[1])) {
					for (int i = ms.size() - 1; i >= 0; i--) {
						Rule r = ms.get(i);
						if (r.suggestionsGet().isEmpty()) {
							continue;
						}
						result = result.substring(0, r.startOffsetTextGet())
								+ r.suggestionsGet().get(0)
								+ result.substring(r.endOffsetTextGet());
					}
				}
				if (!result.equals(ex[1])) {
					failures.add(p.idGet() + " : \"" + ex[0] + "\" -> \"" + result
							+ "\" (expecting \"" + ex[1] + "\")");
				}
			}
		}
		return failures;
	}

	/**
	 * Convert sequences of backslash-u + 4 hexa in characters.
	 */
	static String unescape(String s) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '\\' && i + 5 < s.length() && s.charAt(i + 1) == 'u') {
				try {
					sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
					i += 5;
					continue;
				} catch (NumberFormatException ignored) {
				}
			}
			sb.append(c);
		}
		return sb.toString();
	}

	/**
	 * Expand groupes $n then Unicode sequences.
	 *
	 * @param tpl
	 * @param m
	 * @return
	 */
	static String expand(String tpl, Matcher m) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < tpl.length(); i++) {
			char c = tpl.charAt(i);
			if (c == '$'
					&& i + 1 < tpl.length()
					&& Character.isDigit(tpl.charAt(i + 1))) {
				int g = tpl.charAt(i + 1) - '0';
				String v = g <= m.groupCount() ? m.group(g) : null;
				sb.append(v == null ? "" : v);
				i++;
			} else {
				sb.append(c);
			}
		}
		return unescape(sb.toString());
	}

}
