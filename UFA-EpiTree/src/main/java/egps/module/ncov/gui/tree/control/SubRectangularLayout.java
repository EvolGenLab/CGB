package egps.module.ncov.gui.tree.control;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeListener;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.enums.TreeLayoutControlPanel;

public class SubRectangularLayout extends CommonSubLayoutPanel implements Turn2ThisLayoutPanel {
	protected JSlider rootLengthSlider;
	protected JSpinner rootLengthSpinner;
	protected ChangeListener rootLengthSpinnerChangeListener;
	private JSlider curvatureSlider;
	private JSpinner curvatureSpinner;
	private ChangeListener curvatureSpinnerChangeListener;
	private JCheckBox chckbxAlignToTip;

	private JRadioButton rdbtnPhylogram;
	private JRadioButton rdbtnClado2tip;
	private JRadioButton rdbtnCladoWithEqual;
	protected JCheckBox checkBoxShowRoot;
	protected Font globalFont = SarsCov2ViewerController.getGlobalFont();

	/**
	 * Create the panel.
	 *
	 * @param controller
	 */
	public SubRectangularLayout(SarsCov2ViewerController controller) {
		super(controller);
		setPanel();

	}

	protected void setPanel() {
		setBorder(new EmptyBorder(0, 10, 0, 10));
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 100, 0, 0 };
		gridBagLayout.rowHeights = new int[] { 29, 29, 29, 0, 0, 29, 29, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0 };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		setLayout(gridBagLayout);

		ButtonGroup buttonGroup = new ButtonGroup();
		rdbtnPhylogram = new JRadioButton("Phylogram");
		rdbtnPhylogram.setFont(globalFont);
		rdbtnPhylogram.setFocusable(false);
		rdbtnPhylogram.setSelected(true);
		GridBagConstraints gbc_rdbtnPhylogram = new GridBagConstraints();
		gbc_rdbtnPhylogram.anchor = GridBagConstraints.WEST;
		gbc_rdbtnPhylogram.fill = GridBagConstraints.VERTICAL;
		gbc_rdbtnPhylogram.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnPhylogram.gridx = 0;
		gbc_rdbtnPhylogram.gridy = 0;
		add(rdbtnPhylogram, gbc_rdbtnPhylogram);
		buttonGroup.add(rdbtnPhylogram);
		rdbtnPhylogram.addItemListener(e -> {
			if (rdbtnPhylogram.isSelected()) {
				actionsTurn2ThisLayout(null);
			} else {
				chckbxAlignToTip.setEnabled(false);
			}
		});

		chckbxAlignToTip = new JCheckBox("Align to tip");
		chckbxAlignToTip.setFocusable(false);
		chckbxAlignToTip.setFont(globalFont);
		GridBagConstraints gbc_chckbxAlignToTip = new GridBagConstraints();
		gbc_chckbxAlignToTip.insets = new Insets(0, 0, 5, 0);
		gbc_chckbxAlignToTip.gridx = 2;
		gbc_chckbxAlignToTip.gridy = 0;
		add(chckbxAlignToTip, gbc_chckbxAlignToTip);
		chckbxAlignToTip.addItemListener(e -> {
			actionsTurn2ThisLayout(null);
			controller.refreshPhylogeneticTree();
		});

		rdbtnClado2tip = new JRadioButton("Cladogram align to tip");
		rdbtnClado2tip.setFont(globalFont);
		rdbtnClado2tip.setFocusable(false);
		GridBagConstraints gbc_rdbtnClado2tip = new GridBagConstraints();
		gbc_rdbtnClado2tip.anchor = GridBagConstraints.WEST;
		gbc_rdbtnClado2tip.gridwidth = 3;
		gbc_rdbtnClado2tip.fill = GridBagConstraints.VERTICAL;
		gbc_rdbtnClado2tip.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnClado2tip.gridx = 0;
		gbc_rdbtnClado2tip.gridy = 1;
		add(rdbtnClado2tip, gbc_rdbtnClado2tip);
		buttonGroup.add(rdbtnClado2tip);
		rdbtnClado2tip.addItemListener(e -> {
			if (e.getStateChange() == ItemEvent.SELECTED) {
				actionsTurn2ThisLayout(null);
			}
		});

