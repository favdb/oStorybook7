package storybook.ui.panels.typist;

import javax.swing.JComponent;

public interface TypistEditorInterface {

	String getText();

	void setText(String text);

	int getCaretPosition();

	void setCaretPosition(int pos);

	JComponent getComponent();

	boolean isModified();

	void resetModified();
}
