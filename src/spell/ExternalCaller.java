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
package spell;

import api.jsoup.Jsoup;
import i18n.I18N;
import java.io.File;
import storybook.App;
import storybook.dialog.MessageDlg;
import storybook.tools.file.EnvUtil;
import storybook.tools.file.FileUtil;
import storybook.tools.net.Net;
import storybook.ui.frames.MainFrame;

/**
 * class for using external check with navigator and Grammalecte via a contenteditable div
 *
 * @author favdb
 */
public class ExternalCaller {

	private static final String TT = "Spelling";

	/**
	 * check if Grammalecte to be usefull
	 *
	 * @return
	 */
	public static boolean OkIs() {
		return App.pref.spellOptionsGet()[1];
	}

	private String htmlText = "";
	private static String HTML_HEAD = "<!DOCTYPE html>\n"
			+ "<html>\n"
			+ "<head>\n"
			+ "    <meta charset=\"utf-8\">\n"
			+ "    <title>oStorybook : " + I18N.getMsg("spell") + "</title>\n"
			+ "    <style>\n"
			+ "        html, body {\n"
			+ "            height: 100%;\n"
			+ "            margin: 0;\n"
			+ "            padding: 10px;\n"
			+ "            box-sizing: border-box;\n"
			+ "            font-family: sans-serif;\n"
			+ "            display: flex;\n"
			+ "            flex-direction: column;\n"
			+ "        }\n"
			+ "        .header-container {\n"
			+ "            display: flex;\n"
			+ "            justify-content: space-between;\n"
			+ "            align-items: center;\n"
			+ "            margin-bottom: 10px;\n"
			+ "            flex-shrink: 0;\n"
			+ "        }\n"
			+ "        h2 {\n"
			+ "            margin: 0;\n"
			+ "        }\n"
			+ "        button {\n"
			+ "            padding: 8px 16px;\n"
			+ "            background-color: #007acc;\n"
			+ "            color: white;\n"
			+ "            border: none;\n"
			+ "            border-radius: 4px;\n"
			+ "            cursor: pointer;\n"
			+ "            font-size: 14px;\n"
			+ "        }\n"
			+ "        button:hover {\n"
			+ "            background-color: #005999;\n"
			+ "        }\n"
			+ "        #editor1 {\n"
			+ "            flex-grow: 1;\n"
			+ "            width: 100%;\n"
			+ "            border: 1px solid #ccc;\n"
			+ "            padding: 10px;\n"
			+ "            overflow-y: auto;\n"
			+ "            background-color: #fff;\n"
			+ "            font-size: 14px;\n"
			+ "            box-sizing: border-box;\n"
			+ "            outline: none;\n"
			+ "        }\n"
			+ "    </style>\n"
			+ "</head>\n"
			+ "<body>\n"
			+ "    <div class=\"header-container\">\n"
			+ "        <h2>oStorybook : " + I18N.getMsg("spell") + "</h2>\n"
			+ "        <button onclick=\"copyHtmlToClipboard()\">" + I18N.getMsg("spell.external_copy") + "</button>\n"
			+ "    </div>\n"
			+ "    <div id=\"editor1\" contenteditable=\"true\">";
	private static String HTML_END = "</div>\n"
			+ "    <script>\n"
			+ "        function copyHtmlToClipboard() {\n"
			+ "            const content = document.getElementById('editor1').innerHTML;\n"
			+ "            navigator.clipboard.writeText(content).then(() => {\n"
			+ "                const btn = document.querySelector('button');\n"
			+ "                const originalText = btn.innerText;\n"
			+ "                btn.innerText = 'Copié !';\n"
			+ "                btn.style.backgroundColor = '#28a745';\n"
			+ "                setTimeout(() => {\n"
			+ "                    btn.innerText = originalText;\n"
			+ "                    btn.style.backgroundColor = '#007acc';\n"
			+ "                }, 2000);\n"
			+ "            }).catch(err => {\n"
			+ "                alert('Erreur lors de la copie : ' + err);\n"
			+ "            });\n"
			+ "        }\n"
			+ "    </script>\n"
			+ "</body>\n"
			+ "</html>";
	private MainFrame mainFrame = null;

	@SuppressWarnings("OverridableMethodCallInConstructor")
	public ExternalCaller() {
		setText(htmlText);
	}

	public ExternalCaller(MainFrame mainFrame) {
		this.mainFrame = mainFrame;
	}

	public void setText(String html) {
		//LOG.trace(TT + ".setText(html len=" + html.length() + ")");
		this.htmlText = html;
	}

	public static boolean launchExternal(String html) {
		//LOG.trace(TT + ".launchExternal(html len=" + html.length() + ")");
		ExternalCaller spell = new ExternalCaller();
		spell.setText(html);
		return spell.launchExternal();
	}

	public boolean launchExternal() {
		//LOG.trace(TT + ".launchExternal()");
		//1 check for existing text
		if (htmlText.isEmpty()) {
			MessageDlg.show(mainFrame,
					I18N.getMsg("spell.empty"),
					I18N.getMsg("spell"),
					true);
			return false;
		}
		//2 get only BODY part of the HTML text
		String text = Jsoup.parse(htmlText).body().outerHtml()
				.replace("<body>", "").replace("</body>", "");
		//3 create working HTML file replacing any existing file
		String workingFile = EnvUtil.getTempDir() + File.separator + "verif.html";
		if (mainFrame != null) {
			workingFile = mainFrame.getProject().getPath() + File.separator + "verif.html";
		}
		//LOG.trace("external verif file=\"" + workingFile + "\"");
		FileUtil.fileWriteString(workingFile, HTML_HEAD + text + HTML_END);
		//4 launch Firefox/Chrome
		Net.openBrowser("file://" + workingFile);
		MessageDlg.show(mainFrame,
				I18N.getMsg("spell.ok"),
				"spell",
				true);
		//5 end launcher
		return true;
	}

}
