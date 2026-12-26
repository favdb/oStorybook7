/*
 * Copyright (C) 2017 favdb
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
package spell;

import api.mig.swing.MigLayout;
import i18n.I18N;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import resources.icons.ICONS;
import resources.icons.IconUtil;
import spell.sifter.SifterOptionsDlg;
import storybook.App;
import storybook.Const;
import storybook.Pref;
import storybook.dialog.AbsDialog;
import storybook.dialog.EditDictionaryDlg;
import storybook.tools.LOG;
import storybook.tools.file.EnvUtil;
import storybook.tools.file.FileUtil;
import storybook.tools.net.Net;
import storybook.ui.MIG;
import storybook.ui.frames.MainFrame;

/**
 * Dialog class to manage spelling functions and dictionnary
 *
 * @author favdb
 */
public class SpellDlg extends AbsDialog {

	private static String TT = "SpellDlg.";

	private static SpellDlg thisDlg;
	private static List<SpellUtil.Language> languages;
	private static String installed;
	private static JFrame frmMain;
	private static Container pane;
	private static JProgressBar barDo;
	private static JButton btnCancelLoad;
	private static JLabel txTitle, txNb;
	static String language;
	private static List<String> dicos;
	static String inFile;
	private static boolean isLoadCanceled;
	private static URL urlDico;
	private static File destDico;
	private JList<String> lsInstalled;
	private static JList<String> lsLoadable;
	private JButton btSelectLang;
	private JButton btRefresh;
	private JButton btDownload;

	/**
	 * static methode to install JOrtho functions and dictionnary, call from first start
	 */
	public static void install() {
		SpellDlg dlg = new SpellDlg(null);
		dlg.refreshDicts();
		dlg.setVisible(true);
	}

	public SpellDlg(MainFrame m) {
		super(m);
		thisDlg = this;
		initAll();
	}

	/**
	 * init context
	 */
	@Override
	public void init() {
		languages = SpellUtil.getLanguages();
	}

	/**
	 * initialize UI
	 */
	@Override
	@SuppressWarnings("unchecked")
	public void initUi() {
		setLayout(new MigLayout(MIG.WRAP, "[][]"));
		setTitle(I18N.getMsg("jortho.spelling"));
		add(initPanel1());
		add(initPanel2());
		add(getCloseButton(), MIG.get(MIG.SKIP, MIG.RIGHT));
		pack();
		setLocationRelativeTo(mainFrame);
		this.setModal(true);
	}

	/**
	 * initalize panel 1 for list of installed dictionaries and select the active one
	 *
	 * @return
	 */
	@SuppressWarnings("unchecked")
	private JPanel initPanel1() {
		JPanel panel1 = new JPanel(new MigLayout(MIG.get(MIG.FILL, MIG.INS0)));
		panel1.setBorder(BorderFactory
				.createTitledBorder(I18N.getMsg("spell.dicts.installed")));

		lsInstalled = new JList();
		initInstalled();
		lsInstalled.addListSelectionListener(evt -> btSelectLang.setEnabled(true));
		JScrollPane scroller1 = new JScrollPane();
		scroller1.setViewportView(lsInstalled);
		panel1.add(scroller1, "wrap, grow");
		btSelectLang = new JButton(I18N.getMsg("spell.select"));
		btSelectLang.setIcon(IconUtil.getIconSmall(ICONS.K.OK));
		btSelectLang.setEnabled(false);
		btSelectLang.addActionListener(evt -> applySettings());
		panel1.add(btSelectLang, "center");
		return panel1;
	}

	/**
	 * initialize panel 2 for downloading dicts and optional checker tools
	 *
	 * @return
	 */
	private JPanel initPanel2() {
		JPanel p = new JPanel(new MigLayout("", "[grow][]"));
		JPanel panel2 = new JPanel(new MigLayout(MIG.get(MIG.FILL, MIG.INS0, MIG.WRAP1)));
		panel2.setBorder(BorderFactory
				.createTitledBorder(I18N.getMsg("spell.dicts.downloadable")));
		lsLoadable = new JList<>();
		lsLoadable.addListSelectionListener(evt -> btDownload.setEnabled(true));
		JScrollPane scroller2 = new JScrollPane();
		scroller2.setViewportView(lsLoadable);
		panel2.add(scroller2, MIG.get(MIG.GROW));

		btRefresh = new JButton(I18N.getMsg("spell.dicts.refresh"));
		btRefresh.setIcon(IconUtil.getIconSmall(ICONS.K.REFRESH));
		btRefresh.addActionListener((java.awt.event.ActionEvent evt) -> {
			refreshDicts();
		});
		panel2.add(btRefresh, MIG.get(MIG.SPLIT2, MIG.CENTER));

		btDownload = new JButton(I18N.getMsg("spell.dicts.download"));
		btDownload.setIcon(IconUtil.getIconSmall(ICONS.K.AR_DOWN));
		btDownload.setEnabled(false);
		btDownload.addActionListener(evt -> loadDict());
		panel2.add(btDownload);
		p.add(panel2, MIG.SPAN);
		//button to edit user dictionnary
		JButton btUserDict = new JButton(I18N.getMsg("jortho.userDictionary"));
		btUserDict.addActionListener((ActionEvent evt) -> {
			EditDictionaryDlg dlg = new EditDictionaryDlg(mainFrame);
			dlg.setVisible(true);
		});
		p.add(btUserDict);
		JButton btOptions = new JButton(I18N.getMsg("sifter.ck_options"));
		btOptions.addActionListener((ActionEvent evt) -> {
			SifterOptionsDlg dlg = new SifterOptionsDlg(mainFrame);
			dlg.setVisible(true);
		});
		p.add(btOptions);
		return p;
	}

