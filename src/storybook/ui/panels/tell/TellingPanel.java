/*
 * Copyright (C) 2023 favdb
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
package storybook.ui.panels.tell;

import storybook.ui.panels.tell.Tell_Vogler;
import storybook.ui.panels.tell.Tell_Freytag;
import storybook.ui.panels.tell.Tell_Abstract;
import storybook.ui.panels.tell.Tell_Triple9;
import storybook.ui.panels.tell.Tell_Three;
import api.mig.swing.MigLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.beans.PropertyChangeEvent;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;
import storybook.App;
import storybook.db.chapter.Chapter;
import storybook.db.idea.Idea;
import storybook.db.scene.Scene;
import storybook.ui.MIG;
import storybook.ui.Ui;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.AbstractPanel;

/**
 * AbstractPanel for Telling
 *
 * @author favdb
 */
public class TellingPanel extends AbstractPanel {

	private static final String TT = "TellingPanel.";

	public final TELLTYPE type;
	public Tellings tellings;
	private JCheckBox ideasCk, chaptersCk, scenesCk;
	public Tell_Abstract telling;
	private String oldOptions = "";

	public enum ACT {
		CK_PARTS, CK_CHAPTERS, CK_SCENES, NONE;
	}

	public enum TELLTYPE {
		THREE, FREYTAG, VOGLER, TRIPLE9;

		@Override
		public String toString() {
			return name().toLowerCase();
		}
	}

	public TellingPanel(MainFrame mainFrame, TELLTYPE type) {
		super(mainFrame);
		this.type = type;
	}

	/**
	 * initialize
	 */
	@Override
	public void init() {
		tellings = mainFrame.project.getTellings();
	}

	/**
	 * initialize the UI
	 */
	@Override
	public void initUi() {
		setLayout(new MigLayout(MIG.FILL));
		setPreferredSize(new Dimension(1024, 800));
		initToolbar();
		//activate toolbar if needed
		//add(toolbar, MIG.get(MIG.SPAN, MIG.GROWX));
		switch (type) {
			case THREE:
				telling = new Tell_Three(this);
				break;
			case FREYTAG:
				telling = new Tell_Freytag(this);
				break;
			case TRIPLE9:
				telling = new Tell_Triple9(this);
				break;
			case VOGLER:
				telling = new Tell_Vogler(this);
				break;
		}
		JScrollPane scroll = new JScrollPane(telling);
		add(scroll, MIG.GROW);
	}

	/**
	 * initialize the tool bar
	 *
	 * @return
	 */
	@Override
	public JToolBar initToolbar() {
		super.initToolbar();
		toolbar.setLayout(new MigLayout(MIG.get(MIG.HIDEMODE3)));
		toolbar.setFloatable(false);
		oldOptions = App.pref.storyGetOptions(type.toString());
		// add JCheckBox to show Ideas, Chapters and Scenes
		JPanel ckPanel = new JPanel(new MigLayout());
		ckPanel.add(ideasCk = initCK("ideas", 0));
		ckPanel.add(chaptersCk = initCK("chapters", 1));
		ckPanel.add(scenesCk = initCK("scenes", 2));
		toolbar.add(ckPanel);

		return toolbar;
	}

	private JCheckBox initCK(String name, int n) {
		JCheckBox ck = new JCheckBox();
		ck = Ui.initCheckBox(null, "ck_" + name, name, true, "");
		ck.setSelected(oldOptions.charAt(n) == '1');
		ck.addActionListener(e -> refresh());
		return ck;
	}

	/**
	 * check if ideas is selected to show
	 *
	 * @return
	 */
	public boolean ckIdeaIs() {
		return (ideasCk != null ? ideasCk.isSelected() : false);
	}

	/**
	 * chack if chapters is selected to show
	 *
	 * @return
	 */
	public boolean ckChaptersIs() {
		return (chaptersCk != null ? chaptersCk.isSelected() : false);
	}

	/**
	 * check if scenes is selected to show
	 *
	 * @return
	 */
	public boolean ckScenesIs() {
		return (scenesCk != null ? scenesCk.isSelected() : false);
	}

	/**
	 * save the options (ckIdeas, ckChapters, ckScenes)
	 */
	private void saveOptions() {
		String s = (ideasCk.isSelected() ? "1" : "0")
				+ (chaptersCk.isSelected() ? "1" : "0")
				+ (scenesCk.isSelected() ? "1" : "0");
		if (!s.equals(oldOptions)) {
			App.pref.storySetOptions(type.toString(), s);
			mainFrame.setUpdated();
			oldOptions = s;
		}
	}

	/**
	 * refresh
	 */
	@Override
	public void refresh() {
		//LOG.trace(TT + "refresh()");
		saveOptions();
		telling.refresh();
		revalidate();
		repaint();
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//empty
	}

	@Override
	public void modelPropertyChange(PropertyChangeEvent evt) {
		//LOG.trace(TT + "modelPropertyChange(evt=" + evt.toString() + ") for " + type.toString());
		String pname = evt.getPropertyName();
		if ("SHOWINFO".equals(pname)) {
			return;
		}
		Object obj = (evt.getNewValue() != null ? evt.getNewValue() : evt.getOldValue());
		if ("REFRESH".equals(pname)
				|| obj instanceof Idea
				|| obj instanceof Chapter
				|| obj instanceof Scene) {
			refresh();
		}
	}

}
