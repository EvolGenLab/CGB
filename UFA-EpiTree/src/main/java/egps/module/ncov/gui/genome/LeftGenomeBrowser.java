package egps.module.ncov.gui.genome;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import egps.SarsCov2Icons;
import egps.bosscode.GetSequence;
import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.simplot.ComparedSequenceResult;
import egps.module.ncov.calculator.simplot.SimPlotData;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.plugin.unified.SarsCov2MainFrame;

public class LeftGenomeBrowser extends JPanel {
    private final JSpinner spinnerEndPosition;
    private final JSpinner spinnerStartPosition;
    private final JRadioButton rdbtnProtein;
    private final JRadioButton rdbtnNeclotide;
    private final JButton moveOneLeft;
    private final JButton moveTwoLeft;
    private final JButton moveThreeLeft;
    private final JButton moveOneRight;
    private final JButton moveTwoRight;
    private final JButton moveThreeRight;
    private final int moveUnitLength = 1000;

    private SarsCov2ViewerController controller;
    private final String DEFAULTELEMENTINPUTFILE = "config/bioData/key_domains.txt";
    private final String batCoVRaTG13 = "Bat-CoV-RaTG13";
    private final String pangolinCoV = "Pangolin-CoV";
    private final String humanSARSCoV = "Human-SARS-CoV";
    private final String batSARSCoV1 = "Bat-SARS-CoV1";
    private final String batSARSCoV2 = "Bat-SARS-CoV2";
    private JSpinner spinnerWindowStep;
    private JSpinner spinnerWindowSize;

    /**
     * Create the panel.
     */
    public LeftGenomeBrowser(SarsCov2ViewerController controller) {
        Font globalFont = SarsCov2ViewerController.getGlobalFont();
        Font titleFont = SarsCov2ViewerController.getTitleFont();
        this.controller = controller;

        setBorder(new EmptyBorder(15, 15, 15, 15));
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[]{0, 0, 0, 0, 0, 0};
        gridBagLayout.rowHeights = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0};
        gridBagLayout.columnWeights = new double[]{0.0, 0.0, 0.0, 0.0, 0.0, 0.0};
        gridBagLayout.rowWeights = new double[]{0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
                0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
                Double.MIN_VALUE};
        setLayout(gridBagLayout);

        JLabel lblExpensionArea = new JLabel("Genomic region");
        lblExpensionArea.setFont(titleFont);
        GridBagConstraints gbc_lblExpensionArea = new GridBagConstraints();
        gbc_lblExpensionArea.insets = new Insets(0, 0, 5, 5);
        gbc_lblExpensionArea.anchor = GridBagConstraints.WEST;
        gbc_lblExpensionArea.gridwidth = 4;
        gbc_lblExpensionArea.gridx = 0;
        gbc_lblExpensionArea.gridy = 0;
        add(lblExpensionArea, gbc_lblExpensionArea);

        JLabel lblStartLocation = new JLabel(" Start position");
        lblStartLocation.setFont(globalFont);
        GridBagConstraints gbc_lblStartLocation = new GridBagConstraints();
        gbc_lblStartLocation.gridwidth = 2;
        gbc_lblStartLocation.insets = new Insets(0, 0, 5, 5);
        gbc_lblStartLocation.gridx = 0;
        gbc_lblStartLocation.gridy = 1;
        add(lblStartLocation, gbc_lblStartLocation);

        spinnerStartPosition = new JSpinner();
        spinnerStartPosition.setFont(globalFont);
        Ncov2019GenomeDrawProperties drawProperties = controller.getDrawProperties();
        int drawStart = drawProperties.getDrawStart();
        int drawEnd = drawProperties.getDrawEnd();
        spinnerStartPosition.setModel(new SpinnerNumberModel(drawStart, 1, drawEnd, 1));
        GridBagConstraints gbc_spinnerStartPosition = new GridBagConstraints();
        gbc_spinnerStartPosition.fill = GridBagConstraints.HORIZONTAL;
        gbc_spinnerStartPosition.gridwidth = 3;
        gbc_spinnerStartPosition.insets = new Insets(0, 0, 5, 5);
        gbc_spinnerStartPosition.gridx = 3;
        gbc_spinnerStartPosition.gridy = 1;
        add(spinnerStartPosition, gbc_spinnerStartPosition);

