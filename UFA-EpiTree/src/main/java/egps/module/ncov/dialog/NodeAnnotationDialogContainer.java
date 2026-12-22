package egps.module.ncov.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 *
 * Copyright (c) 2019 Chinese Academy of Sciences. All rights reserved.
 *
 * @ClassName NodeAnnotationDialog.java
 *
 * @Package egps.module.phylogenetictree.util
 *
 * @author mhl
 * 
 * @version V1.0
 * 
 * @Date Created on: 2019-04-25 11:29
 * 
 */
public class NodeAnnotationDialogContainer extends JDialog {

	private static final long serialVersionUID = -8208821326033273500L;

	private JSplitPane splitPane;
	private JPanel jContentPane = null;
	private JPanel southJPanel = null;
	private JTree jTree;
	private JScrollPane rightView;

	private DefaultMutableTreeNode treeRoot;

	private Font defaultFont = SarsCov2ViewerController.getGlobalFont();

	private SarsCov2ViewerController controller;
	private PhylogeneticTreePanel phylogeneticTreePanel;
	private GraphicsNode curreNode;

	AnnotationsProperties currentAnnotationsProperties = new AnnotationsProperties();

	private GraphicsNode virtureRoot;

	public NodeAnnotationDialogContainer(SarsCov2ViewerController controller, GraphicsNode curreNode) {
		super(SarsCov2MainFrame.getInstance(), "Internal node Annotation", true);
		this.controller = controller;
		setSize(900, 450);
		setLocationRelativeTo(SarsCov2MainFrame.getInstance());
		this.curreNode = curreNode;
		setContentPane(getJContentPane());
		
		addWindowListener(new WindowAdapter() {
			
			@Override
			public void windowClosing(WindowEvent e) {
				actionsForExitWinodow();
			}
		});

	}

	private JPanel getJContentPane() {
		if (jContentPane == null) {
			jContentPane = new JPanel();
			jContentPane.setLayout(new BorderLayout());
			jContentPane.add(getCenterJPanel(), BorderLayout.CENTER);
			jContentPane.add(getSouthJPanel(), BorderLayout.SOUTH);

		}
		return jContentPane;
	}

	private JSplitPane getCenterJPanel() {
		if (splitPane == null) {
			splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
			splitPane.setOneTouchExpandable(false);
			splitPane.setDividerSize(7);
			splitPane.setDividerLocation(250);

			treeRoot = new DefaultMutableTreeNode("");

			jTree = new JTree(treeRoot);
			jTree.setCellRenderer(new PreferenceTree());
			JScrollPane leftView = new JScrollPane(jTree);

			leftView.setBorder(BorderFactory.createLineBorder(Color.lightGray));

			DialogSidewardAnnotation peripheryAnnotation = new DialogSidewardAnnotation(this,
					"Sideward clade annotation", controller);
			treeRoot.add(peripheryAnnotation);

			DialogInternalNodeInsituAnnotation internalNodeAnnotation = new DialogInternalNodeInsituAnnotation(this,
					"Internal node in-situ annotation", controller);
			treeRoot.add(internalNodeAnnotation);

			DialogInternalNode2LeafAnnotation internalNode2leafAnnotation = new DialogInternalNode2LeafAnnotation(this,
					"Internal node to leaf annotation", controller);
			treeRoot.add(internalNode2leafAnnotation);

            DialogLeafNameAnnotation leafNameAnnotation = new DialogLeafNameAnnotation(this, "Leaf name annotation",
                    controller);
            treeRoot.add(leafNameAnnotation);

            jTree.expandRow(0);
            jTree.setSelectionRow(1);
            jTree.setRootVisible(false);
            jTree.setFont(defaultFont);
            jTree.setRowHeight(20);
            //jTree.setBackground(new Color(240, 240, 240));

            rightView = new JScrollPane();
            rightView.setViewportView(peripheryAnnotation.getViewJPanel());
            rightView.setBorder(BorderFactory.createLineBorder(Color.lightGray));

            splitPane.add(leftView);

            splitPane.add(rightView);

            valueChangedJtree();

		}

		JSplitPane jSplitPane = new JSplitPane();
		jSplitPane.setOneTouchExpandable(false);
		jSplitPane.setDividerLocation(500);

		jSplitPane.setLeftComponent(splitPane);

		phylogeneticTreePanel = new PhylogeneticTreePanel(controller, getAVirtureRoot(),null,null);
		phylogeneticTreePanel.setMainAnnotationsProperties(currentAnnotationsProperties);
		
		TitledBorder border = new TitledBorder(null, "Preview", TitledBorder.DEFAULT_JUSTIFICATION,
				TitledBorder.DEFAULT_POSITION, null, null);
		border.setTitleFont(SarsCov2ViewerController.getTitleFont());
		phylogeneticTreePanel.setBorder(border);
		
		jSplitPane.setRightComponent(phylogeneticTreePanel);

		SwingUtilities.invokeLater(() -> {
			
			AbstarctShowAnnotationDialog node = (AbstarctShowAnnotationDialog) jTree.getLastSelectedPathComponent();
			node.configurateAnnotationProperty2preview();
			phylogeneticTreePanel.setWidthAndHeight(400, 400);
			phylogeneticTreePanel.updateViewAccording2TreeLayoutForAnnotaionDialog();
		
		});

		return jSplitPane;
	}

