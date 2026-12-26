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
import api.shef.editors.wys.WysiwygEditor;
import i18n.I18N;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JFrame;
import javax.swing.JPanel;
import storybook.db.abs.AbstractEntity;
import storybook.db.chapter.Chapter;
import storybook.db.part.Part;
import storybook.db.scene.Scene;
import storybook.dialog.AbsDialog;
import storybook.ui.MIG;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.typist.TypistPanel;

/**
 * Dialog to use Sifter
 *
 * @author favdb
 */
public class SifterDlg extends AbsDialog {

	private static final String TT = "SifterDlg.";

	public static String launch(WysiwygEditor wys) {
		SifterDlg dlg = new SifterDlg(wys);
		dlg.setVisible(true);
		if (dlg.canceled) {
			return "";
		}
		return dlg.getText();
	}

	/**
	 * Lance Sifter sur une entité (Part, Chapter ou Scene).
	 *
	 * @return true pour continuer le traitement, false si annulé par l'utilisateur.
	 */
	public static boolean launch(MainFrame mainFrame, AbstractEntity entity) {
		if (entity instanceof Scene) {
			Scene scene = (Scene) entity;
			String ot = scene.getSummary();
			SifterDlg dlg = new SifterDlg(mainFrame, scene);
			dlg.setVisible(true);
			if (dlg.canceled) {
				return false;
			}
			String nt = dlg.getText();
			if (!java.util.Objects.equals(ot, nt)) {
				scene.setSummary(nt);
				mainFrame.getBookModel().ENTITY_Update(scene);
				mainFrame.setUpdated();
			}
			return true;
		} else if (entity instanceof Chapter) {
			for (Scene scene : mainFrame.project.scenes.findBy((Chapter) entity)) {
				if (!launch(mainFrame, scene)) {
					return false;
				}
			}
			return true;
		} else if (entity instanceof Part) {
			for (Chapter chapter : mainFrame.project.chapters.find((Part) entity)) {
				if (!launch(mainFrame, chapter)) {
					return false;
				}
			}
			return true;
		}
		return true;
	}

	public static void launch(MainFrame mainFrame, List<AbstractEntity> rows) {
		if (rows == null) {
			return;
		}
		for (AbstractEntity en : rows) {
			if (!launch(mainFrame, en)) {
				break;
			}
		}
	}

	private String text;
	private WysiwygEditor wys;
	private Scene scene;
	private SifterPanel sifterPanel;

	/**
	 * Sifter dialog for the given Scene
	 */
	public SifterDlg(MainFrame mainFrame, Scene entity) {
		super(mainFrame);
		this.scene = entity;
		this.text = scene.getSummary();
		initAll();
	}

	/**
	 * Sifter dialog for the given WysiwygEditor
	 */
	private SifterDlg(WysiwygEditor wys) {
		Container comp = wys.getParent();
		while (!(comp instanceof JFrame)) {
			comp = comp.getParent();
			if (comp == null) {
				break;
			}
			if (comp instanceof TypistPanel) {
				comp = ((TypistPanel) comp).getMainFrame();
				break;
			}
		}
		this.mainFrame = (MainFrame) comp;
		this.wys = wys;
		this.text = wys.getText();
		initAll();
	}

	@Override
	public void init() {
		//empty
	}

	/**
	 * Initialize user interface with a right sidebar
	 */
	@Override
	public void initUi() {
		setLayout(new MigLayout(MIG.get(MIG.HIDEMODE2, MIG.WRAP), "[grow][]", "[grow][]"));
		if (scene != null) {
			setTitle(I18N.getMsg("sifter") + " - " + scene.getName());
		} else {
			setTitle(I18N.getMsg("sifter"));
		}
		if (wys != null) {
			sifterPanel = new SifterPanel(wys);
		} else {
			sifterPanel = new SifterPanel(text);
		}
		add(sifterPanel, MIG.get(MIG.GROW));
		JPanel buttonPanel = new JPanel(new MigLayout("", "[][]"));
		buttonPanel.add(getCancelButton());
		buttonPanel.add(getOkButton());
		add(buttonPanel, MIG.get(MIG.NEWLINE, MIG.RIGHT, MIG.BOTTOM));
		int sz = 900;
		if (wys != null) {
			sz = wys.getSize().width;
		}
		this.setPreferredSize(new Dimension(sz, 800));
		this.pack();
		setLocationRelativeTo(mainFrame);
		setModal(true);
	}

	public void setText(String text) {
		sifterPanel.setText(text);
	}

	public String getText() {
		return sifterPanel.getText();
	}

	@Override
	public AbstractAction getOkAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (scene != null && sifterPanel.isModified()) {
					scene.setSummary(sifterPanel.getText());
					mainFrame.getBookModel().ENTITY_Update(scene);
					mainFrame.setUpdated();
				}
				dispose();
			}
		};
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//empty
	}

}
