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
package storybook.ui.panels.typist;

import api.shef.ShefEditor;
import javax.swing.JComponent;
import storybook.tools.html.Html;

/**
 * adapter for Shef editor
 *
 * @author favdb
 */
public class ShefEditorAdapter implements TypistEditorInterface {

	private final ShefEditor shefEditor;
	private int initialHash;

	public ShefEditorAdapter(ShefEditor shefEditor) {
		this.shefEditor = shefEditor;
		this.initialHash = getNormalizedText().hashCode();
	}

	private String getNormalizedText() {
		String text = shefEditor.getText();
		return (text == null || text.isEmpty()) ? Html.P_EMPTY : text.trim();
	}

	@Override
	public String getText() {
		return shefEditor.getText();
	}

	@Override
	public void setText(String text) {
		shefEditor.setText(text);
		resetModified();
	}

	@Override
	public int getCaretPosition() {
		return shefEditor.getWysEditor().getCaretPosition();
	}

	@Override
	public void setCaretPosition(int pos) {
		shefEditor.setCaretPosition(pos);
	}

	@Override
	public JComponent getComponent() {
		return shefEditor;
	}

	@Override
	public boolean isModified() {
		return getNormalizedText().hashCode() != initialHash;
	}

	@Override
	public void resetModified() {
		this.initialHash = getNormalizedText().hashCode();
	}

}
