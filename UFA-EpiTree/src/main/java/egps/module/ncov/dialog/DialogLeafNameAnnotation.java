package egps.module.ncov.dialog;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.gui.tree.annotation.DrawPropLeafNameAnno;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.GraphicsNode;


@SuppressWarnings("serial")
public class DialogLeafNameAnnotation extends AbstarctShowAnnotationDialog {

	private JPanel parameterPanel;
	private JButton changeColorButton;
	private NodeAnnotationDialogContainer nodeAnnotationDialog;
	
	private Font defaultFont = SarsCov2ViewerController.getGlobalFont();
	private SarsCov2ViewerController controller;

	public DialogLeafNameAnnotation(NodeAnnotationDialogContainer nodeAnnotationDialog, String nodeName, SarsCov2ViewerController controller) {
		super.userObject = nodeName;
		this.nodeAnnotationDialog = nodeAnnotationDialog;
		this.controller = controller;
	}

	@Override
	public JComponent getViewJPanel() {
		return createPeripheryAnnotationJPanel();
	}

	private JPanel createPeripheryAnnotationJPanel() {
		if (parameterPanel == null) {
			parameterPanel = new JPanel();
			parameterPanel.setLayout(new GridBagLayout());
			TitledBorder titleBorder = new TitledBorder(null, "Parameters", TitledBorder.DEFAULT_JUSTIFICATION,
					TitledBorder.DEFAULT_POSITION, null, null);
			titleBorder.setTitleFont(SarsCov2ViewerController.getTitleFont());
			parameterPanel.setBorder(titleBorder);
			GridBagConstraints gridBagConstraints = new GridBagConstraints();
			gridBagConstraints.gridx = 0;
			gridBagConstraints.gridy = 0;
			gridBagConstraints.insets = new Insets(5, 5, 5, 5);
			gridBagConstraints.weightx = 0.5;


			gridBagConstraints.gridx = 0;
			gridBagConstraints.gridy = 2;
			JLabel shcolor = new JLabel("Shape color:");
			shcolor.setFont(defaultFont);
			parameterPanel.add(shcolor, gridBagConstraints);

			gridBagConstraints.gridx = 1;
			gridBagConstraints.gridy = 2;
			changeColorButton = new JButton();
			Color bg = new Color(204, 232, 207, 100);
			changeColorButton.setIcon(new ColorIcon(bg));
			
			changeColorButton.setPreferredSize(new Dimension(35, 25));
			
			changeColorButton.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent arg0) {
					
					ColorIcon icon = (ColorIcon) changeColorButton.getIcon();
					Color newColor = JColorChooser.showDialog(nodeAnnotationDialog, "Choose Color", icon.getColor());
					if (newColor != null) {
						icon.setColor(newColor);
						configurateAnnotationProperty2preview();
						nodeAnnotationDialog.updatePhylogeneticTreePanel();
					}
					
				}
			});
			parameterPanel.add(changeColorButton, gridBagConstraints);
		}
		
		return parameterPanel;
		
	}

	@Override
	public void configurateAnnotationProperty2preview() {
		AnnotationsProperties currentAnnotationsProperties = nodeAnnotationDialog.getCurrentAnnotationsProperties();
		currentAnnotationsProperties.clearAllAnnotation();
		
		GraphicsNode curreNode = nodeAnnotationDialog.getAVirtureRoot();
		Color lineColor = changeColorButton.getBackground();
		
		DrawPropLeafNameAnno draPropAno = new DrawPropLeafNameAnno(lineColor, curreNode);
		currentAnnotationsProperties.getLeafNameAnnos().add(draPropAno);
	}

}
