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
 */package spell.sifter;

import i18n.I18N;
import java.util.List;

/**
 * Rule class
 *
 * @author favdb
 */
public class Rule {

	public enum CATEGORY {
		ALL,
		TYPOGRAPHY,
		GRAMMAR,
		STYLE,
		SPELLING
	}

	private String ruleId;
	private CATEGORY category;
	private int startOffsetText;
	private int endOffsetText;
	private int startOffsetHtml;
	private int endOffsetHtml;
	private String message;
	private List<String> suggestions;

	public Rule(String ruleId, CATEGORY category, int startOffsetText, int endOffsetText,
			String message, List<String> suggestions) {
		this.ruleId = ruleId;
		this.category = category;
		this.startOffsetText = startOffsetText;
		this.endOffsetText = endOffsetText;
		this.message = message;
		this.suggestions = suggestions;
	}

	// Getters & Setters
	public String ruleIdGet() {
		return ruleId;
	}

	public void ruleIdSet(String ruleId) {
		this.ruleId = ruleId;
	}

	public CATEGORY categoryGet() {
		return category;
	}

	public void categorySet(CATEGORY category) {
		this.category = category;
	}

	public int startOffsetTextGet() {
		return startOffsetText;
	}

	public void startOffsetTextSet(int startOffsetText) {
		this.startOffsetText = startOffsetText;
	}

	public int endOffsetTextGet() {
		return endOffsetText;
	}

	public void endOffsetTextSet(int endOffsetText) {
		this.endOffsetText = endOffsetText;
	}

	public int startOffsetHtmlGet() {
		return startOffsetHtml;
	}

	public void startOffsetHtmlSet(int startOffsetHtml) {
		this.startOffsetHtml = startOffsetHtml;
	}

	public int endOffsetHtmlGet() {
		return endOffsetHtml;
	}

	public void endOffsetHtmlSet(int endOffsetHtml) {
		this.endOffsetHtml = endOffsetHtml;
	}

	public String messageGet() {
		return message;
	}

	public void messageSet(String message) {
		this.message = message;
	}

	public List<String> suggestionsGet() {
		return suggestions;
	}

	public void suggestionsSet(List<String> suggestions) {
		this.suggestions = suggestions;
	}

	@Override
	public String toString() {
		StringBuilder b = new StringBuilder();
		b.append(this.messageGet())
				.append(" (")
				.append(I18N.getMsg("sifter.position",
						new Object[]{
							(Integer) this.startOffsetTextGet(),
							(Integer) this.endOffsetTextGet()}))
				.append(")");
		return b.toString();
	}

}
