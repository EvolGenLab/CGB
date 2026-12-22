package egps.module.ncov.gui.tree.control;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.enums.TreeLayoutControlPanel;

public class SubRadicalLayout extends CommonSubLayoutPanel implements Turn2ThisLayoutPanel {

    private JRadioButton rdbtnPhylogram;
    
    
    public SubRadicalLayout(SarsCov2ViewerController controller) {
        super(controller);
        setBorder(new EmptyBorder(0, 10, 0, 10));

        Font globalFont = SarsCov2ViewerController.getGlobalFont();

        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[]{0, 0, 0, 0};
        gridBagLayout.rowHeights = new int[]{0, 0, 0, 0, 0, 0};
        gridBagLayout.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[]{0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);

        ButtonGroup buttonGroup = new ButtonGroup();

        rdbtnPhylogram = new JRadioButton("Phylogram");
        rdbtnPhylogram.setFont(globalFont);
        rdbtnPhylogram.setFocusable(false);
        GridBagConstraints gbc_rdbtnPhylogram = new GridBagConstraints();
        gbc_rdbtnPhylogram.anchor = GridBagConstraints.WEST;
        gbc_rdbtnPhylogram.insets = new Insets(0, 0, 5, 5);
        gbc_rdbtnPhylogram.gridx = 1;
        gbc_rdbtnPhylogram.gridy = 0;
        add(rdbtnPhylogram, gbc_rdbtnPhylogram);
        rdbtnPhylogram.setSelected(true);
        rdbtnPhylogram.addItemListener(e -> {
            if (rdbtnPhylogram.isSelected()) {
                doUpdateAction();
            }
        });

        buttonGroup.add(rdbtnPhylogram);

        JRadioButton rdbtnCladogram = new JRadioButton("Cladogram");
        rdbtnCladogram.setFocusable(false);
        rdbtnCladogram.setFont(globalFont);
        GridBagConstraints gbc_rdbtnCladogram = new GridBagConstraints();
        gbc_rdbtnCladogram.anchor = GridBagConstraints.WEST;
        gbc_rdbtnCladogram.insets = new Insets(0, 0, 5, 5);
        gbc_rdbtnCladogram.gridx = 1;
        gbc_rdbtnCladogram.gridy = 1;
        add(rdbtnCladogram, gbc_rdbtnCladogram);
        rdbtnCladogram.addItemListener(e -> {
            if (rdbtnCladogram.isSelected()) {
                doUpdateAction();
            }
        });
        buttonGroup.add(rdbtnCladogram);
        
        JSeparator separator = new JSeparator();
        GridBagConstraints gbc_separator = new GridBagConstraints();
        gbc_separator.insets = new Insets(0, 0, 5, 0);
        gbc_separator.gridwidth = 3;
        gbc_separator.fill = GridBagConstraints.HORIZONTAL;
        gbc_separator.gridx = 1;
        gbc_separator.gridy = 2;
        add(separator, gbc_separator);
        
        JLabel lblRotation = new JLabel("Rotation");
        lblRotation.setFont(globalFont);
        GridBagConstraints gbc_lblRotation = new GridBagConstraints();
        gbc_lblRotation.anchor = GridBagConstraints.WEST;
        gbc_lblRotation.insets = new Insets(0, 0, 5, 5);
        gbc_lblRotation.gridx = 1;
        gbc_lblRotation.gridy = 3;
        add(lblRotation, gbc_lblRotation);
        
        JSlider slider = new JSlider();
        slider.setPreferredSize(new Dimension(100, 23));
        slider.setValue(0);
        slider.setMaximum(360);
        slider.setFocusable(false);
        GridBagConstraints gbc_slider = new GridBagConstraints();
        gbc_slider.anchor = GridBagConstraints.WEST;
        gbc_slider.insets = new Insets(0, 0, 0, 5);
        gbc_slider.gridx = 1;
        gbc_slider.gridy = 4;
        add(slider, gbc_slider);
       
        
        JSpinner spinner = new JSpinner();
        spinner.setModel(new SpinnerNumberModel(0, 0, 360, 1));
        spinner.setFont(globalFont);
        GridBagConstraints gbc_spinner = new GridBagConstraints();
        gbc_spinner.gridx = 2;
        gbc_spinner.gridy = 4;
        add(spinner, gbc_spinner);
        
        
        slider.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = slider.getValue();
				spinner.setValue(value);
			}
		});
        spinner.addChangeListener(e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			slider.setValue(value);
			controller.getTreeLayoutProperties().setRadicalLayoutRotationDeg(value);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		});

    }

    @Override
    public void actionsTurn2ThisLayout(TreeLayoutControlPanel conPanl) {
        doUpdateAction();

    }

    private void doUpdateAction() {
        if (rdbtnPhylogram.isSelected()) {
            controller.getGlobalPhylogeneticTreePanel().updateViewAccording2TreeLayout(TreeLayout.RADIAL_PHYLO);
        } else {
            controller.getGlobalPhylogeneticTreePanel().updateViewAccording2TreeLayout(TreeLayout.RADIAL_CLADO);
        }

    }

}
