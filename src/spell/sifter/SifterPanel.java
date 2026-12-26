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

import api.mig.swing.MigLayout;
import api.shef.ShefEditor;
import api.shef.editors.wys.WysiwygEditor;
import i18n.I18N;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.geom.Rectangle2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Document;
import javax.swing.text.Highlighter;
import storybook.tools.swing.SwingUtil;
import storybook.ui.MIG;

/**
 * JPanel for Sifter. The HTML source is held in the field "text" (source of truth); the JTextPane
 * is only a rendering of it, because JTextPane.getText() rewrites the HTML (head, indentation, line
 * breaks) and would shift offsets.
 *
 * @author favdb
 */
public class SifterPanel extends JPanel {

	private static final String TT = "SifterPanel.";

	private String text;
	private JPanel rPanel;
	private Sifter sifter;
	private JTextPane resultArea;
	private JList resultList;
	private List<Rule> matches;
	private JButton btFixall;
	private JScrollPane resultScroll;
	private JButton btFix;
	private DefaultListModel listModel;
	private static final Highlighter.HighlightPainter PAINTER
			= new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 214, 0));
	private static final Highlighter.HighlightPainter PAINTER_TYPO
			= new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 214, 0)); // Orange/Jaune vif pour Typo/Style
	private static final Highlighter.HighlightPainter PAINTER_GRAMMAR
			= new DefaultHighlighter.DefaultHighlightPainter(new Color(173, 216, 230)); // Bleu pastel pour Grammaire
	private Object highlightTag;
	private ShefEditor shef;
	private JEditorPane editor;
	private int original;

	public SifterPanel(String text) {
		super();
		this.text = text;
		initialize();
	}

	public SifterPanel(WysiwygEditor wys) {
		super();
		this.text = wys.getText();
		this.editor = wys.getWysEditor();
		initialize();
	}

	@SuppressWarnings("unchecked")
	private void initialize() {
		sifter = new Sifter();
		setLayout(new MigLayout(MIG.WRAP1));
		//text
		if (shef == null) {
			//LOG.trace(TT + "initialize() new ShefEditor");
			shef = new ShefEditor("", "lang_all, allow, colored", text);
			shef.setCaretPosition(0);
			editor = shef.getWysiwyg().getWysEditor();
		}
		JScrollPane textScroller = new JScrollPane(editor);
		SwingUtil.setUnitIncrement(textScroller);
		textScroller.setPreferredSize(SwingUtil.getScreenSize());
		add(textScroller, MIG.GROW);
		original = editor.getText().hashCode();
		//actions panel
		rPanel = new JPanel(new MigLayout(MIG.HIDEMODE3));
		JButton analyze = new JButton(I18N.getMsg("sifter.analyze"));
		analyze.addActionListener(e -> analyzeDo());
		rPanel.add(analyze);
		btFixall = new JButton(I18N.getMsg("sifter.fix_all"));
		btFixall.addActionListener(e -> fixallDo());
		btFixall.setEnabled(false);
		rPanel.add(btFixall);
		btFix = new JButton(I18N.getMsg("sifter.fix"));
		btFix.addActionListener(e -> fixDo());
		btFix.setVisible(false);
		rPanel.add(btFix);
		add(rPanel, MIG.SPAN);
		//list of results
		resultList = new JList();
		listModel = new DefaultListModel();
		resultList.setModel(listModel);
		resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		resultList.addListSelectionListener(e -> changeSelection());
		// Renderer
		resultList.setCellRenderer(new DefaultListCellRenderer() {
			@Override
			public Component getListCellRendererComponent(JList<?> list,
					Object value, int index, boolean isSelected,
					boolean cellHasFocus) {
				JLabel label = (JLabel) super.getListCellRendererComponent(list,
						value, index, isSelected,
						cellHasFocus);
				label.setBorder(BorderFactory.createEmptyBorder(1, 2, 1, 2));
				return label;
			}
		});
		//list fixed height for 4 lines
		FontMetrics fm = resultList.getFontMetrics(resultList.getFont());
		int lineHeight = fm.getHeight(), cellHeight = lineHeight + 6;
		resultList.setFixedCellHeight(cellHeight);
		resultList.setVisibleRowCount(4);
		int minHeight = (cellHeight * 4) + 10;
		resultScroll = new JScrollPane(resultList);
		resultScroll.setPreferredSize(new Dimension(800, minHeight));
		resultScroll.setMinimumSize(new Dimension(100, minHeight));
		resultScroll.setBorder(BorderFactory
				.createTitledBorder(I18N.getColonMsg("sifter.result")));
		add(resultScroll, MIG.GROW);
	}

	/**
	 * set text
	 *
	 * @param text
	 */
	public void setText(String text) {
		this.text = text;
		shef.setText(text);
		shef.setCaretPosition(0);
	}

	/**
	 * get text
	 *
	 * @return
	 */
	public String getText() {
		return shef.getText();
	}

	/**
	 * list selection changed
	 */
	private void changeSelection() {
		int n = resultList.getSelectionModel().getMinSelectionIndex();
		highlightClear();
		if (n == -1 || matches == null || n >= matches.size()) {
			return;
		}
		btFix.setVisible(true);
		Rule rule = matches.get(n);
		int startText = rule.startOffsetTextGet();
		int endText = rule.endOffsetTextGet();
		try {
			String plain = new HtmlMapper(text).plainGet();
			if (startText < 0 || endText > plain.length() || startText >= endText) {
				return;
			}
			Document doc = editor.getDocument();
			String docText = doc.getText(0, doc.getLength());

			int[] range = docRange(plain, docText, startText, endText);
			if (range == null) { // fallback: search of the snippet
				String snippet = plain.substring(startText, endText);
				int idx = docText.indexOf(snippet, Math.max(0, startText - 10));
				if (idx == -1) {
					idx = docText.indexOf(snippet);
				}
				if (idx == -1) {
					return;
				}
				range = new int[]{idx, idx + snippet.length()};
			}
			range = extendForNbsp(docText, range[0], range[1]); // après le fallback
			highlight(range[0], range[1], rule.categoryGet());
		} catch (BadLocationException ex) {
			// nothing to highlight
		}
	}

	/**
	 * A non-breaking space (U+00A0) or narrow non-breaking space (U+202F) is almost invisible when
	 * highlighted alone: extend the range by one char on each side.
	 */
	private static int[] extendForNbsp(String doc, int start, int end) {
		String part = doc.substring(start, end);
		if (part.indexOf(' ') >= 0 || part.indexOf('\u00A0') >= 0 || part.indexOf('\u202F') >= 0) {
			start = Math.max(0, start - 1);
			end = Math.min(doc.length(), end + 1);
		}
		return new int[]{start, end};
	}

	/**
	 * Maps a range of the plain text (HtmlMapper) to a range of the JTextPane document. Both texts
	 * come from the same HTML, so their sequences of non-whitespace chars are identical; only
	 * whitespace and line breaks differ.
	 *
	 * @return {start, end} in the document, or null if the texts can't be aligned
	 */
	private static int[] docRange(String plain, String doc, int s, int e) {
		int d = 0, first = -1, last = -1;
		int p = 0;
		while (p < e) {
			char c = plain.charAt(p);
			if (Character.isWhitespace(c)) {
				p++;
				continue;
			}
			while (d < doc.length() && Character.isWhitespace(doc.charAt(d))) {
				d++;
			}
			if (d >= doc.length()) {
				return null;
			}
			int pNext = p + 1;
			if (doc.charAt(d) != c) {
				// entity unknown to HtmlMapper (ex: &eacute;) decoded by the JTextPane
				int semi = c == '&' ? plain.indexOf(';', p) : -1;
				if (semi < 0 || semi - p > 10) {
					return null;
				}
				pNext = semi + 1;
			}
			if (p >= s || pNext > s) {
				if (first == -1) {
					first = d;
				}
				last = d;
			}
			d++;
			p = pNext;
		}
		return first == -1 ? null : new int[]{first, last + 1};
	}

	private void highlight(int start, int end, Rule.CATEGORY category) {
		try {
			Highlighter.HighlightPainter painter = PAINTER_TYPO;
			if (category == Rule.CATEGORY.GRAMMAR) {
				painter = PAINTER_GRAMMAR; // Bleu pastel pour les anomalies grammaticales
			}

			highlightTag = editor.getHighlighter().addHighlight(start - 1, end + 1, painter);

			// Fait défiler le texte pour rendre la zone visible
			Rectangle2D r1 = editor.modelToView2D(start);
			Rectangle2D r2 = editor.modelToView2D(end);
			if (r1 != null) {
				Rectangle2D r = (r2 != null) ? r1.createUnion(r2) : r1;
				editor.scrollRectToVisible(r.getBounds());
			}
		} catch (BadLocationException ex) {
			// ignorer
		}
	}

	private void highlightClear() {
		if (highlightTag != null) {
			editor.getHighlighter().removeHighlight(highlightTag);
			highlightTag = null;
		}
	}

	/**
	 * do analyze
	 */
	@SuppressWarnings("unchecked")
	private void analyzeDo() {
		matches = sifter.sift(text, Sifter.localeGet());

		StringBuilder b = new StringBuilder();
		b.append(I18N.getColonMsg("sifter.result")).append(" ")
				.append(matches.size()).append(" ")
				.append(I18N.getMsg("sifter.detected"));
		resultScroll.setBorder(BorderFactory.createTitledBorder(b.toString()));
		listModel.clear();
		for (Rule match : matches) {
			listModel.addElement(match);
		}
		if (!matches.isEmpty()) {
			resultScroll.setVisible(true);
			btFixall.setEnabled(true);
		}
		btFix.setVisible(false);
	}

	/**
	 * fix all do
	 */
	private void fixallDo() {
		if (matches == null) {
			analyzeDo();
		}
		setText(sifter.apply(text, matches));
		analyzeDo();
	}

	/**
	 * fix one do
	 */
	private void fixDo() {
		ListSelectionModel lsm = resultList.getSelectionModel();
		int n = lsm.getMinSelectionIndex();
		if (n == -1) {
			return;
		}
		setText(sifter.apply(text, matches.get(n)));
		analyzeDo();
	}

	boolean isModified() {
		return original != editor.getText().hashCode();
	}

}