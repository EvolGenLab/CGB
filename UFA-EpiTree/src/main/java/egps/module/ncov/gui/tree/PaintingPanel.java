package egps.module.ncov.gui.tree;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.plugin.unified.NeededResource4SARSCov2;

@SuppressWarnings("serial")
public class PaintingPanel extends JPanel {

	private BaseLayout treeLayout;

	public PaintingPanel() {

	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);

		if (treeLayout == null) {
			return;
		}

		Graphics2D g2d = (Graphics2D) g;
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_GASP);

		if (NeededResource4SARSCov2.debug) {
			long startTime = System.currentTimeMillis();
			treeLayout.paintGraphics(g2d);
			treeLayout.drawFixedTitle(g2d, getWidth(), getHeight());
			long timeWithMs = System.currentTimeMillis() - startTime;
			System.out.println("This is painting tree: " + timeWithMs + " ms, ( " + timeWithMs / 1000 + " s )!");
		} else {

			treeLayout.paintGraphics(g2d);

			treeLayout.drawFixedTitle(g2d, getWidth(), getHeight());
		}

		g2d.dispose();
	}

	public void setTreeLayout(BaseLayout treeLayout) {
		this.treeLayout = treeLayout;
	}

}