		rdbtnCladoWithEqual = new JRadioButton("Cladogram with equal length");
		rdbtnCladoWithEqual.setFont(globalFont);
		rdbtnCladoWithEqual.setFocusable(false);
		GridBagConstraints gbc_rdbtnCladoWithEqual = new GridBagConstraints();
		gbc_rdbtnCladoWithEqual.anchor = GridBagConstraints.WEST;
		gbc_rdbtnCladoWithEqual.gridwidth = 3;
		gbc_rdbtnCladoWithEqual.fill = GridBagConstraints.VERTICAL;
		gbc_rdbtnCladoWithEqual.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnCladoWithEqual.gridx = 0;
		gbc_rdbtnCladoWithEqual.gridy = 2;
		add(rdbtnCladoWithEqual, gbc_rdbtnCladoWithEqual);
		buttonGroup.add(rdbtnCladoWithEqual);
		rdbtnCladoWithEqual.addItemListener(e -> {
			if (e.getStateChange() == ItemEvent.SELECTED) {
				actionsTurn2ThisLayout(null);
			}
		});

		curvatureSlider = new JSlider();
		curvatureSlider.setFocusable(false);
		curvatureSlider.setValue(0);
		curvatureSlider.setMaximum(100);
		curvatureSlider.setPreferredSize(new Dimension(100, 23));

		JSeparator separator_1 = new JSeparator();
		GridBagConstraints gbc_separator_1 = new GridBagConstraints();
		gbc_separator_1.gridwidth = 3;
		gbc_separator_1.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator_1.insets = new Insets(0, 0, 5, 0);
		gbc_separator_1.gridx = 0;
		gbc_separator_1.gridy = 3;
		add(separator_1, gbc_separator_1);

		JLabel lblNewLabel = new JLabel("Curvature ");
		lblNewLabel.setFont(globalFont);
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.gridwidth = 2;
		gbc_lblNewLabel.anchor = GridBagConstraints.WEST;
		gbc_lblNewLabel.insets = new Insets(0, 15, 5, 5);
		gbc_lblNewLabel.gridx = 0;
		gbc_lblNewLabel.gridy = 4;
		add(lblNewLabel, gbc_lblNewLabel);
		GridBagConstraints gbc_curvatureSlider = new GridBagConstraints();
		gbc_curvatureSlider.gridwidth = 2;
		gbc_curvatureSlider.insets = new Insets(0, 0, 5, 0);
		gbc_curvatureSlider.gridx = 0;
		gbc_curvatureSlider.gridy = 5;
		add(curvatureSlider, gbc_curvatureSlider);

