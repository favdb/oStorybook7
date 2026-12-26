/*
 * Copyright (C) 2022 favdb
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
package storybook.exim.exporter;

import i18n.I18N;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.swing.JOptionPane;
import storybook.db.book.Book;
import storybook.db.strand.Strand;
import static storybook.exim.exporter.AbstractExport.SILENT;
import storybook.tools.DateUtil;
import storybook.tools.html.Html;
import storybook.tools.xml.XmlUtil;
import storybook.ui.frames.MainFrame;
import storybook.ui.panels.tell.episode.Episode;

/**
 * export the Episode content to HTML beautify
 *
 * @author favdb
 */
public class ExportEpisode extends AbstractExport {

	private static final String TT = "ExportEpisode";
	private List<Episode> episodes;
	private List<Strand> strands;
	private int nbStrands;

	public ExportEpisode(MainFrame m) {
		super(m, "html");
		init();
	}

	public ExportEpisode(MainFrame m, String format) {
		super(m, format);
		init();
	}

	@SuppressWarnings("unchecked")
	private void init() {
		//LOG.printInfos(TT + ".init()");
		strands = (List) mainFrame.project.getList(Book.TYPE.STRAND);
		nbStrands = strands.size();
		episodes = (List) mainFrame.project.getList(Book.TYPE.EPISODE);
	}

	/**
	 * do an export to a file
	 *
	 * @param mainFrame
	 * @param format
	 * @return true if export to file is ok
	 */
	public static boolean toFile(MainFrame mainFrame, String format) {
		//LOG.trace(TT + ".toFile(mainFrame, format='" + format + "')");
		ExportEpisode export = new ExportEpisode(mainFrame, format);
		return export.writeFile();
	}

	public static String toHtml(MainFrame mf) {
		ExportEpisode export = new ExportEpisode(mf, "html");
		return export.toHtml();
	}

	@SuppressWarnings("unchecked")
	private String toHtml() {
		String title = I18N.getColonMsg("telling.episodes") + " " + book.getTitle();
		StringBuilder buf = new StringBuilder();
		buf.append(Html.intoH(1, title, "text-align:center;"));
		buf.append(Html.P_CENTER).append(Html.intoI("("
				+ DateUtil.simpleDateTimeToString(new Date(), true)
				+ ")")).append(Html.P_E);
		// table start
		buf.append("<table>\n");
		// heading columns
		StringBuilder bx = new StringBuilder();
		bx.append(Html.intoTD(I18N.getMsg("number")));
		bx.append(Html.intoTD(I18N.getMsg("name")));
		bx.append(Html.intoTD(I18N.getMsg("chapters") + "/" + I18N.getMsg("scenes")));
		bx.append(Html.intoTD(I18N.getMsg("plot")));
		for (Strand strand : strands) {
			bx.append(Html.intoTD(strand.getName()));
		}
		buf.append(Html.intoTR(bx.toString()));
		// table content
		buf.append(getHtmlEpisodes());

		buf.append(Html.TABLE_E);
		return buf.toString();
	}

	/**
	 * write a write
	 *
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public boolean writeFile() {
		//LOG.printInfos(TT + ".writeFile()");
		String fileName = "Episodes-" + mainFrame.getBook().getTitle();
		if (askFileExists(fileName)) {
			Object[] options = {
				I18N.getMsg("replace"),
				I18N.getMsg("export.replace_add_date"),
				I18N.getMsg("cancel"),};
			int r = JOptionPane.showOptionDialog(mainFrame,
					I18N.getMsg("export.replacenew", paramExport.getFileName()),
					I18N.getMsg("export"),
					JOptionPane.YES_NO_CANCEL_OPTION,
					JOptionPane.QUESTION_MESSAGE,
					null,
					options,
					options[0]);
			switch (r) {
				case 0:
					break;
				case 1:
					SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
					fileName = fileName + formatter.format(new Date());
					break;
				case 2:
					return (false);
			}
		}
		switch (paramExport.getFormat()) {
			case "txt":
			case "csv":
				return writeTxtFile(fileName);
			case "xml":
				return writeXmlFile(fileName);
			default:
				return writeHtmlFile(fileName);
		}
	}

	@SuppressWarnings("unchecked")
	private boolean writeHtmlFile(String fileName) {
		String title = I18N.getColonMsg("telling.episodes") + " " + book.getTitle();
		setHtmlTitle(title);
		setStyleToAdd("table, th, td {"
				+ "  border: 1px solid black;"
				+ "  border-collapse: collapse;"
				+ "}");
		if (!openFile(fileName, true)) {
			return false;
		}
		writeText(toHtml());
		closeFile(SILENT);
		JOptionPane.showMessageDialog(mainFrame,
				I18N.getMsg("export.success", paramExport.getFileName()),
				I18N.getMsg("export"), JOptionPane.INFORMATION_MESSAGE);
		return true;
	}

	private String getHtmlEpisodes() {
		StringBuilder buf = new StringBuilder();
		boolean b = false;
		int col = 0;
		for (Episode episode : episodes) {
			buf.append(episode.toHtml(strands));
		}
		return buf.toString();
	}

	private boolean writeXmlFile(String fileName) {
		boolean rc = false;
		if (!openFile(fileName, true)) {
			return (false);
		}
		StringBuilder b = new StringBuilder();
		b.append("<episodes>");
		// first export all Strands
		for (Strand strand : strands) {
			b.append(strand.toXml());
		}
		// second export Episodes
		for (int i = 0; i < episodes.size(); i++) {
			Episode episode = episodes.get(i);
			b.append(episode.toXml());
		}
		b.append("</episodes>");
		writeText(XmlUtil.beautify(b.toString()));
		return rc;
	}

	private boolean writeTxtFile(String fileName) {
		if (!openFile(fileName, true)) {
			return (false);
		}
		boolean rc = false;
		for (int i = 0; i < episodes.size(); i++) {
			Episode episode = episodes.get(i);
			if (paramExport.isTxt()) {
				writeText(episode.toCsv("", "", paramExport.getTxtSeparator()));
			} else {
				writeText(episode.toCsv(paramExport.getCsvQuote(),
						paramExport.getCsvComma(), paramExport.getTxtSeparator()));
			}
			rc = true;
		}
		return rc;
	}

}