	public GraphicsNode getAVirtureRoot() {
		if (virtureRoot == null) {

			virtureRoot = new GraphicsNode("Root");
			
			virtureRoot.setLocalDate( LocalDate.of(2019, 11, 20) );
			GraphicsNode leaf1 = new GraphicsNode("This is leaf1");
			leaf1.setLocalDate(LocalDate.of(2020, 1, 28));
			GraphicsNode leaf2 = new GraphicsNode("This is leaf2");
			leaf2.setLocalDate(LocalDate.of(2020, 1, 28));
			GraphicsNode leaf3 = new GraphicsNode("This is leaf3");
			leaf3.setLocalDate(LocalDate.of(2020, 1, 28));
			GraphicsNode leaf4 = new GraphicsNode("This is leaf4");
			leaf4.setLocalDate(LocalDate.of(2020, 1, 28));
			GraphicsNode iNode1 = new GraphicsNode("This is iNode1");
			iNode1.setLocalDate(LocalDate.of(2020, 1, 1));
			GraphicsNode iNode2 = new GraphicsNode("This is iNode2");
			iNode1.setLocalDate(LocalDate.of(2020, 1, 1));
			
			iNode1.addChild(leaf1);
			iNode1.addChild(leaf2);
			iNode2.addChild(leaf3);
			iNode2.addChild(leaf4);
			virtureRoot.addChild(iNode1);
			virtureRoot.addChild(iNode2);

		}

		return virtureRoot;
	}

	private void valueChangedJtree() {
		jTree.addTreeSelectionListener(new TreeSelectionListener() {

			@Override
			public void valueChanged(TreeSelectionEvent e) {
				switchingOptions(jTree);
			}

			private void switchingOptions(JTree jTree) {
				AbstarctShowAnnotationDialog node = (AbstarctShowAnnotationDialog) jTree.getLastSelectedPathComponent();

				if (node == null) {
					return;
				}
				rightView.setViewportView(node.getViewJPanel());
				node.configurateAnnotationProperty2preview();
				phylogeneticTreePanel.updatePhylogeneticTreePanel();
			}
		});
	}

	private JPanel getSouthJPanel() {
		if (southJPanel == null) {
			southJPanel = new JPanel();
			southJPanel.setLayout(new FlowLayout(FlowLayout.RIGHT));
			JButton applyAnnotation = new JButton("OK");
			JButton cancelAnnotation = new JButton("Cancel");

			applyAnnotation.addActionListener(e -> {
				AbstarctShowAnnotationDialog node = (AbstarctShowAnnotationDialog) jTree.getLastSelectedPathComponent();
				if (node == null) {
					return;
				}
				
				PhylogeneticTreePanel selectedPhylogeneticTreePanel = controller.getSelectedPhylogeneticTreePanel();
				AnnotationsProperties mainAnnotationsProperties = selectedPhylogeneticTreePanel.getMainAnnotationsProperties();
				mainAnnotationsProperties.addAnnotationProperties(currentAnnotationsProperties,curreNode);
				controller.getSelectedPhylogeneticTreePanel().setIsShowAnnotation(true);
				controller.reCalculateTreeLayoutAndRefreshViewPort();
				dispose();
			});

			cancelAnnotation.addActionListener(e -> {
				actionsForExitWinodow();
			});

			applyAnnotation.setFont(defaultFont);
			cancelAnnotation.setFont(defaultFont);
			southJPanel.add(applyAnnotation);
			southJPanel.add(cancelAnnotation);
		}

		return southJPanel;
	}

	private void actionsForExitWinodow() {
		splitPane = null;
		jContentPane = null;
		southJPanel = null;
		jTree = null;
		rightView = null;
		treeRoot = null;
		defaultFont = null;
		phylogeneticTreePanel = null;
		curreNode = null;
		currentAnnotationsProperties = null;
		virtureRoot = null;
		controller.getSelectedPhylogeneticTreePanel().setIsShowAnnotation(true);
		controller.reCalculateTreeLayoutAndRefreshViewPort();
		dispose();
	}

	public GraphicsNode getCurreNode() {
		return curreNode;
	}

	public AnnotationsProperties getCurrentAnnotationsProperties() {
		return currentAnnotationsProperties;
	}
	
	public void updatePhylogeneticTreePanel() {
		phylogeneticTreePanel.updatePhylogeneticTreePanel();
	}

}
