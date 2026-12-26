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
package storybook.ui.frames.scriber;

import api.mig.swing.MigLayout;
import api.shef.ShefEditor;
import i18n.I18N;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.beans.PropertyChangeEvent;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import resources.icons.ICONS;
import resources.icons.IconUtil;
import storybook.App;
import storybook.db.chapter.Chapter;
import storybook.db.endnote.Endnote;
import storybook.db.endnote.EndnotesListDlg;
import storybook.db.scene.IntensityPanel;
import storybook.db.scene.Scene;
import storybook.db.scene.SceneStateCbModel;
import storybook.db.scene.SceneStateLCR;
import storybook.db.strand.Strand;
import storybook.review.ReviewPanel;
import storybook.tools.LOG;
import storybook.tools.Markdown;
import storybook.tools.file.TempUtil;
import storybook.tools.html.Html;
import storybook.tools.swing.ColorIcon;
import storybook.tools.swing.SwingUtil;
import storybook.ui.MIG;
import storybook.ui.SbView;
import storybook.ui.Ui;
import static storybook.ui.Ui.*;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.AbstractPanel;
import storybook.ui.panels.typist.TypistEntitiesListDlg;
import storybook.ui.panels.typist.TypistInfo;

/**
 * JPanel to edit a Scene
 *
 * @author favdb
 */
public class ScriberScene extends AbstractPanel {

	private static final String TT = "ScriberScene.";

	private static final String CHAPTER = "chapter",
			BT_IGNORE = "btIgnore", BT_SAVE = "btSave", BT_INFO = "btInfo",
			BT_STRAND = "btStrand", BT_TITLE = "btTitle",
			CB_STATUS = "cbStatus";

	private int origin, defaultHeight, saveSplit;
	private Scene scene = null;
	private Dimension screenSize;
	private ShefEditor shef;
	private Markdown mdEdit;
	private JPanel panelInfo, statusbar, tbMain;
	private JComboBox cbStatus, cbChapter;
	private JButton btShowInfo, btHide, btIgnore, btSave, btEndnotes, btStrand;
	private IntensityPanel intensityPanel;
	private boolean hiden = false, modified = false, mdType = false,
			bMarkdown, shefTB, endInit;
	private List<Endnote> endnotes;
	private JSplitPane split;
	//for review
	private ReviewPanel reviewPanel;
	private JCheckBox ckReview;
	//for info
	private TypistInfo infoPanel;
	private JTextField tfTitle;

	public ScriberScene(MainFrame mainFrame, Scene scene) {
		super(mainFrame);
		this.scene = (Scene) TempUtil.write(mainFrame, scene);
		initAll();
	}

	@Override
	public void init() {
		this.withPart = false;
		this.removeAll();
		bMarkdown = book.getMarkdown();
	}

	@Override
	public void initUi() {
		//LOG.trace(TT + "initUi()");
		endInit = false;
		setLayout(new MigLayout(MIG.get(MIG.INS0, MIG.GAP1, MIG.HIDEMODE3), "[][]"));
		screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		defaultHeight = 32;
		add(initToolbar(), MIG.get(MIG.SPAN, MIG.GROWX));
		add(initMiddle(), MIG.get(MIG.GROW));
		add(initReview(), MIG.GROW);
		add(initStatusbar(), MIG.get(MIG.NEWLINE, MIG.SPAN));
		//infosShowHide();
		sceneSet(scene);
		reviewPanel.setVisible(ckReview.isSelected());
		modified = false;
		if (bMarkdown) {
			mdEdit.initSpelling(mainFrame);
		}
		refresh();
		endInit = true;
	}

	private Markdown initMarkdown() {
		Markdown md = new Markdown("ScriberScene", Html.TYPE, "");
		md.setCaretPosition(0);
		md.setCallback(this);
		md.setView(Markdown.VIEW.TEXT);
		return md;
	}

	private ShefEditor initShef() {
		ShefEditor sh = new ShefEditor(mainFrame.project.getPath(), "lang_all, allow, colored", scene.getSummary());
		sh.getWysiwyg().addSaveButton(mainFrame);
		sh.getWysiwyg().addImportButton(mainFrame);
		sh.getWysiwyg().addLinkInternalButton(mainFrame);
		shefTB = App.pref.typistShefGet();
		sh.getWysiwyg().setShowHideTB(shefTB);
		return sh;
	}

