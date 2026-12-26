package storybook.ui.panels;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import storybook.App;
import storybook.ui.frames.MainFrame;

@SuppressWarnings("serial")
public abstract class AbstractScrollPanel extends AbstractPanel implements MouseWheelListener {

	protected JPanel rowsPanel;
	protected JScrollPane rowsScroller;
	public int zoom;

	abstract protected void zoomSet(int val);

	abstract protected int zoomGetValue();

	abstract protected int zoomGetMin();

	abstract protected int zoomGetMax();

	public AbstractScrollPanel() {
	}

	public AbstractScrollPanel(MainFrame mainFrame) {
		this.mainFrame = mainFrame;
	}

	protected void registerKeyboardAction() {
		//ALT+RIGHT
		registerKeyboardAction(new ScrollToRightAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, KeyEvent.ALT_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
		//ALT+LEFT
		registerKeyboardAction(new ScrollToLeftAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, KeyEvent.ALT_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
		//ALT+UP
		registerKeyboardAction(new ScrollUpAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_UP, KeyEvent.ALT_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
		//ALT+DOWN
		registerKeyboardAction(new ScrollDownAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, KeyEvent.ALT_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
		//CTRL+PLUS
		registerKeyboardAction(new ZoomInAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
		//CTRL+MINUS
		registerKeyboardAction(new ZoomOutAction(),
				KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK),
				WHEN_IN_FOCUSED_WINDOW);
	}

	protected void scrollHorizontal(int amount, int rotation) {
		JScrollBar sb = rowsScroller.getHorizontalScrollBar();
		int val = sb.getValue();
		sb.setValue(val + amount * rotation * sb.getUnitIncrement());
	}

	protected void scrollVertical(int amount, int rotation) {
		JScrollBar sb = rowsScroller.getVerticalScrollBar();
		int val = sb.getValue();
		sb.setValue(val + amount * rotation * sb.getUnitIncrement());
	}

	@Override
	public void mouseWheelMoved(MouseWheelEvent e) {
		if (e.getScrollType() == MouseWheelEvent.WHEEL_UNIT_SCROLL) {
			int modifiers = e.getModifiersEx();
			if ((modifiers & InputEvent.CTRL_DOWN_MASK) == InputEvent.CTRL_DOWN_MASK) {
				scrollHorizontal(e.getScrollAmount(), e.getWheelRotation());
				// turn vertical scrolling into horizontal
				return;
			}
			scrollVertical(e.getScrollAmount(), e.getWheelRotation());
		}
	}

	private class ScrollToRightAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			scrollHorizontal(6, 1);
		}
	}

	private class ScrollToLeftAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			scrollHorizontal(6, -1);
		}
	}

	private class ScrollUpAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			scrollVertical(6, -1);
		}
	}

	private class ScrollDownAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			scrollVertical(6, 1);
		}
	}

	private class ZoomInAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			int val = zoomGetValue();
			val += 2;
			if (val > zoomGetMax()) {
				val = zoomGetMax();
			}
			App.pref.bookSetZoom(val);
			zoomSet(val);
		}
	}

	private class ZoomOutAction extends AbstractAction {

		@Override
		public void actionPerformed(ActionEvent e) {
			int val = zoomGetValue();
			val -= 2;
			if (val < zoomGetMin()) {
				val = zoomGetMin();
			}
			App.pref.bookSetZoom(val);
			zoomSet(val);
		}
	}
}