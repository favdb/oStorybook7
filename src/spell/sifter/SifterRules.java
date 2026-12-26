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
package spell.sifter;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import resources.MainResources;
import storybook.tools.LOG;
import storybook.tools.file.EnvUtil;

/**
 * Loads the Sifter XML files (resources then user) from general to specific.
 */
final class SifterResources {

	private static final String TT = "SifterResources.";
	private static final String SPELL_DIR = "spell/";
	private static final String USER_DIR = "/dicts/";

	private SifterResources() {
	}

	/**
	 * Effective Locale (french by default).
	 */
	static Locale effective(Locale locale) {
		return locale != null && !locale.getLanguage().isEmpty()
				? locale : Locale.FRENCH;
	}

	/**
	 * Suffixes from general to specific ("", "fr", "fr-CA").
	 */
	static List<String> suffixesFor(Locale locale, boolean specific) {
		List<String> list = new ArrayList<>();
		list.add("");
		if (specific) {
			Locale l = effective(locale);
			list.add(l.getLanguage());
			if (!l.getCountry().isEmpty()) {
				list.add(l.getLanguage() + "-" + l.getCountry());
			}
		}
		return list;
	}

	static String nameFor(String fileName, String suffix) {
		if (suffix.isEmpty()) {
			return fileName;
		}
		int dot = fileName.lastIndexOf('.');
		return dot < 0
				? fileName + "_" + suffix
				: fileName.substring(0, dot) + "_" + suffix + fileName.substring(dot);
	}

	/**
	 * Parsed documents, in the order they must be applied.
	 */
	static List<Document> load(String fileName, Locale locale, boolean specific) {
		List<Document> docs = new ArrayList<>();
		for (String suffix : suffixesFor(locale, specific)) {
			String name = nameFor(fileName, suffix);
			add(docs, MainResources.class.getResourceAsStream(SPELL_DIR + name),
					"resources:" + name);
			add(docs, openUser(name), "user:" + name);
		}
		return docs;
	}

	private static InputStream openUser(String name) {
		try {
			File f = new File(EnvUtil.getPrefDir(), USER_DIR + name);
			return f.isFile() ? new FileInputStream(f) : null;
		} catch (Exception e) {
			LOG.err(TT + "openUser(" + name + ") error", e);
			return null;
		}
	}

	private static void add(List<Document> docs, InputStream in, String origin) {
		if (in == null) {
			return;
		}
		try (InputStream is = in) {
			DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
			f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			DocumentBuilder b = f.newDocumentBuilder();
			Document doc = b.parse(is);
			doc.getDocumentElement().normalize();
			docs.add(doc);
		} catch (Exception ex) {
			LOG.err(TT + "load " + origin, ex);
		}
	}

}