	private JPanel initMiddle() {
		//LOG.trace(TT + "initMiddle()");
		panelInfo = new JPanel(new MigLayout());
		infoPanel = new TypistInfo(this, null);
		JScrollPane scroll = new JScrollPane(infoPanel);
		Dimension sx = SwingUtil.getScreenSize();
		scroll.setPreferredSize(new Dimension((int) (sx.width * 0.23), sx.height - (16 * 8)));
		panelInfo.add(scroll, MIG.GROW);
		JPanel p = new JPanel(new MigLayout());
		if (bMarkdown) {
			mdEdit = initMarkdown();
			split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, mdEdit, panelInfo);
		} else {
			shef = initShef();
			split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, shef, panelInfo);
		}
		split.setResizeWeight(0.65);
		split.setPreferredSize(Toolkit.getDefaultToolkit().getScreenSize());
		p.add(split, MIG.get(MIG.SPAN, MIG.GROW));
		initEndnote();
		return p;
	}

	@Override
	@SuppressWarnings("unchecked")
	public JToolBar initToolbar() {
		//LOG.trace(TT + "initToolbar()");
		super.initToolbar();
		toolbar.setFloatable(false);
		toolbar.setLayout(new MigLayout(MIG.get(MIG.FILLX, MIG.INS0, MIG.HIDEMODE3)));
		toolbar.setName(TT + "Toolbar");
		toolbar.add(initTbMain(), MIG.GROWX);
		return toolbar;
	}

	/**
	 * initalize left toolbar (title, ignore changes, save),
	 *
	 * @return
	 */
	private JPanel initTbMain() {
		//LOG.trace(TT + "initTB1()");
		tbMain = new JPanel(new MigLayout(MIG.get(MIG.INS0, MIG.GAP1)));
		tbMain.setOpaque(false);
		//title of the Scène
		tbMain.add(tfTitle = Ui.initStringField(tbMain, "tfTitle", 32, "", ""));
		tfTitle.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				onTitleChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				onTitleChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				// Généralement utilisé pour les changements de style (gras/italique)
				onTitleChanged();
			}

			private void onTitleChanged() {
				String newTitle = tfTitle.getText();
				scene.setName(newTitle);
				updatedSet();
			}
		});
		tbMain.add(new JLabel(" "));

		tbMain.add(initTb2());

		tbMain.add(new JLabel(" "), MIG.GROWX);
		// ignore changes
		tbMain.add(btIgnore = Ui.initButton(BT_IGNORE, "", ICONS.K.CANCEL,
				"discard.changes", e -> refresh()));
		// save changes
		tbMain.add(btSave = Ui.initButton(BT_SAVE, "", ICONS.K.F_SAVE,
				"file.save", e -> save()));
		return tbMain;
	}

	/**
	 * initialize second toolbar (title, chapter, status, intensity, strand)
	 *
	 * @return
	 */
	@SuppressWarnings("unchecked")
	private JPanel initTb2() {
		//LOG.trace(TT + "initTB2()");
		JPanel tb2 = new JPanel(new MigLayout(MIG.get(MIG.get(MIG.FILLX, MIG.INS0))));
		tb2.setOpaque(false);
		//panel for main infos (chapter, status, intensity, strand)
		JPanel tb21 = new JPanel(new MigLayout(MIG.INS0));
		//chapter
		tb21.add(initLabel(CHAPTER, true));
		cbChapter = Ui.initComboBox("cbChapters", "", mainFrame.project.chapters.getList(),
				null, EMPTY, ALL_NOT);
		cbChapter.setMaximumSize(new Dimension(IconUtil.getDefSize() * 24, IconUtil.getDefSize()));
		cbChapter.addItemListener(e -> changeChapter());
		tb21.add(cbChapter);
		//status
		cbStatus = new JComboBox(new SceneStateCbModel(false));
		cbStatus.setName(CB_STATUS);
		cbStatus.setSelectedIndex(scene.getStatus());
		cbStatus.setRenderer(new SceneStateLCR());
		tb21.add(initLabel("status", true));
		tb21.add(cbStatus);
		//intensity
		intensityPanel = new IntensityPanel(scene.getIntensity().get());
		tb21.add(initLabel("intensity", true));
		tb21.add(intensityPanel);
		//strand
		tb21.add(new JLabel(""), MIG.GROWX);
		tb21.add(initLabel("strands", true));
		btStrand = new JButton(new ColorIcon(scene.getStrand().getJColor(), IconUtil.getDefSize()));
		btStrand.setName(BT_STRAND);
		btStrand.setToolTipText(scene.getStrand().getName());
		btStrand.addActionListener(this);
		tb21.add(btStrand);
		tb2.add(tb21);

		// empty separator
		tb2.add(new JSeparator(), MIG.GROWX);

		// panel for ckReview and btShowInfo
		JPanel tb22 = new JPanel(new MigLayout(MIG.INS0));
		// show/hide review panel
		ckReview = Ui.initCheckBox(null, "cbComment", "comments",
				book.getReview(), BNONE, e -> ckReviewAction());
		tb22.add(ckReview);
		// show info panel
		btShowInfo = Ui.initButton(BT_INFO, "", ICONS.K.INFO_HIDE,
				"typist.show_infos", e -> doInfo());
		tb22.add(btShowInfo);

		tb2.add(tb22, MIG.RIGHT);

		return tb2;
	}

	/**
	 * initalize status bar
	 *
	 * @return
	 */
	private JPanel initStatusbar() {
		//LOG.trace(TT + "initStatusBar()");
		statusbar = new JPanel();
		statusbar.setName(TT + "Statusbar");
		statusbar.setLayout(new MigLayout(MIG.FILLX));
		statusbar.setSize(screenSize.width, defaultHeight);
		return statusbar;
	}

	/**
	 * get current scene
	 *
	 * @return
	 */
	public Scene sceneGet() {
		return this.scene;
	}

	/**
	 * get current Shef editor
	 *
	 * @return
	 */
	public ShefEditor shefGet() {
		if (bMarkdown) {
			return null;
		}
		return this.shef;
	}

	/**
	 * propety change
	 *
	 * @param evt
	 */
	@Override
	public void modelPropertyChange(PropertyChangeEvent evt) {
		//LOG.trace(TT + "modelPropertyChange(evt=" + evt.toString() + ")");
		String propName = evt.getPropertyName();
		if (propName == null
				|| "SHOWINFO".equalsIgnoreCase(propName)) {
			return;
		}
	}

	/**
	 * refresh the view
	 */
	@Override
	@SuppressWarnings("unchecked")
	public void refresh() {
		//LOG.trace(TT + "refresh()");
		if (scene == null) {
			return;
		}
		if (scene.hasChapter()) {
			cbChapter.setSelectedItem(scene.getChapter());
		} else {
			cbChapter.setSelectedIndex(0);
		}
		cbStatus.setSelectedIndex(scene.getStatus());
		intensityPanel.setValue(scene.getIntensity().get());
		//strandRefresh(scene.getStrand());
		infoPanel.refreshInfo(scene);
		setOrigin();
		refreshText();
		reviewPanel.refresh();
		setCaretPosition(0);
		repaint();
	}

	/**
	 * get the carret position
	 *
	 * @return
	 */
	public int getCaretPosition() {
		if (bMarkdown) {
			return mdEdit.getCaretPosition();
		} else {
			return shef.getWysEditor().getCaretPosition();
		}
	}

	/**
	 * set the carret position
	 *
	 * @param pos
	 */
	public void setCaretPosition(int pos) {
		if (bMarkdown) {
			mdEdit.setCaretPosition(0);
		} else {
			shef.setCaretPosition(0);
		}
	}

	/**
	 * refresh the summary text
	 */
	public void refreshText() {
		//LOG.trace(TT + "refreshText()");
		if (scene == null) {
			LOG.err("scene is null");
			return;
		}
		scene = mainFrame.project.scenes.get(scene.getId());
		int curpos = getCaretPosition();
		if (curpos < 0) {
			curpos = 0;
		}
		setText(scene.getSummary());
		if (curpos > (bMarkdown ? mdEdit.getText().length() : shef.getText().length())) {
			curpos = 0;
		}
		setCaretPosition(curpos);
		setOrigin();
	}

	/**
	 * set the summary text
	 *
	 * @param text
	 */
	public void setText(String text) {
		if (bMarkdown) {
			mdEdit.setText(text);
		} else {
			shef.setText(text);
		}
	}

	/**
	 * save the summary text
	 */
	public void saveText() {
		LOG.trace(TT + "saveText()");
		scene = mainFrame.project.scenes.get(scene.getId());
		scene.setSummary(getText());
		mainFrame.getBookController().updateEntity(scene);
		setOrigin();
	}

	/**
	 * get the summary text
	 *
	 * @return
	 */
	public String getText() {
		if (bMarkdown) {
			return mdEdit.getText();
		} else {
			return (shef.getText().isEmpty() ? Html.P_EMPTY : shef.getText());
		}
	}

	/**
	 * set the origin to detect changes
	 */
	public void setOrigin() {
		origin = scene.toDetail(1).hashCode();
	}

	/**
	 * detect if text is too large
	 *
	 * @param topText
	 * @return
	 */
	private boolean textTooLarge(String topText) {
		//LOG.trace(TT + "textToLarge(topText len=" + topText.length() + ")");
		if (topText.length() > 32767) {
			String str = I18N.getMsg("editor.text_too_large");
			JOptionPane.showMessageDialog(this, str,
					I18N.getMsg("editor"), JOptionPane.ERROR_MESSAGE);
			return (true);
		}
		return (false);
	}

	/**
	 * check if modified
	 *
	 * @return
	 */
	public int askModified() {
		//LOG.trace(TT + "askModified()");
		if (scene != null && endInit) {
			String topText = getText();
			int nhash = topText.hashCode();
			if (origin != nhash) {
				if (textTooLarge(topText)) {
					return (JOptionPane.CANCEL_OPTION);
				}
				updatedSet();
			}
		}
		if (modified && endInit) {
			final Object[] options = {
				I18N.getMsg("save.changes"),
				I18N.getMsg("discard.changes"),
				I18N.getMsg("cancel")
			};
			String str = I18N.getMsg("save.or.discard.changes") + "\n\n"
					+ I18N.getMsg(scene.getObjType().toString()) + ": "
					+ scene.toString() + "\n\n";
			int n = JOptionPane.showOptionDialog(this, str, I18N.getMsg("save.changes.title"),
					JOptionPane.YES_NO_CANCEL_OPTION,
					JOptionPane.QUESTION_MESSAGE, null, options, options[2]);
			switch (n) {
				case JOptionPane.CANCEL_OPTION:
					return JOptionPane.CANCEL_OPTION;
				case JOptionPane.YES_OPTION:
					save();
					break;
				case JOptionPane.NO_OPTION:
					break;
				default:
					break;
			}
		}
		return JOptionPane.YES_OPTION;
	}

	/**
	 * save all changes
	 *
	 * @return
	 */
	private boolean save() {
		LOG.trace(TT + "save()");
		App.pref.typistShefSet(shef.getWysiwyg().getShowHideTB());
		String topText = getText();
		if (!Html.htmlToText(topText).isEmpty()) {
			topText = topText.replace("--", "—&nbsp;");
			if (textTooLarge(topText)) {
				return (false);
			}
		}
		Chapter c = null;
		if (cbChapter.getSelectedIndex() > 0) {
			c = (Chapter) cbChapter.getSelectedItem();
		}
		scene.setChapter(c);
		scene.setSummary(topText);
		scene.setStatus(cbStatus.getSelectedIndex());
		scene.setIntensity(intensityPanel.getValue());
		mainFrame.getBookController().updateEntity(scene);
		updatedReset();
		return true;
	}

	/**
	 * set buttons
	 */
	public void setButtons() {
		int hash = getText().hashCode();
		if (origin != hash) {
			modified = true;
		}
		if (toolbar != null) {
			btSave.setEnabled(modified);
			btIgnore.setEnabled(modified);
		}
	}

	/**
	 * set update flag
	 */
	public void updatedSet() {
		modified = true;
		setButtons();
		if (getParent() instanceof SbView) {
			((SbView) getParent()).setTitle(tfTitle.getText(), true);
		}
	}

	/**
	 * reset update flag
	 */
	public void updatedReset() {
		modified = false;
		this.origin = scene.toDetail(1).hashCode();
		setButtons();
	}

	/**
	 * close the Scene
	 */
	public void sceneClose() {
		//LOG.trace(TT + "sceneClose()");
		if (modified) {
			save();
		}
		if (scene != null) {
			TempUtil.remove(mainFrame, scene, true);
		}
	}

	/**
	 * save temporary
	 */
	public void tempSave() {
		//LOG.trace(TT + "tempSave()");
		String svt = scene.getSummary();
		scene.setSummary(getText());
		TempUtil.write(mainFrame, scene);
		scene.setSummary(svt);
	}

	/**
	 * do showing info panel
	 */
	private void doInfo() {
		//LOG.trace(TT + "doInfo()");
		infosShowHide();
	}

	/**
	 * performed action
	 *
	 * @param evt
	 */
	@Override
	public void actionPerformed(ActionEvent evt) {
		//LOG.trace(TT + "actionPerformed(evt=" + evt.toString() + ")");
		JComponent source = (JComponent) evt.getSource();
		switch (source.getName()) {
			default:
				break;
		}
	}

	/**
	 * show/hide info panel
	 */
	private void infosShowHide() {
		//LOG.trace(TT + "infosShowHide()");
		if (panelInfo.isVisible()) {
			saveSplit = split.getDividerLocation();
		}
		panelInfo.setVisible(!panelInfo.isVisible());
		if (panelInfo.isVisible()) {
			btShowInfo.setIcon(IconUtil.getIconSmall(ICONS.K.INFO_HIDE));
			split.setDividerLocation(saveSplit);
		} else {
			btShowInfo.setIcon(IconUtil.getIconSmall(ICONS.K.INFO));
		}
		split.setEnabled(panelInfo.isVisible());
	}

	/**
	 * set the current Scene
	 *
	 * @param s
	 */
	private void sceneSet(Scene s) {
		//LOG.trace(TT + "setScene()");
		if (s.equals(scene)) {
			return;
		}
		System.gc();
		scene = s;
		refresh();
		reviewPanel.setScene(s);
		setCaretPosition(0);
		updatedReset();
		setOrigin();
	}

	/**
	 * get a MenuItem with the given name
	 *
	 * @param name
	 * @return
	 */
	private JMenuItem getMenuItem(String name) {
		JMenuItem m = new JMenuItem(I18N.getMsg(name));
		m.setName(name);
		m.setText(I18N.getMsg(name));
		m.setIcon(IconUtil.getIconSmall(ICONS.K.NEW));
		m.addActionListener(this);
		return m;
	}

	/**
	 * get a MenuItem for the given Strand
	 *
	 * @param strand
	 * @return
	 */
	private JMenuItem getMenuItem(Strand strand) {
		JMenuItem m = new JMenuItem(strand.getName());
		m.setName("strand_" + strand.getId().toString());
		m.setIcon(new ColorIcon(strand.getJColor(), IconUtil.getDefSize()));
		m.addActionListener(this);
		return m;
	}

	private void strandsAction() {
		//LOG.trace(TT + "strandsAction()");
		TypistEntitiesListDlg dlg = new TypistEntitiesListDlg(this, scene, "strand");
		dlg.setModal(true);
		dlg.setVisible(true);
		if (!dlg.isCanceled()) {
			scene.setStrands(dlg.getStrands());
			updatedSet();
		}
	}

	/**
	 * initialize the Review panel, not usable for Markdown
	 *
	 * @return
	 */
	private JPanel initReview() {
		LOG.trace(TT + "initReview()");
		if (bMarkdown) {

		} else {
			shef.wysEditorGet().tb2Get().addSeparator();
		}
		reviewPanel = new ReviewPanel(mainFrame, this);
		reviewPanel.setVisible(book.getReview());
		return reviewPanel;
	}

	/**
	 * initialize the endnote functions not visible for Markdown
	 *
	 * @return a JButton for activate the list of Endnotes
	 */
	@SuppressWarnings("unchecked")
	private void initEndnote() {
		LOG.trace(TT + "initEndnote()");
		if (!bMarkdown) {
			endnotes = mainFrame.project.endnotes.find(Endnote.TYPE.ENDNOTE, scene);
			btEndnotes = Endnote.getButtonAdd(e -> {
				Endnote.create(mainFrame, Endnote.TYPE.ENDNOTE, scene, shef);
				endnotes = mainFrame.project.endnotes.find(Endnote.TYPE.ENDNOTE, scene);
				btEndnotes.setEnabled(!endnotes.isEmpty());
			});
			shef.wysEditorGet().tb2Get().add(btEndnotes);
			btEndnotes = Endnote.getButtonShow(e -> EndnotesListDlg.showDlg(mainFrame, 0, scene));
			btEndnotes.setEnabled(!endnotes.isEmpty());
		}
	}

	/**
	 * show/hide review panel
	 */
	private void ckReviewAction() {
		//LOG.trace(TT + "changeCkReview()");
		book.setReview(!book.getReview());
		reviewPanel.setVisible(book.getReview());
	}

	/**
	 * reset modified flag
	 */
	public void resetModified() {
		this.modified = false;
	}

	private void changeChapter() {
		updatedSet();
	}

}