        JLabel lblEndLocation = new JLabel("End position");
        lblEndLocation.setFont(globalFont);
        GridBagConstraints gbc_lblEndLocation = new GridBagConstraints();
        gbc_lblEndLocation.gridwidth = 2;
        gbc_lblEndLocation.insets = new Insets(0, 0, 5, 5);
        gbc_lblEndLocation.gridx = 0;
        gbc_lblEndLocation.gridy = 2;
        add(lblEndLocation, gbc_lblEndLocation);

        spinnerEndPosition = new JSpinner();
        spinnerEndPosition.setFont(globalFont);
        spinnerEndPosition.setModel(new SpinnerNumberModel(drawEnd - 1, 1, drawEnd - 1, 1));
        GridBagConstraints gbc_spinnerEnd = new GridBagConstraints();
        gbc_spinnerEnd.fill = GridBagConstraints.HORIZONTAL;
        gbc_spinnerEnd.gridwidth = 3;
        gbc_spinnerEnd.insets = new Insets(0, 0, 5, 5);
        gbc_spinnerEnd.gridx = 3;
        gbc_spinnerEnd.gridy = 2;
        add(spinnerEndPosition, gbc_spinnerEnd);

        JLabel lblMove = new JLabel("Move");
        lblMove.setFont(globalFont);
        GridBagConstraints gbc_lblMove = new GridBagConstraints();
        gbc_lblMove.insets = new Insets(0, 0, 5, 5);
        gbc_lblMove.gridx = 0;
        gbc_lblMove.gridy = 3;
        add(lblMove, gbc_lblMove);

        JButton btnNewButton = new JButton("Global view");
        btnNewButton.setIcon(SarsCov2Icons.get("global_view.png"));
        btnNewButton.setFont(globalFont);
        GridBagConstraints gbc_btnNewButton = new GridBagConstraints();
        gbc_btnNewButton.fill = GridBagConstraints.HORIZONTAL;
        gbc_btnNewButton.gridwidth = 3;
        gbc_btnNewButton.insets = new Insets(0, 0, 5, 0);
        gbc_btnNewButton.gridx = 3;
        gbc_btnNewButton.gridy = 3;
        add(btnNewButton, gbc_btnNewButton);
        btnNewButton.addActionListener(e -> {
            drawProperties.setDrawStart(1);
            drawProperties.setDrawEnd(29904);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });

