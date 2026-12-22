package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.mutable.MutableInt;

import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.valuable.CGBNodeUtil;

public class LeftSelectionPanel extends JPanel {
	protected JTextField textField4highlight;

	protected String promoteText = "CGB35.120";

	SarsCov2ViewerController controller;

	/**
	 * Create the panel.
	 * 
	 * @param controller
	 */
	public LeftSelectionPanel(SarsCov2ViewerController controller) {
		this.controller = controller;
		setBorder(new EmptyBorder(15, 15, 15, 15));
		setLayout(new BorderLayout(0, 0));

		Font defaultFont = SarsCov2ViewerController.getGlobalFont();

		JPanel panel = new JPanel();
		add(panel, BorderLayout.CENTER);
		GridBagLayout gbl_panel = new GridBagLayout();
		gbl_panel.columnWidths = new int[] { 130, 0, 0 };
		gbl_panel.rowHeights = new int[] { 0, 0, 0 };
		gbl_panel.columnWeights = new double[] { 1.0, 0.0, Double.MIN_VALUE };
		gbl_panel.rowWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
		panel.setLayout(gbl_panel);

		JLabel lblNewLabel_1 = new JLabel("CGB ID");
		lblNewLabel_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblNewLabel_1.setFont(defaultFont.deriveFont(Font.BOLD));
		GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
		gbc_lblNewLabel_1.anchor = GridBagConstraints.WEST;
		gbc_lblNewLabel_1.insets = new Insets(0, 5, 5, 5);
		gbc_lblNewLabel_1.gridx = 0;
		gbc_lblNewLabel_1.gridy = 0;
		panel.add(lblNewLabel_1, gbc_lblNewLabel_1);

		JButton btnNewButton_1 = new JButton("Highlight");
		btnNewButton_1.setToolTipText("Highlight nodes with same mutation states as the input node.");
		btnNewButton_1.setFont(defaultFont);
		btnNewButton_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingUtilities.invokeLater(() -> {
					actions4highlightNonMutatedNodesButton(controller);
				});

			}
		});

		JButton clearButton = new JButton("Clear");
		clearButton.setFont(defaultFont);
		GridBagConstraints gbc_clearButton = new GridBagConstraints();
		gbc_clearButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_clearButton.insets = new Insets(0, 0, 5, 0);
		gbc_clearButton.gridx = 1;
		gbc_clearButton.gridy = 0;
		panel.add(clearButton, gbc_clearButton);
		clearButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				actions4ClearNonMutatedPathButton(controller);
			}
		});

		textField4highlight = new JTextField();
		GridBagConstraints gbc_textField4highlight = new GridBagConstraints();
		gbc_textField4highlight.insets = new Insets(0, 0, 0, 5);
		gbc_textField4highlight.fill = GridBagConstraints.HORIZONTAL;
		gbc_textField4highlight.gridx = 0;
		gbc_textField4highlight.gridy = 1;
		panel.add(textField4highlight, gbc_textField4highlight);
		textField4highlight.setColumns(10);
		GridBagConstraints gbc_btnNewButton_1 = new GridBagConstraints();
		gbc_btnNewButton_1.gridx = 1;
		gbc_btnNewButton_1.gridy = 1;
		panel.add(btnNewButton_1, gbc_btnNewButton_1);

		textField4highlight.setText(promoteText);
		textField4highlight.setForeground(Color.lightGray);

		textField4highlight.setToolTipText("Please input the CGB ID of the first node of the path.");

		textField4highlight.addFocusListener(new FocusListener() {

			@Override
			public void focusGained(FocusEvent e) {
				textField4highlight.setForeground(Color.black);
			}

			@Override
			public void focusLost(FocusEvent e) {

			}

		});

	}

	void actions4highlightNodes(SarsCov2ViewerController controller) {
		GraphicsNode root = controller.getTreeLayoutProperties().getRoot();

		JFileChooser fileChooser = new JFileChooser();
		int result = fileChooser.showOpenDialog(null);

		if (result == JFileChooser.APPROVE_OPTION) {

			EvolNodeUtil.initializeSize(root);
			// 如果点击了"确定", 则获取选择的文件路径
			File file = fileChooser.getSelectedFile();
			Set<String> nodeOfInterest = new HashSet<>();
			try {
				List<String> readLines = FileUtils.readLines(file);
				for (String string : readLines) {
					if (string.startsWith("#")) {
						continue;
					}
					String[] split = string.split("\\s");
					String cgbid = split[1];
					nodeOfInterest.add(cgbid);
				}

			} catch (IOException e) {
				e.printStackTrace();
			}

			MutableInt mutableInt = new MutableInt();
			EvolNodeUtil.iterateByLevelTraverse(root, node -> {

				if (nodeOfInterest.contains(node.getCGBID())) {
					mutableInt.increment();
					System.out.println(mutableInt.getValue() + "\t" + node.getCGBID() + "\t" + node.getSize());
					node.getDrawUnit().setNodeSelected(true);
//					node.getDrawUnit().setLineColor(Color.blue);
					nodeOfInterest.remove(node.getCGBID());
				} else if (nodeOfInterest.contains(node.getAccessionNumber())) {
					mutableInt.increment();
					System.out.println(mutableInt.getValue() + "\t" + node.getCGBID() + "\t" + node.getSize());
					node.getDrawUnit().setNodeSelected(true);
//					node.getDrawUnit().setLineColor(Color.blue);
					nodeOfInterest.remove(node.getAccessionNumber());
				}
			});
			controller.refreshPhylogeneticTree();

			if (nodeOfInterest.size() < 200) {
				System.out.println("retained: ".concat(String.valueOf(nodeOfInterest.size())));
				System.out.println(nodeOfInterest.toString());
			}
		}
	}

	protected void actions4highlightNonMutatedNodesButton(SarsCov2ViewerController controller) {
		delegateTheAction2threadPool(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			GraphicsNode root = controller.getTreeLayoutProperties().getRoot();
			String trim = textField4highlight.getText().trim();

			boolean isSearched = false;
			String[] split = trim.split(";");
			for (String string : split) {
				boolean hilighOnePath = hilighOnePath(root, string);

				if (hilighOnePath) {
					isSearched = true;
				}
			}

			if (isSearched) {
				controller.refreshPhylogeneticTree();
			} else {
				String ss = "Sorry, can not found any nodes with " + trim + ".";
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Node not found", ss);
			}
			SarsCov2MainFrame.getInstance().glassPaneStop();
		});

	}

	protected void actions4ClearNonMutatedPathButton(SarsCov2ViewerController controller) {
		delegateTheAction2threadPool(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			controller.clearSearchedNode();
			controller.recoverAllGraphicsEffects();
			SarsCov2ViewerController.isSelectedFilter = false;
			SarsCov2MainFrame.getInstance().glassPaneStop();
		});

	}

	public boolean hilighOnePath(GraphicsNode root, String trim) {
		Optional<Node4BasicNCov19> pickOneNode = CGBNodeUtil.pickOneNodeAccording2AccOrCGB(root, trim);
		if (pickOneNode.isPresent()) {
			GraphicsNode target = (GraphicsNode) pickOneNode.get();
			target.getDrawUnit().setNodeSelected(true);
			target.getDrawUnit().setLineColor(Color.blue);

			int childCount = target.getChildCount();
			for (int i = 0; i < childCount; i++) {
				GraphicsNode child = EvolNodeUtil.getChildrenAt(target, i);
				recursiveToHighlight(child);
			}
		}

		return pickOneNode.isPresent();
	}

	private void recursiveToHighlight(GraphicsNode node) {
		boolean empty = node.getMutations().isEmpty();
		if (empty) {
			node.getDrawUnit().setNodeSelected(true);
			node.getDrawUnit().setLineColor(Color.blue);
//			node.getDrawUnit().setLineColor(new Color(149,2,1));

//			if (node.getChildCount() == 0) {
//				System.out.println( node.getAccessionNumber() + "\t" + node.getProvince());
//			}
		}

		int childCount = node.getChildCount();

		if (empty && childCount > 0) {
			for (int i = 0; i < childCount; i++) {
				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
				recursiveToHighlight(child);
			}
		}
	}

	protected void delegateTheAction2threadPool(Runnable run) {
		controller.getNewFixedThreadPool().execute(() -> {
			run.run();
		});
	}
}