	/**
	 * initialize list of OkIs dictionnaries
	 */
	@SuppressWarnings("unchecked")
	private void initInstalled() {
		DefaultListModel model = new DefaultListModel();
		installed = SpellUtil.getAllDicts();
		String curLanguage = App.pref.getString(Pref.KEY.SPELL_LANG,
				Const.Spelling.none.name());
		int selLanguage = -1;
		int i = 0;
		for (SpellUtil.Language lang : languages) {
			if (installed.contains(lang.getCode())) {
				model.addElement(lang.getCode() + "=" + lang.getName());
				if (lang.getCode().equals(curLanguage.substring(0, 2))) {
					selLanguage = i;
				}
				i++;
			}
		}
		lsInstalled.setModel(model);
		lsInstalled.setSelectedIndex(selLanguage);
	}

	/**
	 * apply spelling settings
	 */
	private void applySettings() {
		String i = lsInstalled.getSelectedValue();
		for (SpellUtil.Language lang : languages) {
			if (i.equals(lang.getCode() + "=" + lang.getName())) {
				App.pref.set(Pref.KEY.SPELL_LANG.toString(),
						lang.getCode() + "," + lang.toString());
				break;
			}
		}
		//set preferences to use extended checker
		SpellUtil.registerDictionaries();
		dispose();
	}

	/**
	 * download dictionnaries list
	 */
	private void loadDict() {
		String i2 = lsLoadable.getSelectedValue().substring(0, 2);
		String lang = null;
		for (SpellUtil.Language l : languages) {
			if (i2.equals(l.getCode())) {
				lang = l.getCode();
				break;
			}
		}
		if (lang == null) {
			return;
		}
		dicos = new ArrayList<>();
		dicos.add("dictionary_" + lang + ".ortho");
		dicos.add("thesaurus_" + lang + ".ocid");
		if (lang.equals("fr")) {
			dicos.add("dictionary_" + lang + "_extent.zip");
		}

		//Create all components
		frmMain = new JFrame();
		frmMain.setUndecorated(true);
		frmMain.getRootPane().setBorder(
				BorderFactory.createCompoundBorder(
						BorderFactory.createLoweredBevelBorder(),
						BorderFactory.createRaisedBevelBorder())
		);
		frmMain.setTitle(I18N.getMsg("dlg.build.build.progress"));
		frmMain.setLocationRelativeTo(this);
		frmMain.setSize(410, 100);
		pane = frmMain.getContentPane();
		pane.setLayout(new MigLayout(MIG.WRAP));
		frmMain.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		btnCancelLoad = new JButton("Cancel");
		btnCancelLoad.addActionListener(new SpellDlg.btnCancelLoadAction());
		barDo = new JProgressBar(0, 100);
		txTitle = new JLabel("");

		//Add components to pane
		pane.add(txTitle);
		pane.add(barDo, MIG.CENTER);
		pane.add(btnCancelLoad, MIG.RIGHT);

		//Make frame visible
		frmMain.setResizable(false);
		frmMain.setVisible(true);
		frmMain.setAlwaysOnTop(true);

		new Thread(new SpellDlg.TheThread()).start();
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		// empty
	}

	/**
	 * cancel loading
	 */
	public static class btnCancelLoadAction implements ActionListener {

		@Override
		public void actionPerformed(ActionEvent e) {
			isLoadCanceled = true;
		}

	}

