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
package storybook.dialog;

import api.mig.swing.MigLayout;
import i18n.I18N;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import resources.icons.IconUtil;
import storybook.App;
import storybook.db.book.BookUtil;
import storybook.project.Project;
import storybook.tools.LOG;
import storybook.ui.MIG;

/**
 * class for the Dashboard
 *
 * @author favdb
 */
public class DashboardDlg extends AbsDialog {

	private static final Color BACKGROUND = new Color(0xFFE0B2),
			TITLE_COLOR = new Color(0x2c3e50),
			GRAY = new Color(0x7f8c8d),
			WORDS_COLOR = new Color(0x34495e);
	private final int fntsz = App.fonts.defGet().getSize();
	private final Project proj;
	private JLabel lbText;

	public DashboardDlg(Project project) {
		this.proj = project;
		initAll();
	}

	@Override
	public void init() {
		//empty
	}

	@Override
	public void initUi() {
		getRootPane().registerKeyboardAction(
				e -> dispose(),
				KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				JComponent.WHEN_IN_FOCUSED_WINDOW);
		setLayout(new MigLayout(MIG.get(MIG.HIDEMODE3, MIG.WRAP1),
				"[grow,fill]", "[grow,fill][]"));
		JLabel lbLogo = new JLabel((ImageIcon) IconUtil.getIcon("banner"));
		add(lbLogo, MIG.CENTER);
		add(buildContent());
		JButton bt = new JButton(I18N.getMsg("close"));
		bt.addActionListener(e -> dispose());
		add(bt, MIG.get(MIG.RIGHT, "gap 8 12 6 8"));
		lbText = new JLabel(" ");
		lbText.setForeground(GRAY);
		lbText.setFont(lbText.getFont().deriveFont(Font.ITALIC));
		add(lbText, MIG.get(MIG.GROWX, "gap 12 8 6 8"));
		getContentPane().setBackground(BACKGROUND);
		pack();
		setLocationRelativeTo(null);
		setModal(false);
	}

	private JPanel buildContent() {
		JPanel p = new JPanel(new MigLayout(MIG.get(MIG.INS1, MIG.WRAP + "3", MIG.FILLX),
				"[grow,fill,sg c][grow,fill,sg c][grow,fill,sg c]"));
		p.setBackground(BACKGROUND);
		// Title
		JLabel title = new JLabel(proj.book.getTitle());
		title.setFont(title.getFont().deriveFont(Font.BOLD, fntsz * 2));
		title.setForeground(TITLE_COLOR);
		p.add(title, MIG.get(MIG.SPAN + " 3", MIG.CENTER));
		JLabel sub = new JLabel(I18N.getMsg("dashboard.key_number"));
		sub.setFont(sub.getFont().deriveFont(fntsz * 1));
		sub.setForeground(GRAY);
		p.add(sub, MIG.get(MIG.SPAN + " 3", "gapbottom 6", MIG.CENTER));
		// Line 1
		p.add(statCard("chapters", "#3498db", proj.chapters.getCount()), MIG.GROWY);
		p.add(statCard("scenes", "#9b59b6", proj.scenes.getCount()), MIG.GROWY);
		p.add(statCard("strands", "#e67e22", proj.strands.getCount()), MIG.GROWY);
		// Line 2
		p.add(statCard("persons", "#2ecc71", proj.persons.getCount()), MIG.GROWY);
		p.add(statCard("locations", "#e74c3c", proj.locations.getCount()), MIG.GROWY);
		p.add(statCard("items", "#1abc9c", proj.items.getCount()), MIG.GROWY);
		// Line 3
		p.add(statCard("ideas", "#f1c40f", proj.ideas.getCount()),
				MIG.get(MIG.SPAN, MIG.SPLIT2, MIG.GROWY));
		p.add(statCard("memos", "#8e44ad", proj.memos.getCount()),
				MIG.get(MIG.GROWY, MIG.WRAP));
		// Words / characters
		int words = BookUtil.getNbWords(proj);
		int chars = BookUtil.getNbChars(proj);
		JPanel wordsBody = new JPanel(new MigLayout(MIG.get(MIG.INS0, MIG.WRAP1),
				"[center, grow]"));
		wordsBody.setOpaque(false);
		wordsBody.add(valueLabel(fmt(words), 30, TITLE_COLOR.darker()));
		JLabel c = new JLabel("(" + fmt(chars) + " " + I18N.getMsg("chars") + ")");
		c.setFont(c.getFont().deriveFont(Font.PLAIN, 15f));
		c.setForeground(GRAY);
		wordsBody.add(c);
		p.add(new ShadowCard(WORDS_COLOR, I18N.getMsg("words"), wordsBody),
				MIG.get(MIG.SPAN + " 3", MIG.GROWX));
		return p;
	}

