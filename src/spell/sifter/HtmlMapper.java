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

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Converts an HTML string to plain text while keeping, for each plain char, the range [start, end)
 * it comes from in the HTML source. This lets the rules work on plain text and the results be
 * mapped back onto the HTML.
 *
 * - tags are removed (inline tags produce nothing, block tags produce a '\n') -
 * head/style/script/title content and comments are ignored - entities are decoded (&amp;nbsp;
 * becomes U+00A0, etc.) - whitespace runs containing a line break are collapsed to one space
 * (pretty-printed source), other runs of spaces are kept as typed.
 *
 * @author favdb
 */
public class HtmlMapper {

	private static final Set<String> BLOCK = Collections.unmodifiableSet(new HashSet<>(
			Arrays.asList(
					"p", "div", "br", "hr", "pre", "blockquote", "address",
					"h1", "h2", "h3", "h4", "h5", "h6",
					"ul", "ol", "li", "dl", "dt", "dd",
					"table", "caption", "thead", "tbody", "tfoot", "tr", "td", "th",
					"section", "article", "header", "footer", "nav", "aside",
					"figure", "figcaption", "form", "fieldset", "legend")));
	private static final Set<String> SKIP = Collections.unmodifiableSet(new HashSet<>(
			Arrays.asList("head", "style", "script", "title")));

	private final String html;
	private final StringBuilder plain = new StringBuilder();
	private final int[] starts;
	private final int[] ends;

	public HtmlMapper(String html) {
		this.html = html == null ? "" : html;
		// each plain char consumes at least one html char, so html length is enough
		this.starts = new int[this.html.length() + 1];
		this.ends = new int[this.html.length() + 1];
		parse();
	}

	public String htmlGet() {
		return html;
	}

	public String plainGet() {
		return plain.toString();
	}

	/**
	 * HTML offset of the plain char at the given offset.
	 */
	public int htmlStart(int plainOffset) {
		if (plain.length() == 0 || plainOffset >= plain.length()) {
			return html.length();
		}
		return starts[Math.max(plainOffset, 0)];
	}

	/**
	 * HTML offset just after the plain char preceding the given (exclusive) end.
	 */
	public int htmlEnd(int plainEnd) {
		if (plainEnd <= 0) {
			return htmlStart(0);
		}
		if (plainEnd > plain.length()) {
			return html.length();
		}
		return ends[plainEnd - 1];
	}

	private void parse() {
		int n = html.length();
		int i = 0;
		while (i < n) {
			char c = html.charAt(i);
			if (c == '<') {
				int end = tagEnd(i);
				if (end > 0) {
					i = handleTag(i, end);
					continue;
				}
			} else if (c == '&') {
				int semi = html.indexOf(';', i + 1);
				if (semi > 0 && semi - i <= 10) {
					int cp = decodeEntity(html.substring(i + 1, semi));
					if (cp >= 0) {
						for (char ch : Character.toChars(cp)) {
							add(ch, i, semi + 1);
						}
						i = semi + 1;
						continue;
					}
				}
			} else if (Character.isWhitespace(c)) {
				int j = i;
				boolean lineBreak = false;
				while (j < n && Character.isWhitespace(html.charAt(j))) {
					if (html.charAt(j) == '\n' || html.charAt(j) == '\r') {
						lineBreak = true;
					}
					j++;
				}
				if (lineBreak) {
					char last = plain.length() == 0 ? '\n' : plain.charAt(plain.length() - 1);
					if (last != '\n' && last != ' ') {
						add(' ', i, j);
					}
				} else {
					for (int k = i; k < j; k++) {
						add(html.charAt(k), k, k + 1);
					}
				}
				i = j;
				continue;
			}
			add(c, i, i + 1);
			i++;
		}
	}

	private void add(char c, int s, int e) {
		starts[plain.length()] = s;
		ends[plain.length()] = e;
		plain.append(c);
	}

	/**
	 * @return index just after the closing '>' of the tag starting at i, or -1 if this '<' is not a
	 * tag.
	 */
	private int tagEnd(int i) {
		int n = html.length();
		if (html.startsWith("<!--", i)) {
			int e = html.indexOf("-->", i + 4);
			return e < 0 ? n : e + 3;
		}
		int p = i + 1;
		if (p < n && html.charAt(p) == '/') {
			p++;
		}
		if (p >= n || !(Character.isLetter(html.charAt(p)) || html.charAt(p) == '!')) {
			return -1;
		}
		char quote = 0;
		for (int k = p; k < n; k++) {
			char c = html.charAt(k);
			if (quote != 0) {
				if (c == quote) {
					quote = 0;
				}
			} else if (c == '"' || c == '\'') {
				quote = c;
			} else if (c == '>') {
				return k + 1;
			}
		}
		return -1;
	}

	/**
	 * @return the index where parsing must continue
	 */
	private int handleTag(int start, int end) {
		int p = start + 1;
		boolean closing = html.charAt(p) == '/';
		if (closing) {
			p++;
		}
		int q = p;
		while (q < end && Character.isLetterOrDigit(html.charAt(q))) {
			q++;
		}
		String name = html.substring(p, q).toLowerCase(Locale.ROOT);
		boolean selfClosing = html.charAt(end - 2) == '/';
		int next = end;
		if (!closing && !selfClosing && SKIP.contains(name)) {
			int close = indexOfIgnoreCase("</" + name, end);
			if (close >= 0) {
				int gt = html.indexOf('>', close);
				next = gt < 0 ? html.length() : gt + 1;
			} else {
				next = html.length();
			}
		}
		if (BLOCK.contains(name) && plain.length() > 0
				&& plain.charAt(plain.length() - 1) != '\n') {
			add('\n', start, next);
		}
		return next;
	}

	private int indexOfIgnoreCase(String s, int from) {
		for (int i = from; i + s.length() <= html.length(); i++) {
			if (html.regionMatches(true, i, s, 0, s.length())) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * @return the code point of the entity (without '&' and ';'), or -1
	 */
	private static int decodeEntity(String name) {
		if (name.isEmpty()) {
			return -1;
		}
		if (name.charAt(0) == '#') {
			try {
				int cp = (name.length() > 1 && (name.charAt(1) == 'x' || name.charAt(1) == 'X'))
						? Integer.parseInt(name.substring(2), 16)
						: Integer.parseInt(name.substring(1));
				return Character.isValidCodePoint(cp) ? cp : -1;
			} catch (NumberFormatException ex) {
				return -1;
			}
		}
		switch (name) {
			case "nbsp":
				return '\u00A0';
			case "amp":
				return '&';
			case "lt":
				return '<';
			case "gt":
				return '>';
			case "quot":
				return '"';
			case "apos":
				return '\'';
			case "laquo":
				return '\u00AB';
			case "raquo":
				return '\u00BB';
			case "hellip":
				return '\u2026';
			case "mdash":
				return '\u2014';
			case "ndash":
				return '\u2013';
			case "lsquo":
				return '\u2018';
			case "rsquo":
				return '\u2019';
			case "ldquo":
				return '\u201C';
			case "rdquo":
				return '\u201D';
			case "thinsp":
				return '\u2009';
			default:
				return -1;
		}
	}
}
