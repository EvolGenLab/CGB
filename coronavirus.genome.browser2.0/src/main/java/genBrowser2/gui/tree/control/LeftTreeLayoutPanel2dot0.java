package genBrowser2.gui.tree.control;

import java.awt.BorderLayout;
import java.awt.CardLayout;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayoutControlPanel;
import egps.module.ncov.gui.tree.control.LeftTreeLayoutPanel;

public class LeftTreeLayoutPanel2dot0 extends LeftTreeLayoutPanel {

	public LeftTreeLayoutPanel2dot0(SarsCov2ViewerController controller) {
		super(controller);
	}

	protected void setTopPanel() {
		JPanel topPanelContainner = new JPanel(new BorderLayout());
		// layout的选择和切换、
		// 虽然2.0没有layout的切换了，但下面这3行不能注释，否则toplayoutSwither会报空指针
		toplayoutSwither = new LayoutSwither2dot0(this);
		topPanelContainner.add(toplayoutSwither, BorderLayout.NORTH);
		controller.setTreeLayoutSwither(toplayoutSwither);

		zoomAndRotateContainner = new ZoomAndRotateContainner2dot0(controller);
		zoomAndRotateContainner.setBorder(new EmptyBorder(15, 15, 0, 0));
		topPanelContainner.add(zoomAndRotateContainner, BorderLayout.CENTER);

		add(topPanelContainner, BorderLayout.NORTH);
	}

	protected void setCenterPanel() {

		cardLayout = new CardLayout(5, 5);
		centerPanelContainner = new JPanel(cardLayout);
		add(centerPanelContainner, BorderLayout.CENTER);

		subRectLayout = new SubRectangularLayout2dot0(controller);
		centerPanelContainner.add(subRectLayout, TreeLayoutControlPanel.RECTANGULAR_LAYOUT.getName());

	}

}
