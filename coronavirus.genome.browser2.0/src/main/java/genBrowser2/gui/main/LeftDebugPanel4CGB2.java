package genBrowser2.gui.main;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Optional;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import genBrowser2.server.CGB2dot0PropertyCarrier;
import genBrowser2.server.getsampletree.SampleParameters;

public class LeftDebugPanel4CGB2 extends JPanel {

	private Logger log = Logger.getLogger(this.getClass().getName());

	private final SarsCov2ViewerController controller;
	private JTextField textFieldCGBID;
	private JSpinner spinnerDimOfWidth;
	private JSpinner spinnerDimOfHeight;

	/**
	 * Create the panel.
	 * 
	 * @param controller
	 */
	public LeftDebugPanel4CGB2(SarsCov2ViewerController controller) {

		this.controller = controller;

		setBorder(new EmptyBorder(5, 5, 5, 5));
		setLayout(new BorderLayout(0, 0));

		JLabel lbl_debugPanelTitle = new JLabel("CGB2.0 loading procedure");
		lbl_debugPanelTitle.setHorizontalAlignment(SwingConstants.CENTER);
		add(lbl_debugPanelTitle, BorderLayout.NORTH);

		JPanel panel = new JPanel();
		add(panel, BorderLayout.CENTER);
		GridBagLayout gbl_panel = new GridBagLayout();
		gbl_panel.columnWidths = new int[] { 0, 0, 0 };
		gbl_panel.rowHeights = new int[] { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };
		gbl_panel.columnWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
		gbl_panel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		panel.setLayout(gbl_panel);

		JLabel lbl_1_importData = new JLabel("Import data to global tree");
		GridBagConstraints gbc_lbl_1_importData = new GridBagConstraints();
		gbc_lbl_1_importData.insets = new Insets(0, 0, 5, 5);
		gbc_lbl_1_importData.gridx = 0;
		gbc_lbl_1_importData.gridy = 0;
		panel.add(lbl_1_importData, gbc_lbl_1_importData);

		JButton btnStep1 = new JButton("Step1");
		GridBagConstraints gbc_btnStep1 = new GridBagConstraints();
		gbc_btnStep1.insets = new Insets(0, 0, 5, 0);
		gbc_btnStep1.gridx = 1;
		gbc_btnStep1.gridy = 0;
		panel.add(btnStep1, gbc_btnStep1);

		JLabel lblFlagColor = new JLabel("Show in anthoer tab");
		GridBagConstraints gbc_lblFlagColor = new GridBagConstraints();
		gbc_lblFlagColor.insets = new Insets(0, 0, 5, 5);
		gbc_lblFlagColor.gridx = 0;
		gbc_lblFlagColor.gridy = 1;
		panel.add(lblFlagColor, gbc_lblFlagColor);

		JButton btnStep2 = new JButton("Step2");
		GridBagConstraints gbc_btnStep2 = new GridBagConstraints();
		gbc_btnStep2.insets = new Insets(0, 0, 5, 0);
		gbc_btnStep2.gridx = 1;
		gbc_btnStep2.gridy = 1;
		panel.add(btnStep2, gbc_btnStep2);

		JLabel lblNewLabel = new JLabel("Calculate freq.");
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel.gridx = 0;
		gbc_lblNewLabel.gridy = 2;
		panel.add(lblNewLabel, gbc_lblNewLabel);

		JButton btnStep3 = new JButton("Step3");
		GridBagConstraints gbc_btnStep3 = new GridBagConstraints();
		gbc_btnStep3.insets = new Insets(0, 0, 5, 0);
		gbc_btnStep3.gridx = 1;
		gbc_btnStep3.gridy = 2;
		panel.add(btnStep3, gbc_btnStep3);

		JLabel lblTemporaryOperation = new JLabel("Temporary operation");
		GridBagConstraints gbc_lblTemporaryOperation = new GridBagConstraints();
		gbc_lblTemporaryOperation.insets = new Insets(0, 0, 5, 5);
		gbc_lblTemporaryOperation.gridx = 0;
		gbc_lblTemporaryOperation.gridy = 3;
		panel.add(lblTemporaryOperation, gbc_lblTemporaryOperation);

		JButton btn_stepTemp = new JButton("StepTemp");
		GridBagConstraints gbc_btn_stepTemp = new GridBagConstraints();
		gbc_btn_stepTemp.insets = new Insets(0, 0, 5, 0);
		gbc_btn_stepTemp.gridx = 1;
		gbc_btn_stepTemp.gridy = 3;
		panel.add(btn_stepTemp, gbc_btn_stepTemp);

		JLabel lblNewLabel_1 = new JLabel("Some extra operations");
		GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
		gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel_1.gridx = 0;
		gbc_lblNewLabel_1.gridy = 5;
		panel.add(lblNewLabel_1, gbc_lblNewLabel_1);

		JLabel lblNewLabel_2 = new JLabel("Dim of width");
		GridBagConstraints gbc_lblNewLabel_2 = new GridBagConstraints();
		gbc_lblNewLabel_2.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel_2.gridx = 0;
		gbc_lblNewLabel_2.gridy = 6;
		panel.add(lblNewLabel_2, gbc_lblNewLabel_2);

		spinnerDimOfWidth = new JSpinner();
		spinnerDimOfWidth.setModel(new SpinnerNumberModel(800, 10, 9000, 5));
		GridBagConstraints gbc_spinnerDimOfWidth = new GridBagConstraints();
		gbc_spinnerDimOfWidth.insets = new Insets(0, 0, 5, 0);
		gbc_spinnerDimOfWidth.gridx = 1;
		gbc_spinnerDimOfWidth.gridy = 6;
		panel.add(spinnerDimOfWidth, gbc_spinnerDimOfWidth);

		JLabel lblNewLabel_3 = new JLabel("Dim of height");
		GridBagConstraints gbc_lblNewLabel_3 = new GridBagConstraints();
		gbc_lblNewLabel_3.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel_3.gridx = 0;
		gbc_lblNewLabel_3.gridy = 7;
		panel.add(lblNewLabel_3, gbc_lblNewLabel_3);

		spinnerDimOfHeight = new JSpinner();
		spinnerDimOfHeight.setModel(new SpinnerNumberModel(800, 10, 9000, 5));
		GridBagConstraints gbc_spinnerDimOfHeight = new GridBagConstraints();
		gbc_spinnerDimOfHeight.insets = new Insets(0, 0, 5, 0);
		gbc_spinnerDimOfHeight.gridx = 1;
		gbc_spinnerDimOfHeight.gridy = 7;
		panel.add(spinnerDimOfHeight, gbc_spinnerDimOfHeight);

		JLabel lblNewLabel_5 = new JLabel("CGBID");
		GridBagConstraints gbc_lblNewLabel_5 = new GridBagConstraints();
		gbc_lblNewLabel_5.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel_5.gridx = 0;
		gbc_lblNewLabel_5.gridy = 8;
		panel.add(lblNewLabel_5, gbc_lblNewLabel_5);

		textFieldCGBID = new JTextField();
		GridBagConstraints gbc_textFieldCGBID = new GridBagConstraints();
		gbc_textFieldCGBID.insets = new Insets(0, 0, 5, 0);
		gbc_textFieldCGBID.fill = GridBagConstraints.HORIZONTAL;
		gbc_textFieldCGBID.gridx = 1;
		gbc_textFieldCGBID.gridy = 8;
		panel.add(textFieldCGBID, gbc_textFieldCGBID);
		textFieldCGBID.setColumns(10);

		JLabel lblNewLabel_4 = new JLabel("Resample the tree");
		GridBagConstraints gbc_lblNewLabel_4 = new GridBagConstraints();
		gbc_lblNewLabel_4.insets = new Insets(0, 0, 0, 5);
		gbc_lblNewLabel_4.gridx = 0;
		gbc_lblNewLabel_4.gridy = 9;
		panel.add(lblNewLabel_4, gbc_lblNewLabel_4);

		JButton btnReSample = new JButton("ReSample");
		GridBagConstraints gbc_btnReSample = new GridBagConstraints();
		gbc_btnReSample.gridx = 1;
		gbc_btnReSample.gridy = 9;
		panel.add(btnReSample, gbc_btnReSample);

		btnReSample.addActionListener(e -> {
			action4reSampling(controller);
		});

		btn_stepTemp.addActionListener(e -> {
			action4temporaryDebug(controller);
		});

		btnStep1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

			}
		});

		btnStep2.addActionListener(e -> {
			// actions4debug2seeMinismNode(controller);
		});

		btnStep3.addActionListener(e -> {

		});

	}

	private void action4temporaryDebug(SarsCov2ViewerController controller2) {
//		new Thread(() -> {
//			long startTime = System.currentTimeMillis();
//
//			GraphicsNode sampleTree = null;
//
//			try {
//				FileInputStream fileInputStream = new FileInputStream(new File(
//						"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_7July.out/a4/adj1/sampled.zip"));
//				NCov19Data<GraphicsNode> readZippedFileFromWebServer = IOEncapsulator2dot0
//						.readZippedFileFromWebServer(fileInputStream);
//				sampleTree = readZippedFileFromWebServer.getRootNode();
//			} catch (Exception e) {
//				e.printStackTrace();
//			}
//
//			log.log(Level.INFO, "Take time of {0} ms to re sampling.", (System.currentTimeMillis() - startTime));
//
//			controller.getMain().addPhylogeneticTreeTab(sampleTree);
//
//		}).start();

	}

	public CGB2dot0PropertyCarrier getCarrier() {
		Optional<CGB2dot0PropertyCarrier> carrier2 = NeededResource4CGB2dot0.getCarrier();

		if (carrier2.isPresent()) {
			return carrier2.get();
		} else {
			throw new UnsupportedOperationException("Sorry, you need to lauch the CGB2.0 with the local file.");
		}
	}

	void action4reSampling(SarsCov2ViewerController controller) {

		System.out.println("action4reSampling has been submitted.");
		new Thread(() -> {

		}).start();

	}

}