		curvatureSpinner = new JSpinner();
		curvatureSpinner.setFont(globalFont);
		curvatureSpinner.setModel(new SpinnerNumberModel(0, 0, 100, 1));
		GridBagConstraints gbc_curvatureSpinner = new GridBagConstraints();
		gbc_curvatureSpinner.anchor = GridBagConstraints.WEST;
		gbc_curvatureSpinner.insets = new Insets(0, 0, 5, 0);
		gbc_curvatureSpinner.gridx = 2;
		gbc_curvatureSpinner.gridy = 5;
		add(curvatureSpinner, gbc_curvatureSpinner);
		curvatureSpinnerChangeListener = e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			curvatureSlider.setValue(value);
			controller.getTreeLayoutProperties().getRectangularLayoutPropertiy().setCurvature(value);
			controller.refreshPhylogeneticTree();
		};
		curvatureSpinner.addChangeListener(curvatureSpinnerChangeListener);
		curvatureSlider.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = curvatureSlider.getValue();
				curvatureSpinner.setValue(value);
			}
		});

		checkBoxShowRoot = new JCheckBox("Show root");
		checkBoxShowRoot.setFocusable(false);
		checkBoxShowRoot.setToolTipText("");
		checkBoxShowRoot.setFont(globalFont);
		GridBagConstraints gbc_checkBoxShowOutgroup = new GridBagConstraints();
		gbc_checkBoxShowOutgroup.gridwidth = 2;
		gbc_checkBoxShowOutgroup.anchor = GridBagConstraints.WEST;
		gbc_checkBoxShowOutgroup.insets = new Insets(0, 5, 5, 5);
		gbc_checkBoxShowOutgroup.gridx = 0;
		gbc_checkBoxShowOutgroup.gridy = 6;
		add(checkBoxShowRoot, gbc_checkBoxShowOutgroup);
		checkBoxShowRoot.addItemListener(e -> {
			boolean selected = (e.getStateChange() == ItemEvent.SELECTED);
			controller.getTreeLayoutProperties().setShowRoot(selected);
			controller.refreshPhylogeneticTree();

			rootLengthSlider.setEnabled(selected);
			rootLengthSpinner.setEnabled(selected);
		});

		rootLengthSlider = new JSlider();
		rootLengthSlider.setFocusable(false);
		rootLengthSlider.setValue(20);
		rootLengthSlider.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = rootLengthSlider.getValue();
				rootLengthSpinner.setValue(value);
			}
		});

		rootLengthSlider.setPreferredSize(new Dimension(100, 23));
		GridBagConstraints gbc_rootLengthSlider = new GridBagConstraints();
		gbc_rootLengthSlider.gridwidth = 2;
		gbc_rootLengthSlider.gridx = 0;
		gbc_rootLengthSlider.gridy = 7;

		add(rootLengthSlider, gbc_rootLengthSlider);

		rootLengthSpinner = new JSpinner();
		rootLengthSpinner.setFont(globalFont);
		rootLengthSpinner.setModel(new SpinnerNumberModel(20, 0, 100, 1));
		GridBagConstraints gbc_rootLengthSpinner = new GridBagConstraints();
		gbc_rootLengthSpinner.anchor = GridBagConstraints.WEST;
		gbc_rootLengthSpinner.gridx = 2;
		gbc_rootLengthSpinner.gridy = 7;

		add(rootLengthSpinner, gbc_rootLengthSpinner);

		rootLengthSpinnerChangeListener = e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			rootLengthSlider.setValue(value);
			controller.getTreeLayoutProperties().setRootTipLength(value);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		}

		;
		rootLengthSpinner.addChangeListener(rootLengthSpinnerChangeListener);

		rootLengthSlider.setEnabled(false);
		rootLengthSpinner.setEnabled(false);
	}

	@Override
	public void actionsTurn2ThisLayout(TreeLayoutControlPanel conPanl) {
		if (rdbtnPhylogram.isSelected()) {
			if (chckbxAlignToTip.isSelected()) {
				controller.getGlobalPhylogeneticTreePanel()
						.updateViewAccording2TreeLayout(TreeLayout.RECT_PHYLO_ALIGN2TIP);
			} else {
				controller.getGlobalPhylogeneticTreePanel().updateViewAccording2TreeLayout(TreeLayout.RECT_PHYLO_LEFT);
			}
			chckbxAlignToTip.setEnabled(true);
		} else if (rdbtnClado2tip.isSelected()) {
			controller.getGlobalPhylogeneticTreePanel()
					.updateViewAccording2TreeLayout(TreeLayout.RECT_CLADO_ALIGNED_LEFT);
			chckbxAlignToTip.setEnabled(false);
		} else if (rdbtnCladoWithEqual.isSelected()) {
			controller.getGlobalPhylogeneticTreePanel()
					.updateViewAccording2TreeLayout(TreeLayout.RECT_CLADO_EQUAL_LEFT);
			chckbxAlignToTip.setEnabled(false);
		} else {
			// should not happen
		}

		boolean showRoot = controller.getTreeLayoutProperties().isShowRoot();
		checkBoxShowRoot.setSelected(showRoot);
	}

}
