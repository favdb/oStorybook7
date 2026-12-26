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
import i18n.I18N;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JCheckBox;
import storybook.App;
import storybook.Pref;
import storybook.dialog.AbsDialog;
import storybook.ui.MIG;
import storybook.ui.frames.MainFrame;

/**
 * JDialog for the Sifter options
 *
 * @author favdb
 */
public class SifterOptionsDlg extends AbsDialog {

	private static final String TT = "SifterOptionsDlg.";

	private JCheckBox ckJortho;
	private JCheckBox ckExternal;
	private JCheckBox ckTypo, ckRepeat, ckLong;

	public SifterOptionsDlg(MainFrame mainFrame) {
		super(mainFrame);
		initAll();
	}

	@Override
	public void init() {
		//empty
	}

	@Override
	public void initUi() {
		setLayout(new MigLayout(MIG.WRAP, "[grow]"));
		setTitle(I18N.getMsg("sifter.ck_options"));
		//option to enable/disable JOrtho inline spell checker
		add(ckJortho = new JCheckBox(I18N.getMsg("jortho.enable")));

		// option to allow external checker
		add(ckExternal = new JCheckBox(I18N.getMsg("spell.external")));

		// Other options
		add(ckTypo = new JCheckBox(I18N.getMsg("sifter.ck_typo_lib")));
		add(ckRepeat = new JCheckBox(I18N.getMsg("sifter.ck_repeat_lib")));
		add(ckLong = new JCheckBox(I18N.getMsg("sifter.ck_long_lib")));

		// Initial state
		boolean x[] = App.pref.spellOptionsGet();
		ckJortho.setSelected(x[0]);
		ckExternal.setSelected(x[1]);
		ckTypo.setSelected(x[2]);
		ckRepeat.setSelected(x[3]);
		ckLong.setSelected(x[4]);
		addOkCancel();
		pack();
		this.setLocationRelativeTo(mainFrame);
	}

	@Override
	protected AbstractAction getOkAction() {
		return new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				canceled = false;
				if (!ckJortho.isSelected()) {
					ShefEditor.setSpelling("none");
				} else {
					ShefEditor.setSpelling(App.pref.getString(Pref.KEY.SPELL_LANG));
				}
				boolean r[] = {
					ckJortho.isSelected(),
					ckExternal.isSelected(),
					ckTypo.isSelected(),
					ckRepeat.isSelected(),
					ckLong.isSelected()
				};
				App.pref.spellOptionsSet(r);
				App.pref.save();
				dispose();
			}
		};
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		//empty
	}

}