        moveTwoLeft = new JButton();
        moveTwoLeft.setToolTipText("Move 50% to the left!");
        moveTwoLeft.setIcon(SarsCov2Icons.get("left2.png"));
        moveTwoLeft.setFocusPainted(false);
        // moveTwoLeft.setFont(globalFont);
        GridBagConstraints gbc_button_1 = new GridBagConstraints();
        gbc_button_1.fill = GridBagConstraints.HORIZONTAL;
        gbc_button_1.insets = new Insets(0, 0, 5, 5);
        gbc_button_1.gridx = 1;
        gbc_button_1.gridy = 4;
        add(moveTwoLeft, gbc_button_1);
        moveTwoLeft.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int tempMoveLength = (int)((end-start+1)*0.5);
            int moveLength = start > tempMoveLength ? tempMoveLength : start - 1;
            drawProperties.setDrawStart(start - moveLength);
            drawProperties.setDrawEnd(end - moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });
        moveOneLeft = new JButton();
        moveOneLeft.setToolTipText("Move 20% to the left!");
        moveOneLeft.setIcon(SarsCov2Icons.get("left.png"));
        moveOneLeft.setFocusPainted(false);
        // moveOneLeft.setFont(globalFont);
        GridBagConstraints gbc_button_2 = new GridBagConstraints();
        gbc_button_2.fill = GridBagConstraints.HORIZONTAL;
        gbc_button_2.insets = new Insets(0, 0, 5, 5);
        gbc_button_2.gridx = 2;
        gbc_button_2.gridy = 4;
        add(moveOneLeft, gbc_button_2);
        moveOneLeft.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int tempMoveLength = (int)((end-start+1)*0.2);
            int moveLength = start > tempMoveLength? tempMoveLength : start - 1;
            drawProperties.setDrawStart(start - moveLength);
            drawProperties.setDrawEnd(end - moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });
        moveOneRight = new JButton();
        moveOneRight.setToolTipText("Move 20% to the right!");
        moveOneRight.setIcon(SarsCov2Icons.get("right.png"));
        moveOneRight.setFocusPainted(false);
        // moveOneRight.setFont(globalFont);
        GridBagConstraints gbc_button_3 = new GridBagConstraints();
        gbc_button_3.insets = new Insets(0, 0, 5, 5);
        gbc_button_3.gridx = 3;
        gbc_button_3.gridy = 4;
        add(moveOneRight, gbc_button_3);
        moveOneRight.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int maxValue = drawProperties.getMaxValue();
            int moveMaxInterval = maxValue - end;
            int tempMoveLength = (int)((end-start+1)*0.2);
            int moveLength = moveMaxInterval > tempMoveLength ? tempMoveLength: moveMaxInterval;
            drawProperties.setDrawStart(start + moveLength);
            drawProperties.setDrawEnd(end + moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });
        moveTwoRight = new JButton();
        moveTwoRight.setFocusPainted(false);
        moveTwoRight.setToolTipText("Move 50% to the right!");
        moveTwoRight.setIcon(SarsCov2Icons.get("right2.png"));
        // moveTwoRight.setFont(globalFont);
        GridBagConstraints gbc_button_4 = new GridBagConstraints();
        gbc_button_4.insets = new Insets(0, 0, 5, 5);
        gbc_button_4.gridx = 4;
        gbc_button_4.gridy = 4;
        add(moveTwoRight, gbc_button_4);
        moveTwoRight.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int maxValue = drawProperties.getMaxValue();
            int moveMaxInterval = maxValue - end;
            int tempMoveLength = (int)((end-start+1)*0.5);
            int moveLength = moveMaxInterval > tempMoveLength ? tempMoveLength : moveMaxInterval;
            drawProperties.setDrawStart(start + moveLength);
            drawProperties.setDrawEnd(end + moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });

        moveThreeLeft = new JButton();
        moveThreeLeft.setToolTipText("Move 95% to the left!");
        moveThreeLeft.setIcon(SarsCov2Icons.get("left3.png"));
        moveThreeLeft.setFocusPainted(false);
        // moveThreeLeft.setFont(globalFont);
        GridBagConstraints gbc_btnNewButton11 = new GridBagConstraints();
        gbc_btnNewButton11.anchor = GridBagConstraints.EAST;
        // gbc_button.gridwidth = 2;
        gbc_btnNewButton11.insets = new Insets(0, 0, 5, 5);
        gbc_btnNewButton11.gridx = 0;
        gbc_btnNewButton11.gridy = 4;
        add(moveThreeLeft, gbc_btnNewButton11);
        moveThreeLeft.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int tempMoveLength = (int)((end-start+1)*0.95);
            int moveLength = start > tempMoveLength ? tempMoveLength : start - 1;
            drawProperties.setDrawStart(start - moveLength);
            drawProperties.setDrawEnd(end - moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });
        moveThreeRight = new JButton();
        moveThreeRight.setToolTipText("Move 95% to the right!");
        moveThreeRight.setIcon(SarsCov2Icons.get("right3.png"));
        // moveThreeRight.setFont(globalFont);
        moveThreeRight.setFocusPainted(false);
        GridBagConstraints gbc_button_5 = new GridBagConstraints();
        gbc_button_5.anchor = GridBagConstraints.WEST;
        // gbc_button_5.gridwidth = 2;
        gbc_button_5.insets = new Insets(0, 0, 5, 0);
        gbc_button_5.gridx = 5;
        gbc_button_5.gridy = 4;
        add(moveThreeRight, gbc_button_5);
        moveThreeRight.addActionListener(e -> {
            int start = drawProperties.getDrawStart();
            int end = drawProperties.getDrawEnd();
            int maxValue = drawProperties.getMaxValue();
            int moveMaxInterval = maxValue - end;
            int tempMoveLength = (int)((end-start+1)*0.95);
            int moveLength = moveMaxInterval > tempMoveLength ? tempMoveLength : moveMaxInterval;
            drawProperties.setDrawStart(start + moveLength);
            drawProperties.setDrawEnd(end + moveLength);
            controller.refreshViewGenomeBrowser();
            reSetValue();
        });

        JSeparator separator = new JSeparator();
        GridBagConstraints gbc_separator = new GridBagConstraints();
        gbc_separator.fill = GridBagConstraints.HORIZONTAL;
        gbc_separator.gridwidth = 6;
        gbc_separator.insets = new Insets(0, 0, 5, 0);
        gbc_separator.gridx = 0;
        gbc_separator.gridy = 5;
        add(separator, gbc_separator);

        ButtonGroup buttonGroup = new ButtonGroup();

        JLabel lblNewLabel_10 = new JLabel("Similarity plot");
        lblNewLabel_10.setFont(titleFont);
        GridBagConstraints gbc_lblNewLabel_10 = new GridBagConstraints();
        gbc_lblNewLabel_10.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_10.gridwidth = 3;
        gbc_lblNewLabel_10.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_10.gridx = 0;
        gbc_lblNewLabel_10.gridy = 7;
        add(lblNewLabel_10, gbc_lblNewLabel_10);
        SimPlotData simPlotData = controller.getDataModel().getSimPlotData();
        List<ComparedSequenceResult> comparedSequenceResults = simPlotData.getComparedSequenceResults();

        JButton buttonBatCovRaTG13 = new JButton("col");
        buttonBatCovRaTG13.setFocusable(false);
        buttonBatCovRaTG13.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                SwingUtilities.invokeLater(() -> {
                    Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor",
                            buttonBatCovRaTG13.getBackground());
                    if (color != null) {
                        // buttonBatCovRaTG13.setBackground(color);
                        buttonBatCovRaTG13.setIcon(new ColorIcon(color));
                        setColorByName(batCoVRaTG13, controller.getDataModel().getSimPlotData(), color);
                        controller.refreshViewGenomeBrowser();
                        controller.getDrawProperties().setReCalculator(true);
                    }
                });

            }

        });
        JLabel lblNewLabel_11 = new JLabel("Bat-Cov-RaTG13");
        lblNewLabel_11.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_11 = new GridBagConstraints();
        gbc_lblNewLabel_11.gridwidth = 3;
        gbc_lblNewLabel_11.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_11.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_11.gridx = 0;
        gbc_lblNewLabel_11.gridy = 8;
        add(lblNewLabel_11, gbc_lblNewLabel_11);
        buttonBatCovRaTG13.setFont(globalFont);
        GridBagConstraints gbc_buttonBatCovRaTG13 = new GridBagConstraints();
        gbc_buttonBatCovRaTG13.gridwidth = 2;
        gbc_buttonBatCovRaTG13.anchor = GridBagConstraints.EAST;
        gbc_buttonBatCovRaTG13.insets = new Insets(0, 0, 5, 5);
        gbc_buttonBatCovRaTG13.gridx = 4;
        gbc_buttonBatCovRaTG13.gridy = 8;
        add(buttonBatCovRaTG13, gbc_buttonBatCovRaTG13);
        // buttonBatCovRaTG13.setBackground(getColorByName(batCoVRaTG13,
        // comparedSequenceResults));
        buttonBatCovRaTG13.setIcon(new ColorIcon(getColorByName(batCoVRaTG13, comparedSequenceResults)));

        JButton buttonPangolinCov = new JButton("col");
        buttonPangolinCov.setFocusable(false);
        buttonPangolinCov.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                SwingUtilities.invokeLater(() -> {
                    Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor",
                            buttonBatCovRaTG13.getBackground());
                    if (color != null) {
                        // buttonPangolinCov.setBackground(color);
                        buttonPangolinCov.setIcon(new ColorIcon(color));
                        setColorByName(pangolinCoV, controller.getDataModel().getSimPlotData(), color);
                        controller.refreshViewGenomeBrowser();
                        controller.getDrawProperties().setReCalculator(true);
                    }
                });
            }
        });
        JLabel lblNewLabel_12 = new JLabel("Pangolin-Cov");
        lblNewLabel_12.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_12 = new GridBagConstraints();
        gbc_lblNewLabel_12.gridwidth = 3;
        gbc_lblNewLabel_12.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_12.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_12.gridx = 0;
        gbc_lblNewLabel_12.gridy = 9;
        add(lblNewLabel_12, gbc_lblNewLabel_12);
        buttonPangolinCov.setFont(globalFont);
        GridBagConstraints gbc_buttonPangolinCov = new GridBagConstraints();
        gbc_buttonPangolinCov.gridwidth = 2;
        gbc_buttonPangolinCov.anchor = GridBagConstraints.EAST;
        gbc_buttonPangolinCov.insets = new Insets(0, 0, 5, 5);
        gbc_buttonPangolinCov.gridx = 4;
        gbc_buttonPangolinCov.gridy = 9;
        add(buttonPangolinCov, gbc_buttonPangolinCov);
        // buttonPangolinCov.setBackground(getColorByName(pangolinCoV,
        // comparedSequenceResults));
        buttonPangolinCov.setIcon(new ColorIcon(getColorByName(pangolinCoV, comparedSequenceResults)));

        JButton buttonHumanSARSCov = new JButton("col");
        buttonHumanSARSCov.setFocusable(false);
        buttonHumanSARSCov.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                SwingUtilities.invokeLater(() -> {
                    Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor",
                            buttonBatCovRaTG13.getBackground());
                    if (color != null) {
                        // buttonHumanSARSCov.setBackground(color);
                        buttonHumanSARSCov.setIcon(new ColorIcon(color));
                        setColorByName(humanSARSCoV, controller.getDataModel().getSimPlotData(), color);
                        controller.refreshViewGenomeBrowser();
                        controller.getDrawProperties().setReCalculator(true);
                    }
                });
            }
        });

        JLabel lblNewLabel_13 = new JLabel("Human-SARS-CoV");
        lblNewLabel_13.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_13 = new GridBagConstraints();
        gbc_lblNewLabel_13.gridwidth = 3;
        gbc_lblNewLabel_13.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_13.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_13.gridx = 0;
        gbc_lblNewLabel_13.gridy = 10;
        add(lblNewLabel_13, gbc_lblNewLabel_13);
        buttonHumanSARSCov.setFont(globalFont);
        GridBagConstraints gbc_buttonHumanSARSCov = new GridBagConstraints();
        gbc_buttonHumanSARSCov.gridwidth = 2;
        gbc_buttonHumanSARSCov.anchor = GridBagConstraints.EAST;
        gbc_buttonHumanSARSCov.insets = new Insets(0, 0, 5, 5);
        gbc_buttonHumanSARSCov.gridx = 4;
        gbc_buttonHumanSARSCov.gridy = 10;
        add(buttonHumanSARSCov, gbc_buttonHumanSARSCov);
        // buttonHumanSARSCov.setBackground(getColorByName(humanSARSCoV,
        // comparedSequenceResults));
        buttonHumanSARSCov.setIcon(new ColorIcon(getColorByName(humanSARSCoV, comparedSequenceResults)));

        JLabel lblNewLabel_14 = new JLabel("Bat-SARS-Cov1");
        lblNewLabel_14.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_14 = new GridBagConstraints();
        gbc_lblNewLabel_14.gridwidth = 3;
        gbc_lblNewLabel_14.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_14.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_14.gridx = 0;
        gbc_lblNewLabel_14.gridy = 11;
        add(lblNewLabel_14, gbc_lblNewLabel_14);

        JButton buttonBatSARSCOV1 = new JButton("col");
        buttonBatSARSCOV1.setFocusable(false);
        buttonBatSARSCOV1.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                SwingUtilities.invokeLater(() -> {
                    Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor",
                            buttonBatCovRaTG13.getBackground());
                    if (color != null) {
                        // buttonBatSARSCOV1.setBackground(color);
                        buttonBatSARSCOV1.setIcon(new ColorIcon(color));
                        setColorByName(batSARSCoV1, controller.getDataModel().getSimPlotData(), color);
                        controller.refreshViewGenomeBrowser();
                        controller.getDrawProperties().setReCalculator(true);
                    }
                });
            }
        });
        buttonBatSARSCOV1.setFont(globalFont);
        GridBagConstraints gbc_buttonBatSARSCOV1 = new GridBagConstraints();
        gbc_buttonBatSARSCOV1.gridwidth = 2;
        gbc_buttonBatSARSCOV1.anchor = GridBagConstraints.EAST;
        gbc_buttonBatSARSCOV1.insets = new Insets(0, 0, 5, 5);
        gbc_buttonBatSARSCOV1.gridx = 4;
        gbc_buttonBatSARSCOV1.gridy = 11;
        add(buttonBatSARSCOV1, gbc_buttonBatSARSCOV1);
        // buttonBatSARSCOV1.setBackground(getColorByName(batSARSCoV1,
        // comparedSequenceResults));
        buttonBatSARSCOV1.setIcon(new ColorIcon(getColorByName(batSARSCoV1, comparedSequenceResults)));

        JLabel lblNewLabel_15 = new JLabel("Bat-SARS-Cov2");
        lblNewLabel_15.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_15 = new GridBagConstraints();
        gbc_lblNewLabel_15.gridwidth = 3;
        gbc_lblNewLabel_15.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_15.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_15.gridx = 0;
        gbc_lblNewLabel_15.gridy = 12;
        add(lblNewLabel_15, gbc_lblNewLabel_15);

        JButton buttonBatSARSCOV2 = new JButton("col");
        buttonBatSARSCOV2.setFocusable(false);
        buttonBatSARSCOV2.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                SwingUtilities.invokeLater(() -> {
                    Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor",
                            buttonBatCovRaTG13.getBackground());
                    if (color != null) {
                        // buttonBatSARSCOV2.setBackground(color);
                        buttonBatSARSCOV2.setIcon(new ColorIcon(color));

                        setColorByName(batSARSCoV2, controller.getDataModel().getSimPlotData(), color);
                        controller.refreshViewGenomeBrowser();
                        controller.getDrawProperties().setReCalculator(true);
                    }
                });
            }
        });
        buttonBatSARSCOV2.setFont(globalFont);
        GridBagConstraints gbc_buttonBatSARSCOV2 = new GridBagConstraints();
        gbc_buttonBatSARSCOV2.gridwidth = 2;
        gbc_buttonBatSARSCOV2.anchor = GridBagConstraints.EAST;
        gbc_buttonBatSARSCOV2.insets = new Insets(0, 0, 5, 5);
        gbc_buttonBatSARSCOV2.gridx = 4;
        gbc_buttonBatSARSCOV2.gridy = 12;
        add(buttonBatSARSCOV2, gbc_buttonBatSARSCOV2);
        // buttonBatSARSCOV2.setBackground(getColorByName(batSARSCoV2,
        // comparedSequenceResults));
        buttonBatSARSCOV2.setIcon(new ColorIcon(getColorByName(batSARSCoV2, comparedSequenceResults)));

        JLabel lblWindow = new JLabel("");
        lblWindow.setFont(globalFont);
        GridBagConstraints gbc_lblWindow = new GridBagConstraints();
        gbc_lblWindow.gridwidth = 3;
        gbc_lblWindow.anchor = GridBagConstraints.WEST;
        gbc_lblWindow.insets = new Insets(0, 0, 5, 5);
        gbc_lblWindow.gridx = 0;
        gbc_lblWindow.gridy = 13;
        add(lblWindow, gbc_lblWindow);

        JLabel lblNewLabel_3 = new JLabel(" Window Step");
        lblNewLabel_3.setFont(globalFont);
        GridBagConstraints gbc_lblNewLabel_3 = new GridBagConstraints();
        gbc_lblNewLabel_3.gridwidth = 2;
        gbc_lblNewLabel_3.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_3.gridx = 0;
        gbc_lblNewLabel_3.gridy = 14;
        add(lblNewLabel_3, gbc_lblNewLabel_3);

        spinnerWindowStep = new JSpinner();
        spinnerWindowStep.setModel(new SpinnerNumberModel(50, 1, 1000, 1));
        spinnerWindowStep.setFont(globalFont);
        GridBagConstraints gbc_spinnerWindowSize = new GridBagConstraints();
        gbc_spinnerWindowSize.fill = GridBagConstraints.HORIZONTAL;
        gbc_spinnerWindowSize.gridwidth = 2;
        gbc_spinnerWindowSize.anchor = GridBagConstraints.WEST;
        gbc_spinnerWindowSize.insets = new Insets(0, 0, 5, 5);
        gbc_spinnerWindowSize.gridx = 4;
        gbc_spinnerWindowSize.gridy = 14;
        add(spinnerWindowStep, gbc_spinnerWindowSize);

        spinnerWindowStep.addChangeListener(e -> {

            reCalculateSimplotDataAndRefresh();
        });

        JLabel lblStep = new JLabel("Window Size");
        lblStep.setFont(globalFont);
        GridBagConstraints gbc_lblStep = new GridBagConstraints();
        gbc_lblStep.gridwidth = 2;
        gbc_lblStep.insets = new Insets(0, 0, 5, 5);
        gbc_lblStep.gridx = 0;
        gbc_lblStep.gridy = 15;
        add(lblStep, gbc_lblStep);

        spinnerWindowSize = new JSpinner();
        spinnerWindowSize.setModel(new SpinnerNumberModel(200, 1, 10000, 1));
        spinnerWindowSize.setFont(globalFont);
        GridBagConstraints gbc_spinnerWindowStep = new GridBagConstraints();
        gbc_spinnerWindowStep.fill = GridBagConstraints.HORIZONTAL;
        gbc_spinnerWindowStep.gridwidth = 2;
        gbc_spinnerWindowStep.insets = new Insets(0, 0, 5, 5);
        gbc_spinnerWindowStep.gridx = 4;
        gbc_spinnerWindowStep.gridy = 15;
        add(spinnerWindowSize, gbc_spinnerWindowStep);

        spinnerWindowSize.addChangeListener(e -> {

            reCalculateSimplotDataAndRefresh();
        });

        JSeparator separator_4 = new JSeparator();
        GridBagConstraints gbc_separator_4 = new GridBagConstraints();
        gbc_separator_4.fill = GridBagConstraints.HORIZONTAL;
        gbc_separator_4.gridwidth = 6;
        gbc_separator_4.insets = new Insets(0, 0, 5, 0);
        gbc_separator_4.gridx = 0;
        gbc_separator_4.gridy = 16;
        add(separator_4, gbc_separator_4);

        JLabel lblNewLabel_1 = new JLabel("Alignment view");
        lblNewLabel_1.setFont(titleFont);
        GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
        gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
        gbc_lblNewLabel_1.anchor = GridBagConstraints.WEST;
        gbc_lblNewLabel_1.gridwidth = 3;
        gbc_lblNewLabel_1.gridx = 0;
        gbc_lblNewLabel_1.gridy = 17;
        add(lblNewLabel_1, gbc_lblNewLabel_1);

        rdbtnNeclotide = new JRadioButton("Necleotide");
        rdbtnNeclotide.setFont(globalFont);
        GridBagConstraints gbc_rdbtnNeclotide = new GridBagConstraints();
        gbc_rdbtnNeclotide.gridwidth = 2;
        gbc_rdbtnNeclotide.anchor = GridBagConstraints.WEST;
        gbc_rdbtnNeclotide.insets = new Insets(0, 0, 5, 5);
        gbc_rdbtnNeclotide.gridx = 0;
        gbc_rdbtnNeclotide.gridy = 18;
        add(rdbtnNeclotide, gbc_rdbtnNeclotide);
        rdbtnNeclotide.setFocusPainted(false);
        buttonGroup.add(rdbtnNeclotide);
        rdbtnNeclotide.setSelected(true);
        rdbtnNeclotide.addItemListener(e -> {
            controller.getDrawProperties().setReCalculator(true);
            controller.refreshViewGenomeBrowser();
        });

        rdbtnProtein = new JRadioButton("Amino acid");
        rdbtnProtein.setFont(globalFont);
        GridBagConstraints gbc_rdbtnProtein = new GridBagConstraints();
        gbc_rdbtnProtein.insets = new Insets(0, 0, 0, 5);
        gbc_rdbtnProtein.gridwidth = 2;
        gbc_rdbtnProtein.anchor = GridBagConstraints.WEST;
        gbc_rdbtnProtein.gridx = 0;
        gbc_rdbtnProtein.gridy = 19;
        add(rdbtnProtein, gbc_rdbtnProtein);
        rdbtnProtein.setFocusPainted(false);
        buttonGroup.add(rdbtnProtein);
        rdbtnProtein.addItemListener(e -> {
            controller.getDrawProperties().setReCalculator(true);
            controller.refreshViewGenomeBrowser();
        });

        spinnerStartPosition.addChangeListener(e -> {
            Integer startValue = (Integer) spinnerStartPosition.getValue();
            Integer endValue = (Integer) spinnerEndPosition.getValue();

            if (startValue > endValue) {
                SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(),"Input error", "The start location should less than end location !");
                spinnerStartPosition.setValue(drawProperties.getDrawStart());
                return;
            }
            drawProperties.setDrawStart(startValue);
            controller.refreshViewGenomeBrowser();
        });

        spinnerEndPosition.addChangeListener(e -> {
            Integer startValue = (Integer) spinnerStartPosition.getValue();
            Integer endValue = (Integer) spinnerEndPosition.getValue()+1;
            if (startValue >= endValue) {
                SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(),"Input error", "The start location should less than end location !");
                spinnerEndPosition.setValue(drawProperties.getDrawEnd()-1);
                return;
            }

            drawProperties.setDrawEnd(endValue);
            controller.refreshViewGenomeBrowser();
        });
    }

    private void reCalculateSimplotDataAndRefresh() {
        Integer size = (Integer) spinnerWindowSize.getValue();
        Integer step = (Integer) spinnerWindowStep.getValue();

        Ncov2019GenomeDataModel dataModel = controller.getDataModel();
        GetSequence sequence = dataModel.getSequence();
        dataModel.setSimPlotData(TreePropertyCalculator.getSimplotData(sequence, step, size));

        controller.refreshViewGenomeBrowser();
        controller.getDrawProperties().setReCalculator(true);

    }

    private Color getColorByName(String name, List<ComparedSequenceResult> comparedSequenceResults) {
        for (ComparedSequenceResult comparedSequenceResult : comparedSequenceResults) {
            if (comparedSequenceResult.getName().startsWith(name)) {

                return comparedSequenceResult.getColor();
            }
        }
        return Color.black;
    }

    private void setColorByName(String name, SimPlotData simPlotData, Color color) {
        List<ComparedSequenceResult> comparedSequenceResults = simPlotData.getComparedSequenceResults();
        for (ComparedSequenceResult comparedSequenceResult : comparedSequenceResults) {
            if (comparedSequenceResult.getName().startsWith(name)) {
                comparedSequenceResult.setColor(color);
            }
        }
    }

    public void reSetValue() {
        Ncov2019GenomeDrawProperties drawProperties = controller.getDrawProperties();
        int drawEnd = drawProperties.getDrawEnd() - 1;
        int drawStart = drawProperties.getDrawStart();
        Integer endValue = (Integer) spinnerEndPosition.getValue();
        if (drawStart > endValue) {
            spinnerEndPosition.setValue(drawEnd);
            spinnerStartPosition.setValue(drawStart);
        } else {
            spinnerStartPosition.setValue(drawStart);
            spinnerEndPosition.setValue(drawEnd);
        }

    }

    public JRadioButton getRdbtnNeclotide() {
        return rdbtnNeclotide;
    }

    public JRadioButton getRdbtnProtein() {
        return rdbtnProtein;
    }
}