	/**
	 * refesh remote list of dictionnaries
	 */
	@SuppressWarnings("unchecked")
	public void refreshDicts() {
		URL url;
		try {
			url = FileUtil.toURL(Net.KEY.DICTIONARIES.toString() + "list.txt");
		} catch (MalformedURLException ex) {
			LOG.err(TT + "refreshDicts() error", ex);
			return;
		}
		String dico = "dictionary_";
		String remote = "";
		try (@SuppressWarnings("null") BufferedReader in
				= new BufferedReader(new InputStreamReader(url.openStream()))) {
			String inputLine;
			while ((inputLine = in.readLine()) != null) {
				if (inputLine.contains(dico) && inputLine.contains("ortho")) {
					String str = inputLine.substring(inputLine.indexOf(dico));
					str = str.substring(0, str.indexOf(".ortho"));
					str = str.replace(dico, "");
					remote += str + ",";
				}
			}
			in.close();
		} catch (IOException ex) {
			LOG.err(TT + "refreshDicts() error", ex);
			return;
		}
		if (remote.isEmpty()) {
			JOptionPane.showMessageDialog(this,
					I18N.getMsg("spell.no_more"),
					I18N.getMsg("warning"),
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		DefaultListModel model = new DefaultListModel();
		for (SpellUtil.Language l : languages) {
			if (remote.contains(l.getCode())) {
				model.addElement(l.getCode() + "=" + l.getName());
			}
		}
		lsLoadable.setModel(model);
	}

	private static void unzip(File zipFile, File targetDir) throws IOException {
		if (!targetDir.exists()) {
			targetDir.mkdirs();
		}
		try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
			ZipEntry zipEntry = zis.getNextEntry();
			while (zipEntry != null) {
				File newFile = new File(targetDir, zipEntry.getName());
				if (zipEntry.isDirectory()) {
					if (!newFile.isDirectory() && !newFile.mkdirs()) {
						throw new IOException("Impossible to create folder : " + newFile);
					}
				} else {
					File parent = newFile.getParentFile();
					if (!parent.isDirectory() && !parent.mkdirs()) {
						throw new IOException("Impossible to create folder : " + parent);
					}
					try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(newFile))) {
						byte[] bytesIn = new byte[4096];
						int read;
						while ((read = zis.read(bytesIn)) != -1) {
							bos.write(bytesIn, 0, read);
						}
					}
				}
				zipEntry = zis.getNextEntry();
			}
			zis.closeEntry();
		}
	}

	/**
	 * static class for threaded download
	 */
	public static class TheThread implements Runnable {

		@Override
		@SuppressWarnings("SleepWhileInLoop")
		public void run() {
			int n = 1;
			for (String dico : dicos) {
				try {
					txTitle.setText("(" + n + "/" + dicos.size() + ") " + dico);
					barDo.setValue(0);
					LOG.trace("download " + dico);
					urlDico = FileUtil.toURL(Net.KEY.DICTIONARIES.toString() + dico);
					boolean isZip = dico.endsWith(".zip");
					File targetDir = isZip ? EnvUtil.getDictionaryDir()
							: new File(EnvUtil.getPrefDir().getPath()
									+ File.separator
									+ Const.SpellCheker.USER_DICTS);

					if (!targetDir.exists()) {
						targetDir.mkdirs();
					}
					destDico = new File(targetDir, dico);
					URLConnection connection = urlDico.openConnection();
					int total = connection.getContentLength();
					barDo.setMaximum(total > 0 ? total : 100);
					barDo.setStringPainted(true);

					try (BufferedInputStream inputStream
							= new BufferedInputStream(connection.getInputStream()); BufferedOutputStream outputStream = new BufferedOutputStream(
									new FileOutputStream(destDico))) {
						int current = 0;
						int bytesRead;
						barDo.setString(current + "/" + total);
						byte[] buffer = new byte[4096];
						while ((bytesRead = inputStream.read(buffer)) != -1) {
							if (isLoadCanceled) {
								break;
							}
							outputStream.write(buffer, 0, bytesRead);
							current += bytesRead;
							if (total > 0) {
								barDo.setString(current + "/" + total);
								barDo.setValue(current);
							}
							barDo.repaint();
							Thread.sleep(1);
						}
						outputStream.flush();
					} catch (InterruptedException ex) {
						LOG.err(TT + "run() " + ex.getLocalizedMessage(), ex);
						return;
					}
					if (isLoadCanceled) {
						if (destDico.exists()) {
							destDico.delete();
						}
					} else {
						if (isZip && destDico.exists()) {
							try {
								unzip(destDico, EnvUtil.getDictionaryDir());
								destDico.delete();
								LOG.trace("Extended dictionaries installed.");
							} catch (IOException e) {
								LOG.err(TT + "UnzIp error for extended dictionaries", e);
							}
						}
						thisDlg.initInstalled();
						thisDlg.repaint();
					}
					n++;
				} catch (MalformedURLException ex) {
					LOG.err(TT + "TheThread.run() " + ex.getLocalizedMessage(), ex);
				} catch (IOException ex) {
					LOG.err(TT + "TheThread.run() missing " + ex.getLocalizedMessage());
				}
			}
			if (frmMain != null) {
				frmMain.setVisible(false);
			}
		}
	}

}
