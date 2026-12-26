package storybook.tools.synonyms.search;

import api.jsoup.Jsoup;
import api.jsoup.nodes.Document;
import api.jsoup.nodes.Element;
import api.jsoup.select.Elements;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import storybook.tools.LOG;
import storybook.tools.file.FileUtil;

/**
 * Modele for search Wiktionary (Deutsch)
 *
 * @author favdb
 */
public class SEARCH_de extends SEARCH_Abstract {

	private static final String TT = "SEARCH_de";

	public static final String URL_SYNONYMS_PROMPT = "Wiktionary Synonyme",
			URL_SYNONYMS = "https://de.wiktionary.org/w/index.php?title=",
			URL_ANTONYMS_PROMPT = "Wiktionary Gegenwörter",
			URL_ANTONYMS = "https://de.wiktionary.org/w/index.php?title=";

	public SEARCH_de(String word) {
		super(word);
	}

	/**
	 * Get URL content for the current word
	 *
	 * @param url
	 * @return
	 */
	@Override
	String getUrlContent(URL url) {
		StringBuilder buf = new StringBuilder();
		try {
			URLConnection cnx = url.openConnection();
			// Spécifier explicitement UTF-8 pour préserver les umlauts allemands (ä, ö, ü, ß)
			try (BufferedReader br = new BufferedReader(
					new InputStreamReader(cnx.getInputStream(), StandardCharsets.UTF_8))) {
				String inputLine;
				while ((inputLine = br.readLine()) != null) {
					buf.append(inputLine).append("\n");
				}
			}
			return buf.toString();
		} catch (MalformedURLException ex) {
			LOG.err(TT + ".getUrlContent(...) URL malformed: " + url, ex);
		} catch (IOException ex) {
			LOG.err(TT + ".getUrlContent(...) I/O exception reading: " + url, ex);
		}
		return "";
	}

	/**
	 * Search synonyms for the current word
	 *
	 * @return List of synonyms found
	 */
	@Override
	public List<String> synonyms() {
		List<String> words = new ArrayList<>();
		try {
			URL url = FileUtil.toURL(URL_SYNONYMS + word.getMot());
			String inHtml = getUrlContent(url);
			if (inHtml != null && !inHtml.isEmpty()) {
				words = extractWordsByHeader(inHtml, "Synonyme:");
			}
		} catch (MalformedURLException ex) {
			LOG.err(TT + ".synonyms() URL exception", ex);
		}
		return words;
	}

	/**
	 * Search antonyms for the current word
	 *
	 * @return List of antonyms found
	 */
	@Override
	public List<String> antonyms() {
		List<String> words = new ArrayList<>();
		try {
			URL url = FileUtil.toURL(URL_ANTONYMS + word.getMot());
			String inHtml = getUrlContent(url);
			if (inHtml != null && !inHtml.isEmpty()) {
				words = extractWordsByHeader(inHtml, "Gegenwörter:");
			}
		} catch (MalformedURLException ex) {
			LOG.err(TT + ".antonyms() URL exception", ex);
		}
		return words;
	}

	/**
	 * Extracts list of words following a specific header section in Wiktionary HTML.
	 *
	 * @param html The full HTML document string
	 * @param headerLabel Label to target ("Synonyme:" or "Gegenwörter:")
	 * @return List of extracted word strings
	 */
	private List<String> extractWordsByHeader(String html, String headerLabel) {
		List<String> results = new ArrayList<>();
		if (html == null || html.isEmpty()) {
			return results;
		}
		Document doc = Jsoup.parse(html);
		for (Element p : doc.select("p")) {
			if (p.text().startsWith(headerLabel)) {
				Element dl = p.nextElementSibling();
				if (dl != null && dl.tagName().equalsIgnoreCase("dl")) {
					Elements links = dl.select("a[title]");
					for (Element a : links) {
						String wordFound = a.text().trim();
						if (!wordFound.isEmpty() && !results.contains(wordFound)) {
							results.add(wordFound);
						}
					}
				}
				break;
			}
		}
		return results;
	}
}
