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
package storybook.tools.html;

import java.awt.Font;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import resources.MainResources;
import storybook.App;
import storybook.db.book.BookParam;
import storybook.db.book.BookParamWeb;
import storybook.db.book.WEB_SUMMARY;
import storybook.tools.LOG;
import storybook.tools.file.FileUtil;
import static storybook.tools.html.Html.*;
import storybook.tools.swing.LaF;

/**
 * class to get CSS from various source
 *
 * @author favdb
 */
public class CSS {

	private static final String TT = "CSS";

	private static final String CSS_DEFAULT = "body {\n"
			+ "    padding-left: 0pt;\n"
			+ "    padding-right: 0pt;\n"
			+ "}\n"
			+ "h1 {\n"
			+ "    font-size: 140%;\n"
			+ "    margin-top: 10pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "h2 {\n"
			+ "    font-size: 130%;\n"
			+ "    margin-top: 10pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "h3 {\n"
			+ "    font-size: 120%;\n"
			+ "    margin-top: 6pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "h4 {\n"
			+ "    font-size: 110%;\n"
			+ "    margin-top: 6pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "h5 {\n"
			+ "    font-size: 100%;\n"
			+ "    margin-top: 6pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "h6 {\n"
			+ "    font-size: 100%;\n"
			+ "    margin-top: 6pt;\n"
			+ "    margin-bottom: 1pt;\n"
			+ "}\n"
			+ "p {\n"
			+ "    margin-top: 0pt;\n"
			+ "    margin-bottom: 6pt;\n"
			+ "    text-align: justify;\n"
			+ "}\n"
			+ "blockquote {\n"
			+ "    margin-top: 0pt;\n"
			+ "    margin-bottom: 6pt;\n"
			+ "    margin-right: 40pt;\n"
			+ "    margin-left: 40pt;\n"
			+ "    text-align: justify;\n"
			+ "    font-style: italic;\n"
			+ "}\n"
			+ "#navbar {\n"
			+ "	background-color: lightgrey;\n"
			+ "	text-align: right;\n"
			+ "}\n"
			+ "ul {\n"
			+ "	margin-top: 2pt;\n"
			+ "	margin-bottom: 2pt;\n"
			+ "	margin-left: 15pt;\n"
			+ "}\n"
			+ "ol {\n"
			+ "	margin-top: 2pt;\n"
			+ "	margin-bottom: 2pt;\n"
			+ "	margin-left: 15pt;\n"
			+ "}\n"
			+ "table tr {\n"
			+ "	margin: 0pt;\n"
			+ "	padding: 0pt;\n"
			+ "}\n"
			+ "td {\n"
			+ "	margin-right: 1pt;\n"
			+ "	padding: 1pt;\n"
			+ "}\n"
			+ ".endnote {\n"
			+ "	font-size: 0.5em;\n"
			+ "	vertical-align: super;\n"
			+ "}\n"
			+ ".comment {\n"
			+ "	font-size: 0.5em;\n"
			+ "	font-weight: bold;\n"
			+ "	color: white;\n"
			+ "	background-color: Red;\n"
			+ "	vertical-align: super;\n"
			+ "}";

	private CSS() {
		//empty
	}

	/**
	 * return a CSS param
	 *
	 * @param key
	 * @param value
	 * @param unit
	 * @return
	 */
	private static String getParam(String key, String value) {
		return getParam(0, key, value);
	}

	/**
	 * return a CSS param
	 *
	 * @param tab
	 * @param key
	 * @param value
	 * @param unit
	 * @return
	 */
	private static String getParam(int tab, String key, int value, String unit) {
		return getParam(tab, key, Integer.toString(value) + unit);
	}

	private static String getParam(int tab, String key, Double value, String unit) {
		return getParam(tab, key, value.toString(), unit);
	}

	public static String getParam(int tab, String key, String... value) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < tab; i++) {
			b.append("    ");
		}
		if (key.isEmpty()) {
			b.append("}\n");
			return (b.toString());
		}
		b.append(key);
		if (value != null && value.length > 0 && !value[0].isEmpty()) {
			b.append(": ");
			b.append(value[0]);
			b.append(";");
		} else if (tab == 0) {
			b.append(" {");
		}
		b.append("\n");
		return (b.toString());
	}

	/**
	 * return a default CSS style with editor Font and no margin
	 *
	 * @return
	 */
	public static String getDefault() {
		return getDefault(App.fonts.editorGet(), 0, false);
	}

	/**
	 * return a default CSS style with a given Font and a given Margin
	 *
	 * @param font
	 * @param margin
	 * @param isPanel
	 * @return
	 */
	public static String getDefault(Font font, int margin, boolean isPanel) {
		StringBuilder buf = new StringBuilder();
		String unit = "pt";
		// body
		buf.append(getParam(0, "body"));
		if (font != null) {
			buf.append(getParam(1, FONT_FAMILY, font.getFamily()));
			buf.append(CSS.getParam(1, FONT_SIZE, font.getSize(), unit));
		}
		buf.append(CSS.getParam(1, PADDING_LEFT, margin, unit))
				.append(CSS.getParam(1, PADDING_RIGHT, margin, unit));
		buf.append(getParam(0, ""));
		//h1
		buf.append(getParam(0, "h1"))
				.append(CSS.getParam(1, FONT_SIZE, 140, "%"))
				//.append(getParam(1, TEXT_ALIGN, "center"))
				.append(CSS.getParam(1, MARGIN_TOP, 10, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		//h2
		buf.append(getParam(0, "h2"))
				.append(CSS.getParam(1, FONT_SIZE, 130, "%"))
				.append(CSS.getParam(1, MARGIN_TOP, 10, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		//h3
		buf.append(getParam(0, "h3"))
				.append(CSS.getParam(1, FONT_SIZE, 120, "%"))
				.append(CSS.getParam(1, MARGIN_TOP, 6, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		//h4
		buf.append(getParam(0, "h4"))
				.append(CSS.getParam(1, FONT_SIZE, 110, "%"))
				.append(CSS.getParam(1, MARGIN_TOP, 6, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		//h5
		buf.append(getParam(0, "h5"))
				.append(CSS.getParam(1, FONT_SIZE, 100, "%"))
				.append(CSS.getParam(1, MARGIN_TOP, 6, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		//h6
		buf.append(getParam(0, "h6"))
				.append(CSS.getParam(1, FONT_SIZE, 100, "%"))
				.append(CSS.getParam(1, MARGIN_TOP, 6, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 1, unit));
		buf.append(getParam(0, ""));
		// links
		if (isPanel && LaF.isDark()) {
			buf.append(getParam(0, "a"))
					.append(getParam(1, "color", "#e0ffff"));
			buf.append(getParam(0, ""));
		}
		// paragraphe
		buf.append(getParam(0, "p"))
				.append(CSS.getParam(1, MARGIN_TOP, 0, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 6, unit))
				.append(getParam(1, TEXT_ALIGN, "justify"));
		buf.append(getParam(0, ""));
		// blockquote
		buf.append(getParam(0, "blockquote"))
				.append(CSS.getParam(1, MARGIN_TOP, 0, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 6, unit))
				.append(CSS.getParam(1, MARGIN_RIGHT, 40, unit))
				.append(CSS.getParam(1, MARGIN_LEFT, 40, unit))
				.append(getParam(1, TEXT_ALIGN, "justify"))
				.append(getParam(1, FONT_STYLE, "italic"));
		buf.append(getParam(0, ""));
		//nav bar
		buf.append(getParam(0, "#navbar"))
				.append(getParam(1, COLOR_BG, "lightgrey"))
				.append(getParam(1, TEXT_ALIGN, "right"));
		buf.append(getParam(0, ""));
		//ul
		buf.append(getParam(0, "ul"))
				.append(CSS.getParam(1, MARGIN_TOP, 2, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 2, unit))
				.append(CSS.getParam(1, MARGIN_LEFT, 15, unit));
		buf.append(getParam(0, ""));
		//ol
		buf.append(getParam(0, "ol"))
				.append(CSS.getParam(1, MARGIN_TOP, 2, unit))
				.append(CSS.getParam(1, MARGIN_BOTTOM, 2, unit))
				.append(CSS.getParam(1, MARGIN_LEFT, 15, unit));
		buf.append(getParam(0, ""));
		//table
		buf.append(getParam(0, "table tr"))
				.append(CSS.getParam(1, MARGIN, 0, unit))
				.append(CSS.getParam(1, PADDING, 0, unit));
		buf.append(getParam(0, ""));
		buf.append(getParam(0, "td"))
				.append(CSS.getParam(1, MARGIN_RIGHT, 1, unit))
				.append(CSS.getParam(1, PADDING, 1, unit));
		buf.append(getParam(0, ""));
		buf.append(getParam(0, ".endnote"))
				.append(getParam(1, FONT_SIZE, "0.5em"))
				.append(getParam(1, "vertical-align: super;"));
		buf.append(getParam(0, ""));
		buf.append(getParam(0, ".comment"))
				.append(getParam(1, FONT_SIZE, "0.5em"))
				.append(getParam(1, FONT_WEIGHT, "bold"))
				.append(getParam(1, COLOR, "white"))
				.append(getParam(1, COLOR_BG, "Red"))
				.append(getParam(1, "vertical-align: super;"));
		buf.append(getParam(0, ""));
		return buf.toString();
	}

	/**
	 * get a summary CSS String
	 *
	 * @param web the BookParamWeb options
	 * @return
	 */
	public static String summaryCssGet(BookParam param) {
		BookParamWeb web = param.getParamWeb();
		WEB_SUMMARY summary = web.getSummary();
		StringBuilder b = new StringBuilder();
		b.append("body.summary {\n");
		for (int i = 0; i < 3; i++) {
			String nm = "  h" + (i + 1) + " {";
			b.append(nm).append(summary.getCss(i, true)).append("}\n");
		}
		b.append("  a {text-decoration: none;}\n"
				+ "  a:link {color: inherit;}\n"
				+ "  a:visited {color: inherit;}\n"
				+ "  a:hover {font-weight: bold; color: blue;}\n"
				+ "}\n");
		return b.toString();
	}

	public static String singleCssGet(BookParam param) {
		StringBuilder b = new StringBuilder();
		b.append(summaryCssGet(param));
		b.append(getWebText(param));
		return b.toString();
	}

	public static String getWebText(BookParam param) {
		String css = getDefault();
		if (!param.getParamExport().getHtmlCss().isEmpty()) {
			css = fromFile(param.getParamExport().getHtmlCss(), null);
			css = css.replace("<style type=\"text/css\">\n", "/*user CSS*/")
					.replace("</style>", "");
		} else {
			css = CSS_DEFAULT;
		}
		return css;
	}

	/**
	 * get CSS for scenario
	 *
	 * @param force: get standard CSS and force font-family, size and margin-top and
	 * bottom left and right margin will be 1cm. If not forced, then get the CSS ressource
	 * and force font-family and font size to the default font mono
	 *
	 * @return String containing the CSS code
	 */
	public static String forScenario(boolean force) {
		String buf = "", unit = "pt";
		Font font = App.fonts.monoGet();
		if (force) {
			buf = "body {"
					+ FONT_FAMILY + ": " + font.getFontName() + ";"
					+ FONT_SIZE + ": " + font.getSize() + unit
					+ "}\n"
					+ "p {"
					+ MARGIN_LEFT + ": 0.5cm;"
					+ MARGIN_RIGHT + ": 0.5cm;"
					+ MARGIN_TOP + ": " + font.getSize() / 2 + unit + ";"
					+ MARGIN_BOTTOM + ": " + font.getSize() / 2 + unit + ";"
					+ "}\n";
			return (buf);
		}
		File file = new File(MainResources.class.getResource("css/scenario.css").getFile());
		try {
			buf = new String(Files.readAllBytes(file.toPath()));
		} catch (IOException ex) {
		}
		String str = buf.replace("monospace", font.getName());
		str = str.replace(FONT_SIZE + ": 12pt", FONT_SIZE + ": " + Integer.toString(font.getSize()) + unit);
		str = str.replace("8pt", Integer.toString(font.getSize() / 2) + unit);
		return (str);
	}

	public static String forEditor() {
		StringBuilder b = new StringBuilder();
		b.append("body {\n")
				.append(getFontSize(App.fonts.bookGet()))
				.append("}\n");
		b.append("a.endnote {\n")
				.append(getParam("vertical-align", "super"))
				.append(getParam(FONT_SIZE, "smaller"))
				.append("}\n");
		b.append("a.comment {\n")
				.append("vertical-align: super;\n")
				.append(getParam(FONT_SIZE, "smaller"))
				.append("font-weight: bold;\n")
				.append(getParam(COLOR, "white"))
				.append(getParam(COLOR_BG, "red"))
				.append("}\n");
		b.append("em {\n")
				.append(getParam(COLOR_BG, "yellow"))
				.append(getParam("font-style", "normal;"))
				.append("}\n");
		b.append(FileUtil.resourceRead("css/review.css", MainResources.class));
		return b.toString();
	}

	public static String getFontFamily(Font font) {
		return FONT_FAMILY + ": \"" + font.getFontName() + "\";\n";
	}

	public static String getFontSize(Font font) {
		return FONT_SIZE + ": " + font.getSize() + "pt;\n";
	}

	/**
	 * get the Scenario CSS from a file
	 *
	 * @param cssFile
	 * @return
	 */
	public static String fromFile(String cssFile) {
		String buf = "";
		File file = new File(cssFile);
		try {
			buf = new String(Files.readAllBytes(file.toPath()));
		} catch (IOException ex) {
		}
		return (buf);
	}

	/**
	 * get a CSS String using a CSS file content,
	 *
	 * @param nf
	 * @param font
	 * @return if CSS file not exists then return default CSS with the given Font
	 */
	public static String fromFile(String nf, Font font) {
		StringBuilder b = new StringBuilder();
		b.append(STYLE_B);
		if (nf != null && !nf.isEmpty()) {
			File f = new File(nf);
			if (f.exists()) {
				try (BufferedReader br = new BufferedReader(new FileReader(f))) {
					String ligne;
					while ((ligne = br.readLine()) != null) {
						b.append(ligne).append("\n");
					}
					br.close();
				} catch (IOException e) {
					LOG.err(TT + ".fromFile(nf, font) I/O error reading CSS");
				} finally {

				}
			}
		} else {
			b.append(getDefault(font, 0, false));
		}
		b.append(STYLE_E);
		return (b.toString());
	}

	/**
	 * return a HEAD with CSS STYLE for a given Font
	 *
	 * @param font
	 * @return
	 */
	public static String getHeadWithCss(Font font) {
		String buf = Html.HEAD_B
				+ Html.STYLE_B
				+ CSS.getDefault(font, 0, false)
				+ Html.STYLE_E
				+ Html.HEAD_E;
		return buf;
	}

	/**
	 * return a HEAD with default CSS STYLE
	 *
	 * @return
	 */
	public static String getHeadWithCss() {
		return getHeadWithCss(App.fonts.defGet());
	}

}