	public void setText(String s) {
		LOG.trace(s);
		if (lbText == null) {
			return;
		}
		Runnable r = () -> {
			lbText.setText(s);
			lbText.paintImmediately(0, 0, lbText.getWidth(), lbText.getHeight());
		};
		if (SwingUtilities.isEventDispatchThread()) {
			r.run();
		} else {
			SwingUtilities.invokeLater(r);
		}
	}

	/**
	 * get a ShadowCard
	 *
	 * @param key
	 * @param hexColor
	 * @param value
	 * @return
	 */
	private ShadowCard statCard(String key, String hexColor, int value) {
		return new ShadowCard(Color.decode(hexColor), I18N.getMsg(key),
				valueLabel(String.valueOf(value),
						App.fonts.defGet().getSize() * 3,
						Color.BLACK));
	}

	/**
	 * JLabel for a value
	 *
	 * @param text
	 * @param size
	 * @param color
	 * @return
	 */
	private static JLabel valueLabel(String text, float size, Color color) {
		JLabel l = new JLabel(text, SwingConstants.CENTER);
		l.setFont(l.getFont().deriveFont(Font.BOLD, size));
		l.setForeground(color);
		return l;
	}

	/**
	 * format number
	 */
	private String fmt(int n) {
		return String.format("%,d", n).replace('\u202f', '\u00a0');
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//empty
	}

	/**
	 * Shadow card : background color white, rounded border, colored bar on left, shadow,
	 * title in grayed upercase and a content.
	 */
	private static class ShadowCard extends JPanel {

		private static final int SHADOW = 8,
				ARC = 16,
				BAR = 8,
				SHADOW_OFFSET_Y = 2;

		private final Color barColor;

		ShadowCard(Color barColor, String title, JComponent body) {
			this.barColor = barColor;
			setOpaque(false);
			setLayout(new MigLayout(MIG.get(MIG.INS0, MIG.WRAP1),
					"[center, grow, fill]"));
			setBorder(BorderFactory.createEmptyBorder(
					SHADOW + 12,
					SHADOW + BAR + 12,
					SHADOW + 12 + SHADOW_OFFSET_Y,
					SHADOW + 12));
			JLabel t = new JLabel(title.toUpperCase(), SwingConstants.CENTER);
			t.setFont(t.getFont().deriveFont(Font.BOLD,
					App.fonts.defGet().getSize() * 0.9f));
			t.setForeground(GRAY);
			add(t);
			add(body);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			try {
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
						RenderingHints.VALUE_ANTIALIAS_ON);
				int x = SHADOW, y = SHADOW;
				int w = getWidth() - 2 * SHADOW,
						h = getHeight() - 2 * SHADOW - SHADOW_OFFSET_Y;
				for (int i = SHADOW; i >= 1; i--) {
					int alpha = 14 - i;
					g2.setColor(new Color(0, 0, 0, Math.max(alpha, 2)));
					g2.fillRoundRect(x - i, y - i + SHADOW_OFFSET_Y,
							w + 2 * i, h + 2 * i, ARC + 2 * i, ARC + 2 * i);
				}
				RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, w, h, ARC, ARC);
				g2.setColor(Color.WHITE);
				g2.fill(shape);
				g2.setClip(shape);
				g2.setColor(barColor);
				g2.fillRect(x, y, BAR, h);
			} finally {
				g2.dispose();
			}
			super.paintComponent(g);
		}
	}

}
