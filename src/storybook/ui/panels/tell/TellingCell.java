package storybook.ui.panels.tell;

import java.awt.Cursor;
import javax.swing.JButton;
import resources.icons.ICONS;
import resources.icons.IconUtil;
import storybook.App;
import storybook.db.abs.AbstractEntity;

/**
 * Graphical component representing a Telling.
 */
public class TellingCell extends JButton {

	private static final String TT = "TellingCell.";

	private final Telling telling;
	private final AbstractEntity entity;

	public TellingCell(TellingPanel panel, Telling telling) {
		this.telling = telling;
		this.entity = panel.getMainFrame().project.get(telling.entityTypeGet(), telling.entityIdGet());
		initComponent();
	}

	private void initComponent() {
		this.setBorder(null);
		this.setBackground(null);
		this.setOpaque(false);
		setText(entity.getName());
		setToolTipText(entity.getFullName());
		setOpaque(true);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		if (entity != null && entity.getIcon() != null) {
			setIcon(entity.getIcon());
		} else {
			setIcon(IconUtil.getIcon(ICONS.K.UNKNOWN));
		}
		setFont(App.fonts.defGet());
	}

	public Telling getTelling() {
		return telling;
	}

	public AbstractEntity getEntity() {
		return entity;
	}

}
