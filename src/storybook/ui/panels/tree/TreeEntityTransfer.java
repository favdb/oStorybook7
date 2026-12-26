package storybook.ui.panels.tree;

import java.awt.AlphaComposite;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DragGestureEvent;
import java.awt.dnd.DragGestureListener;
import java.awt.dnd.DragSource;
import java.awt.dnd.DragSourceDragEvent;
import java.awt.dnd.DragSourceDropEvent;
import java.awt.dnd.DragSourceEvent;
import java.awt.dnd.DragSourceListener;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.dnd.DropTargetListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import javax.swing.JComponent;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import storybook.db.chapter.Chapter;
import storybook.db.part.Part;
import storybook.db.scene.Scene;
import storybook.ui.frames.MainFrame;

/**
 * class for DnD tranfer
 *
 * @author favdb
 */
public class TreeEntityTransfer
		implements DragGestureListener, DragSourceListener, DropTargetListener {

	private static final String TT = "TreeEntityTransfer.";

	private final MainFrame mainFrame;
	public TreePanel treePanel;
	private final TreeEntity tree;
	private final DragSource dragSource;
	private static TreeNode draggedNode;
	private TreeNode draggedNodeParent;
	private static BufferedImage image = null;
	private final Rectangle rect2D = new Rectangle();
	private final boolean drawImage;
	private final DropTarget dt;
	private boolean insertBefore = true; // true =before node, false = after node

	public TreeEntityTransfer(TreePanel treePanel, int action) {
		this.mainFrame = treePanel.getMainFrame();
		this.treePanel = treePanel;
		this.tree = treePanel.getTree();
		this.drawImage = true;
		this.dragSource = new DragSource();
		this.dragSource.createDefaultDragGestureRecognizer(tree, action, this);
		dt = new DropTarget(tree, action, this);
	}

	/**
	 * check if drop is allowed
	 *
	 * @param target
	 * @param draggedNode
	 * @param action
	 * @param location
	 * @return
	 */
	public boolean canPerformAction(TreeEntity target, TreeNode draggedNode, int action, Point location) {
		TreePath pathTarget = target.getPathForLocation(location.x, location.y);
		if (pathTarget == null) {
			return false;
		}
		if (action == DnDConstants.ACTION_MOVE) {
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) pathTarget.getLastPathComponent();
			Object draggedObject = ((DefaultMutableTreeNode) draggedNode).getUserObject();
			if (node != null) {
				Object targetObject = node.getUserObject();
				if (targetObject != null) {
					if (draggedObject instanceof Scene) {
						Scene s = (Scene) draggedObject;
						//dragged scene to a chapter is not allowed
						/*if (targetObject instanceof Chapter && Objects.equals(s.getChapter(), targetObject)) {
							return false;
						}*/
						return (targetObject instanceof Chapter) || (targetObject instanceof Scene);
					} else if (draggedObject instanceof Chapter) {
						return (targetObject instanceof Part) || (targetObject instanceof Chapter);
					}
				}
			}
		}
		return false;
	}

	/**
	 * execute the drop action with relative position (red line)
	 *
	 * @param targetTree
	 * @param dragged
	 * @param target
	 * @param action
	 * @return
	 */
	public boolean executeDrop(TreeEntity targetTree, TreeNode dragged, TreeNode target, int action) {
		if (action == DnDConstants.ACTION_MOVE) {
			Object draggedObj = ((DefaultMutableTreeNode) dragged).getUserObject();
			Object targetObj = ((DefaultMutableTreeNode) target).getUserObject();
			if (draggedObj.equals(targetObj)) {
				return false;
			}
			if (draggedObj instanceof Scene) {
				Scene draggedScene = (Scene) draggedObj;
				if (targetObj instanceof Chapter) {
					dropSceneInChapter(draggedScene, (Chapter) targetObj);
				} else if (targetObj instanceof Scene) {
					dropSceneRelative(draggedScene, (Scene) targetObj, insertBefore);
				}
			} else if (draggedObj instanceof Chapter) {
				Chapter draggedChapter = (Chapter) draggedObj;
				if (targetObj instanceof Part) {
					dropChapterInPart(draggedChapter, (Part) targetObj);
				} else if (targetObj instanceof Chapter) {
					dropChapterRelative(draggedChapter, (Chapter) targetObj, insertBefore);
				}
			}
			return true;
		}
		return false;
	}

	/**
	 * insert a chapter before or after an other one autre
	 *
	 * @param chapter
	 * @param target
	 * @param before: true to insert before target
	 */
	private void dropChapterRelative(Chapter chapter, Chapter target, boolean before) {
		if (before) {
			mainFrame.project.chapters.insertBefore(chapter, target);
		} else {
			mainFrame.project.chapters.insertAfter(chapter, target);
		}
		mainFrame.getBookController().updateEntity(chapter);
		mainFrame.setUpdated();
	}

	/**
	 * insert a scène before or after an other one
	 *
	 * @param scene
	 * @param target
	 * @param before: true to insert before target
	 */
	private void dropSceneRelative(Scene scene, Scene target, boolean before) {
		if (target == null) {
			return;
		}
		Chapter newChapter = target.getChapter();
		List<Scene> sc = (newChapter == null ? mainFrame.project.scenes.findUnassigned()
				: mainFrame.project.scenes.find(newChapter));
		sc.remove(scene);
		scene.setChapter(newChapter);
		int idx = sc.indexOf(target);
		if (!before) {
			idx++;
		}
		if (idx < 0) {
			sc.add(scene);
		} else if (idx >= sc.size()) {
			sc.add(scene);
		} else {
			sc.add(idx, scene);
		}
		int n = 1;
		for (Scene s : sc) {
			s.setSceneno(n++);
			mainFrame.getBookController().updateEntity(s);
		}
		mainFrame.setUpdated();
	}

	/**
	 * end drop action
	 *
	 * @param dsde
	 */
	@Override
	public void dragDropEnd(DragSourceDropEvent dsde) {
		if (dsde.getDropSuccess()
				&& dsde.getDropAction() == DnDConstants.ACTION_MOVE
				&& draggedNodeParent != null) {
			((DefaultTreeModel) tree.getModel()).nodeStructureChanged(draggedNodeParent);
		}
	}

	/**
	 * enter drop action
	 *
	 * @param dsde
	 */
	@Override
	public final void dragEnter(DragSourceDragEvent dsde) {
		int action = dsde.getDropAction();
		if (action == DnDConstants.ACTION_MOVE) {
			dsde.getDragSourceContext().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		} else if (action == DnDConstants.ACTION_COPY) {
			dsde.getDragSourceContext().setCursor(DragSource.DefaultCopyDrop);
		}
	}

	/**
	 * over drop action
	 *
	 * @param dsde
	 */
	@Override
	public final void dragOver(DragSourceDragEvent dsde) {
		int action = dsde.getDropAction();
		if (action == DnDConstants.ACTION_MOVE) {
			dsde.getDragSourceContext().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		} else {
			dsde.getDragSourceContext().setCursor(DragSource.DefaultMoveNoDrop);
		}
	}

	/**
	 * drop action changed
	 *
	 * @param dsde
	 */
	@Override
	public final void dropActionChanged(DragSourceDragEvent dsde) {
		int action = dsde.getDropAction();
		if (action == DnDConstants.ACTION_MOVE) {
			dsde.getDragSourceContext().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		} else if (action == DnDConstants.ACTION_COPY) {
			dsde.getDragSourceContext().setCursor(DragSource.DefaultCopyDrop);
		} else {
			dsde.getDragSourceContext().setCursor(DragSource.DefaultMoveNoDrop);
		}
	}

	/**
	 * exit drop action
	 *
	 * @param dse
	 */
	@Override
	public final void dragExit(DragSourceEvent dse) {
		dse.getDragSourceContext().setCursor(DragSource.DefaultMoveNoDrop);
	}

	/**
	 * drop action gesture
	 *
	 * @param dge
	 */
	@Override
	public final void dragGestureRecognized(DragGestureEvent dge) {
		TreePath path = tree.getSelectionPath();
		if (path != null) {
			draggedNode = (TreeNode) path.getLastPathComponent();
			draggedNodeParent = (TreeNode) draggedNode.getParent();
			Cursor handCursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
			if (drawImage) {
				Rectangle pathBounds = tree.getPathBounds(path);
				JComponent lbl = (JComponent) tree.getCellRenderer()
						.getTreeCellRendererComponent(tree,
								draggedNode, false,
								tree.isExpanded(path),
								((DefaultTreeModel) tree.getModel())
										.isLeaf(path.getLastPathComponent()),
								0, false);
				lbl.setBounds(pathBounds);
				image = new BufferedImage(lbl.getWidth(), lbl.getHeight(),
						BufferedImage.TYPE_INT_ARGB_PRE);
				Graphics2D graphics = image.createGraphics();
				graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
				lbl.setOpaque(false);
				lbl.paint(graphics);
				graphics.dispose();
				dragSource.startDrag(dge, handCursor, image,
						new Point(0, 0), new TreeEntityTransferable(draggedNode), this);
			}
		}
	}

	/**
	 * enter drop action
	 *
	 * @param dtde
	 */
	@Override
	public final void dragEnter(DropTargetDragEvent dtde) {
		Point pt = dtde.getLocation();
		int action = dtde.getDropAction();
		if (drawImage) {
			paintImage(pt);
		}
		if (canPerformAction(tree, draggedNode, action, pt)) {
			dtde.acceptDrag(action);
		} else {
			dtde.rejectDrag();
		}
	}

	/**
	 * exit drag action
	 *
	 * @param dte
	 */
	@Override
	public final void dragExit(DropTargetEvent dte) {
		if (drawImage) {
			clearImage();
		}
	}

	/**
	 * over drag action
	 *
	 * @param dtde
	 */
	@Override
	public final void dragOver(DropTargetDragEvent dtde) {
		Point pt = dtde.getLocation();
		int action = dtde.getDropAction();
		tree.autoscroll(pt);
		if (drawImage) {
			paintImage(pt);
		}
		if (canPerformAction(tree, draggedNode, action, pt)) {
			dtde.acceptDrag(action);
		} else {
			dtde.rejectDrag();
		}
	}

	/**
	 * drag action changed
	 *
	 * @param dtde
	 */
	@Override
	public final void dropActionChanged(DropTargetDragEvent dtde) {
		Point pt = dtde.getLocation();
		int action = dtde.getDropAction();
		if (drawImage) {
			paintImage(pt);
		}
		if (canPerformAction(tree, draggedNode, action, pt)) {
			dtde.acceptDrag(action);
		} else {
			dtde.rejectDrag();
		}
	}

	/**
	 * drop
	 *
	 * @param dtde
	 */
	@Override
	public final void drop(DropTargetDropEvent dtde) {
		try {
			if (drawImage) {
				clearImage();
			}
			int action = dtde.getDropAction();
			Transferable transferable = dtde.getTransferable();
			Point pt = dtde.getLocation();
			if (transferable.isDataFlavorSupported(TreeEntityTransferable.NODE_FLAVOR)
					&& canPerformAction(tree, draggedNode, action, pt)) {
				TreePath pathTarget = tree.getPathForLocation(pt.x, pt.y);
				TreeNode node = (TreeNode) transferable.getTransferData(TreeEntityTransferable.NODE_FLAVOR);
				TreeNode newParentNode = (TreeNode) pathTarget.getLastPathComponent();
				if (executeDrop(tree, node, newParentNode, action)) {
					dtde.acceptDrop(action);
					dtde.dropComplete(true);
					return;
				}
			}
			dtde.rejectDrop();
			dtde.dropComplete(false);
		} catch (UnsupportedFlavorException | IOException e) {
			dtde.rejectDrop();
			dtde.dropComplete(false);
		}
	}

	/**
	 * paintImage
	 *
	 * @param pt
	 */
	private void paintImage(Point pt) {
		TreePath path = tree.getPathForLocation(pt.x, pt.y);
		if (path != null) {
			Rectangle bounds = tree.getPathBounds(path);
			insertBefore = (pt.y < (bounds.y + bounds.height / 2));
			Rectangle lineRect = new Rectangle();
			lineRect.width = tree.getWidth();
			lineRect.x = 0;
			lineRect.y = insertBefore ? bounds.y : bounds.y + bounds.height;
			tree.setLineRect(lineRect);
		} else {
			tree.setLineRect(null);
		}
	}

	private void clearImage() {
		tree.setLineRect(null);
		tree.paintImmediately(tree.getBounds());
	}

	public TreeEntity getTree() {
		return tree;
	}

	protected TreePanel getTreePanel() {
		return treePanel;
	}

	/**
	 * drop the given chapter before an other one
	 *
	 * @param chapter
	 * @param target
	 */
	private void dropChapterBeforeChapter(Chapter chapter, Chapter target) {
		mainFrame.project.chapters.insertBefore(chapter, target);
		mainFrame.getBookController().updateEntity(chapter);
		mainFrame.setUpdated();
	}

	/**
	 * drop the given chapter into the given part
	 *
	 * @param chapter
	 * @param target
	 */
	private void dropChapterInPart(Chapter chapter, Part target) {
		chapter.setPart(target);
		mainFrame.getBookController().updateEntity(chapter);
		mainFrame.setUpdated();
	}

	/**
	 * drop the given scene before an other one and renumber the chapter
	 *
	 * @param scene
	 * @param target
	 */
	private void dropSceneBeforeScene(Scene scene, Scene target) {
		/*LOG.trace(TT + "dropSceneBeforeScene("
				+ "scene=" + LOG.trace(scene)
				+ ", target=" + LOG.trace(target) + ")");*/
		if (target == null) {
			return;
		}
		Chapter oldChapter = scene.getChapter();
		Chapter newChapter = target.getChapter();
		List<Scene> sc = (newChapter == null ? mainFrame.project.scenes.findUnassigned()
				: mainFrame.project.scenes.find(newChapter));
		if (Objects.equals(oldChapter, newChapter)) {
			sc.remove(scene);
		}
		scene.setChapter(newChapter);
		int idx = sc.indexOf(target);
		if (idx == -1) {
			sc.add(scene);
		} else {
			sc.add(idx, scene);
		}
		idx = 1;
		for (Scene s : sc) {
			s.setSceneno(idx++);
		}
		mainFrame.project.scenes.renumber(newChapter);
		mainFrame.getBookController().updateEntity(scene);
		mainFrame.setUpdated();
	}

	/**
	 * drop the given scene into the given chapter in last position
	 *
	 * @param scene
	 * @param chapter
	 */
	private void dropSceneInChapter(Scene scene, Chapter chapter) {
		//LOG.trace(TT + "dropSceneInChapter(scene=" + LOG.trace(scene)
		//		+ ", chapter=" + LOG.trace(chapter) + ")");
		if (chapter == null || chapter.getId() == -1L) {
			scene.setChapter();
			List<Scene> ls = mainFrame.project.scenes.findUnassigned();
			int n = 1;
			for (Scene s : ls) {
				s.setSceneno(n++);
			}
		} else {
			List<Scene> ls = mainFrame.project.scenes.find(chapter);
			if (scene.hasChapter() && scene.getChapter().equals(chapter)) {
				ls.remove(scene);
			}
			@SuppressWarnings("null")
			int n = (ls.isEmpty() ? 1 : ls.get(ls.size() - 1).getSceneno());
			scene.setChapter(chapter);
			scene.setSceneno(++n);
			mainFrame.project.scenes.renumber(chapter);
		}
		mainFrame.getBookController().updateEntity(scene);
		mainFrame.setUpdated();
	}

}
