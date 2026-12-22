package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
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

import com.jidesoft.swing.JideTabbedPane;

import egps.common.gui.dialog.EGPSFileChooser;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.gui.debug.ExpAnalysis2;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.valuable.CGBNodeUtil;

public class LeftDebugPanel extends JPanel {
	private JTextField textField;
	private JTextField textField4highlight;
	private JTextField textField4CS;

	private Logger log = Logger.getLogger(this.getClass().getName());

	/**
	 * Create the panel.
	 * 
	 * @param controller
	 */
	public LeftDebugPanel(SarsCov2ViewerController controller) {
		setBorder(new EmptyBorder(15, 15, 15, 15));
		setLayout(new BorderLayout(0, 0));

		JLabel lbl_debugPanelTitle = new JLabel("Adjust collpase flag");
		lbl_debugPanelTitle.setHorizontalAlignment(SwingConstants.CENTER);
		add(lbl_debugPanelTitle, BorderLayout.NORTH);

		JPanel panel = new JPanel();
		add(panel, BorderLayout.CENTER);
		GridBagLayout gbl_panel = new GridBagLayout();
		gbl_panel.columnWidths = new int[] { 0, 0, 0 };
		gbl_panel.rowHeights = new int[] { 0, 0, 0, 0, 0, 0, 0, 0, 0 };
		gbl_panel.columnWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
		gbl_panel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		panel.setLayout(gbl_panel);

		JLabel lblNExportData = new JLabel("Export data");
		GridBagConstraints gbc_lblNExportData = new GridBagConstraints();
		gbc_lblNExportData.insets = new Insets(0, 0, 5, 5);
		gbc_lblNExportData.gridx = 0;
		gbc_lblNExportData.gridy = 0;
		panel.add(lblNExportData, gbc_lblNExportData);

		JButton btnExport = new JButton("Export");
		btnExport.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				actions4exportButton(controller);
			}
		});
		GridBagConstraints gbc_btnExport = new GridBagConstraints();
		gbc_btnExport.insets = new Insets(0, 0, 5, 0);
		gbc_btnExport.gridx = 1;
		gbc_btnExport.gridy = 0;
		panel.add(btnExport, gbc_btnExport);

		JLabel lblFlagColor = new JLabel("exportSeqAlignment");
		GridBagConstraints gbc_lblFlagColor = new GridBagConstraints();
		gbc_lblFlagColor.insets = new Insets(0, 0, 5, 5);
		gbc_lblFlagColor.gridx = 0;
		gbc_lblFlagColor.gridy = 1;
		panel.add(lblFlagColor, gbc_lblFlagColor);

		JButton btnExportSeqAlignment = new JButton("Export");
		GridBagConstraints gbc_btnColor = new GridBagConstraints();
		gbc_btnColor.insets = new Insets(0, 0, 5, 0);
		gbc_btnColor.gridx = 1;
		gbc_btnColor.gridy = 1;
		panel.add(btnExportSeqAlignment, gbc_btnColor);

		JLabel lblNewLabel = new JLabel("oneClickSelectionCoeficient");
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel.gridx = 0;
		gbc_lblNewLabel.gridy = 2;
		panel.add(lblNewLabel, gbc_lblNewLabel);

		JButton btnNewButton = new JButton("Go2Freq");
		GridBagConstraints gbc_btnNewButton = new GridBagConstraints();
		gbc_btnNewButton.insets = new Insets(0, 0, 5, 0);
		gbc_btnNewButton.gridx = 1;
		gbc_btnNewButton.gridy = 2;
		panel.add(btnNewButton, gbc_btnNewButton);

		JLabel lblTemporaryOperation = new JLabel("Temporary operation");
		GridBagConstraints gbc_lblTemporaryOperation = new GridBagConstraints();
		gbc_lblTemporaryOperation.insets = new Insets(0, 0, 5, 5);
		gbc_lblTemporaryOperation.gridx = 0;
		gbc_lblTemporaryOperation.gridy = 3;
		panel.add(lblTemporaryOperation, gbc_lblTemporaryOperation);

		JButton btnClickMe = new JButton("ClickMe");
		GridBagConstraints gbc_btnClickMe = new GridBagConstraints();
		gbc_btnClickMe.insets = new Insets(0, 0, 5, 0);
		gbc_btnClickMe.gridx = 1;
		gbc_btnClickMe.gridy = 3;
		panel.add(btnClickMe, gbc_btnClickMe);

		JLabel lblNewLabel_1 = new JLabel("Highlight non-mutated path");
		GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
		gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel_1.gridx = 0;
		gbc_lblNewLabel_1.gridy = 5;
		panel.add(lblNewLabel_1, gbc_lblNewLabel_1);

		JButton btnNewButton_1 = new JButton("Highlight");
		btnNewButton_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingUtilities.invokeLater(() -> {
					actions4highlightNonMutatedNodesButton(controller);
				});

			}
		});

		textField4highlight = new JTextField("CGB");
		GridBagConstraints gbc_textField4highlight = new GridBagConstraints();
		gbc_textField4highlight.insets = new Insets(0, 0, 5, 5);
		gbc_textField4highlight.fill = GridBagConstraints.HORIZONTAL;
		gbc_textField4highlight.gridx = 0;
		gbc_textField4highlight.gridy = 6;
		panel.add(textField4highlight, gbc_textField4highlight);
		textField4highlight.setColumns(10);
		GridBagConstraints gbc_btnNewButton_1 = new GridBagConstraints();
		gbc_btnNewButton_1.insets = new Insets(0, 0, 5, 0);
		gbc_btnNewButton_1.gridx = 1;
		gbc_btnNewButton_1.gridy = 6;
		panel.add(btnNewButton_1, gbc_btnNewButton_1);

		JButton btn_highlightNodes = new JButton("Highlight nodes according to text");
		GridBagConstraints gbc_btn_highlightNodes = new GridBagConstraints();
		gbc_btn_highlightNodes.anchor = GridBagConstraints.EAST;
		gbc_btn_highlightNodes.gridwidth = 2;
		gbc_btn_highlightNodes.insets = new Insets(0, 0, 0, 5);
		gbc_btn_highlightNodes.gridx = 0;
		gbc_btn_highlightNodes.gridy = 7;
		panel.add(btn_highlightNodes, gbc_btn_highlightNodes);

		btn_highlightNodes.addActionListener(e -> {
			actions4highlightNodes(controller);
//			actions4highlightLeavesUseExportLeafInfor(controller);
		});

		btnClickMe.addActionListener(e -> {
			try {
				actions4clickMe(controller);
			} catch (IOException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}

		});

		btnExportSeqAlignment.addActionListener(e -> {

			actions4exportSequenceAlignment(controller);

		});

		btnNewButton.addActionListener(e -> {
			actions4go2frequency(controller);
		});

		// ===C/S 抽样测试===
		textField4CS = new JTextField("/CGB1.3/5000");
		GridBagConstraints gbc_textField4CS = new GridBagConstraints();
		gbc_textField4CS.insets = new Insets(0, 0, 5, 5);
		gbc_textField4CS.fill = GridBagConstraints.HORIZONTAL;
		gbc_textField4CS.gridx = 0;
		gbc_textField4CS.gridy = 8;
		panel.add(textField4CS, gbc_textField4CS);

		JButton btn_act4CS = new JButton("CS sample test");
		GridBagConstraints gbc_btn_act4CS = new GridBagConstraints();
		gbc_btn_act4CS.anchor = GridBagConstraints.EAST;
		gbc_btn_act4CS.gridwidth = 2;
		gbc_btn_act4CS.insets = new Insets(0, 0, 0, 5);
		gbc_btn_act4CS.gridx = 1;
		gbc_btn_act4CS.gridy = 8;
		panel.add(btn_act4CS, gbc_btn_act4CS);

		btn_act4CS.addActionListener(e -> {
			
			System.out.println("start");
			actions4CSSampleTest(controller);
           System.out.println("end");
          
		});
	}

	void actions4CSSampleTest(SarsCov2ViewerController controller) {
		try {
//			TwoTuple<List<String>, List<String>> twoTuple = HttpClientDemo
//					.getZippedContentFromUrl("https://ngdc.cncb.ac.cn/cgbrest/tree" + textField4CS.getText());
//			System.out.println(textField4CS.getText());
//			NCov19Data<GraphicsNode> data;
//			data = IOEncapsulator.parseSarscovFromContent(twoTuple.first, twoTuple.second,
//					GraphicsNode.class);
//			
//			
//			GraphicsNode root=data.getRootNode();
//			GraphicsNode sarsMRCA = OutgroupOperator.removeOutgroupBranchIfNeeded(root);
//			controller.getMain().addPhylogeneticTreeTab(sarsMRCA);
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

	}

	void actions4highlightLeavesUseExportLeafInfor(SarsCov2ViewerController controller) {
		GraphicsNode root = controller.getTreeLayoutProperties().getRoot();

		JFileChooser fileChooser = new JFileChooser();
		int result = fileChooser.showOpenDialog(null);

		if (result == JFileChooser.APPROVE_OPTION) {

			// 如果点击了"确定", 则获取选择的文件路径
			File file = fileChooser.getSelectedFile();
			Set<String> nodeOfInterest = new HashSet<>();
			try {
				List<String> readLines = FileUtils.readLines(file);
				for (String string : readLines) {

					String[] split = string.split("\\t");
					String cgbid = split[2];
					nodeOfInterest.add(cgbid);
				}

			} catch (IOException e) {
				e.printStackTrace();
			}

			EvolNodeUtil.iterateByLevelTraverse(root, node -> {

				if (nodeOfInterest.contains(node.getCGBID())) {

					System.out.println(node.getCGBID());
					node.getDrawUnit().setNodeSelected(true);
//					node.getDrawUnit().setLineColor(Color.blue);
					nodeOfInterest.remove(node.getCGBID());
				} else if (nodeOfInterest.contains(node.getAccessionNumber())) {

					System.out.println(node.getCGBID());
					node.getDrawUnit().setNodeSelected(true);
//					node.getDrawUnit().setLineColor(Color.blue);
					nodeOfInterest.remove(node.getAccessionNumber());
				}
			});
			controller.refreshPhylogeneticTree();
		}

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
					String cgbid = split[0];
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

	void actions4highlightNonMutatedNodesButton(SarsCov2ViewerController controller) {
		GraphicsNode root = controller.getTreeLayoutProperties().getRoot();
		String trim = textField4highlight.getText().trim();

		String[] split = trim.split(";");
		for (String string : split) {
			hilighOnePath(root, string);
		}

		controller.refreshPhylogeneticTree();
	}

	public void hilighOnePath(GraphicsNode root, String trim) {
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
	}

	private void recursiveToHighlight(GraphicsNode node) {
		boolean empty = node.getMutations().isEmpty();
		if (empty) {
			node.getDrawUnit().setNodeSelected(true);
			node.getDrawUnit().setLineColor(Color.blue);
//			node.getDrawUnit().setLineColor(new Color(149,2,1));

			if (node.getChildCount() == 0) {
				System.out.println(node.getAccessionNumber() + "\t" + node.getProvince());
			}
		}

		int childCount = node.getChildCount();

		if (empty && childCount > 0) {
			for (int i = 0; i < childCount; i++) {
				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
				recursiveToHighlight(child);
			}
		}
	}

	void actions4exportButton(SarsCov2ViewerController controller) {
		EGPSFileChooser egpsFileChooser = new EGPSFileChooser(this.getClass());
		egpsFileChooser.setFileSelectionMode(EGPSFileChooser.DIRECTORIES_ONLY);

		int showOpenDialog = egpsFileChooser.showOpenDialog(SarsCov2MainFrame.getInstance());
		if (showOpenDialog == EGPSFileChooser.APPROVE_OPTION) {
			File selectedFile = egpsFileChooser.getSelectedFile();

			GraphicsNode originalRootNode = controller.getTreeLayoutProperties().getRoot();
			GraphicsNode nCovMRCA = OutgroupOperator.removeOutgroupBranchIfNeeded(originalRootNode);

			nCovMRCA.getParent().removeChild(nCovMRCA);
			GraphicsNode root = OutgroupOperator.addOutGroupBranch4sarsCovMRCA2getRoot4nwkString(nCovMRCA);

			new Thread(() -> {

				// 为了节省内存先删除了，如果有需要可以在debug模式启动
//				File inputInforFile = new File("totalDoc/currentDATA/lastInforFile/20210225/total-infor-sort.txt");
//				NCov19Data sarsCov2Data = controller.getSarsCov2Data();
//				sarsCov2Data.setRootNode(root);
//				File outMainFile = new File(selectedFile, "mianDataFile.txt");
//				File outAccFile = new File(selectedFile, "accessionNum.txt");
//				try {
//					IOEncapsulator.exportRootNode2standardV2(sarsCov2Data, outMainFile, outAccFile, inputInforFile);
//				} catch (IOException | ParseException e1) {
//					e1.printStackTrace();
//				}
//
//				System.out.println("Finished !");
//				BackMutRemover backMutRemover = new BackMutRemover();
//				BackMutRemover.toPartitionMultiSplit = false;
//				BackMutRemover.runCheckMutations = false;
//				backMutRemover.analysis(SubtreeReconstructor.graphicsNode2analysisNode(root), inputInforFile, selectedFile);
			}).start();
		}
	}

	void actions4exportSequenceAlignment(SarsCov2ViewerController controller) {
		controller.getNewFixedThreadPool().submit(() -> {
			try {

				List<GraphicsNode> selectedNodes = controller.getTreeLayoutProperties().getSelectedNodes();

				if (selectedNodes.isEmpty()) {
					System.err.println("No selected nodes");
					return;
				}
				Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
						.getNodeID2ListOfStateAfterMutations();

				List<GraphicsNode> leaves = EvolNodeUtil.getLeaves(selectedNodes.get(0));

				WholeGenomeRecover0304 recover = new WholeGenomeRecover0304();
				for (GraphicsNode graphicsNode : leaves) {
					List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations
							.get(graphicsNode.getCGBIDInstance());
					String alignedSeq = recover.finalStates2AlignedGenomeSequence(list);

					System.out.printf("The size is %d\n", alignedSeq.length());
				}

			} catch (Exception e) {
				e.printStackTrace();
			}
		});
	}

	/*
	 * private void debug4sampling(SarsCov2ViewerController controller) { long
	 * startTime = System.currentTimeMillis(); TreeDecoder4MinimalismNodes
	 * treeDecoderByBytes = new TreeDecoder4MinimalismNodes();
	 * 
	 * String input = null; // String input = "((A:7,B:8):5,(C:8,D:9):6):1"; //
	 * String input = "((7,8)3,(8,9)4)1"; input =
	 * "(1::2::::,(4::3::::,(3::4::::,((2::7::::,5::8::::):6:1:1,6::6::::):4:1:1):3:1:1):2:1:1):1:1:1";
	 * { // File mainDataFile = new File( //
	 * "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_4Apr.out/a5/all/mainDataFile_0426_4.txt"
	 * ); // File mainDataFile = new File( //
	 * "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_5May.out/a1/2/mainDataFile.sampled.v2.0.txt"
	 * ); // List<String> readLines = null; // try { // readLines =
	 * FileUtils.readLines(mainDataFile); // } catch (IOException e) { //
	 * e.printStackTrace(); // } // input = readLines.get(4); }
	 * 
	 * byte[] bytes = input.getBytes();
	 * 
	 * treeDecoderByBytes.setCompleteLine(bytes); CGB2ParsedResult ret =
	 * treeDecoderByBytes.produceMinimalismNode(); MinimalismNode root = ret.root;
	 * 
	 * TreeGenerater treeGenerater = new TreeGenerater(); GraphicsNode convertNode =
	 * treeGenerater.sampleTree(root, 4);
	 * 
	 * controller.getMain().addPhylogeneticTreeTab(convertNode); log.log(Level.INFO,
	 * "Take time of {0} ms.", (System.currentTimeMillis() - startTime)); }
	 * 
	 * private void debug4sampling2(SarsCov2ViewerController controller) { long
	 * startTime = System.currentTimeMillis(); TreeDecoder4MinimalismNodes
	 * treeDecoderByBytes = new TreeDecoder4MinimalismNodes();
	 * 
	 * String input = null; // String input = "((A:7,B:8):5,(C:8,D:9):6):1"; //
	 * String input = "((7,8)3,(8,9)4)1"; // input =
	 * "(1::2::::,(2::3::::,(3::4::::,((4::7::::,5::8::::):6:1:1,6::6::::):4:1:1):3:1:1):2:1:1):1:1:1";
	 * { File mainDataFile = new File(
	 * "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_4Apr.out/a5/all/mainDataFile_0426_4.txt"
	 * ); // File mainDataFile = new File( //
	 * "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_5May.out/a1/2/mainDataFile.sampled.v2.0.txt"
	 * ); List<String> readLines = null; try { readLines =
	 * FileUtils.readLines(mainDataFile); } catch (IOException e) {
	 * e.printStackTrace(); } input = readLines.get(4); }
	 * 
	 * byte[] bytes = input.getBytes();
	 * 
	 * treeDecoderByBytes.setCompleteLine(bytes); CGB2ParsedResult ret =
	 * treeDecoderByBytes.produceMinimalismNode(); MinimalismNode root = ret.root;
	 * 
	 * Dimension dim =
	 * controller.getGlobalPhylogeneticTreePanel().getTreePanelDimensize();
	 * 
	 * GraphicsNode convertNode = OperationUtil.sampleTree(root, dim);
	 * 
	 * log.log(Level.CONFIG, "Take time of {0} ms.", (System.currentTimeMillis() -
	 * startTime));
	 * 
	 * controller.getMain().addPhylogeneticTreeTab(convertNode);
	 * 
	 * }
	 */

	void actions4go2frequency(SarsCov2ViewerController controller) {
		new Thread(() -> {
			ExpAnalysis2 expAnalysis1 = new ExpAnalysis2(controller);
			JPanel chart = expAnalysis1.getChart();

			SwingUtilities.invokeLater(() -> {
				JideTabbedPane tabbedPhylogeneticTreePane = controller.getMain().getTabbedPhylogeneticTreePane();
				JPanel tab = new JPanel(new BorderLayout());
				tab.add(chart, BorderLayout.CENTER);
				tab.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
				tabbedPhylogeneticTreePane.addTab("Calculated selection efficients", tab);
				tabbedPhylogeneticTreePane.setSelectedComponent(tab);
			});
		}).start();
	}

	void actions4clickMe(SarsCov2ViewerController controller) throws IOException  {
		
		
//		Color color1 = new Color(192, 0, 0);
//		Color color2 = new Color(255, 0, 0);
//		Color color3 = new Color(255, 192, 0);
//		Color color4 = new Color(255, 255, 0);
//		Color color5 = new Color(146, 208, 80);
//		LinkedHashMap<String, Integer> datecha = new LinkedHashMap<String, Integer>();
//		File file = new File("C:\\Users\\evolgen_zhang\\Desktop\\推断时间优化\\时间推断20230405-3\\output_2.tsv");
//		FileReader fr = new FileReader(file);
//		BufferedReader br = new BufferedReader(fr);
//		String line;
//		line = br.readLine();
//		SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
//		
//		while (line != null) {
//			String[] splitstr = line.split("\t");
//            LocalDate startDate = LocalDate.parse(splitstr[1]);
//            LocalDate endDate = LocalDate.parse(splitstr[2]);
//            int diffInDays = (int) (endDate.toEpochDay() - startDate.toEpochDay());
//            diffInDays = Math.abs(diffInDays);
//            datecha.put(splitstr[0], diffInDays);
//            line = br.readLine();
//		}
//		
//		GraphicsNode totalRoot = controller.getTreeLayoutProperties().getRoot();
//		GraphicsNode MRCA = (GraphicsNode) totalRoot.getChildAt(1);
//		TreeOperationUtil.recursiveIterateTreeIF(MRCA, node -> {
//			
////			if(node.getChildCount() ==0) {
////				TreeDrawUnit bioLine = node.getDrawUnit();
////				bioLine.setLineColor(color1);
////			}
//			
//			if(datecha.containsKey(node.getCGBID())) {
//					if(datecha.get(node.getCGBID())==0) {
//						TreeDrawUnit bioLine = node.getDrawUnit();
//						bioLine.setLineColor(color1);
//					}else if (datecha.get(node.getCGBID()) >0 && datecha.get(node.getCGBID()) <= 3) {
//						TreeDrawUnit bioLine = node.getDrawUnit();
//						bioLine.setLineColor(color2);
//					}else if (datecha.get(node.getCGBID()) >3 && datecha.get(node.getCGBID()) <= 6) {
//						TreeDrawUnit bioLine = node.getDrawUnit();
//						bioLine.setLineColor(color3);
//					}else if (datecha.get(node.getCGBID()) >6 && datecha.get(node.getCGBID()) <= 10) {
//						TreeDrawUnit bioLine = node.getDrawUnit();
//						bioLine.setLineColor(color4);
//					}else if (datecha.get(node.getCGBID()) >10) {
//						TreeDrawUnit bioLine = node.getDrawUnit();
//						bioLine.setLineColor(color5);
//					}
//			}
//
//		});
		
		LinkedHashMap<String, Integer> datecha = new LinkedHashMap<String, Integer>();
		File file = new File("C:\\Users\\evolgen_zhang\\Desktop\\测试添加流程准确度\\3-2\\mismatchGreaterThan0.txt");
		//File file = new File("C:\\Users\\evolgen_zhang\\Desktop\\添加序列加速\\appending_1.txt");
		FileReader fr = new FileReader(file);
		BufferedReader br = new BufferedReader(fr);
		String line;
		line = br.readLine();
		while (line != null) {
			String[] splitstr = line.split("\t");
			String subString = splitstr[0].substring(0, splitstr[0].length()-2);
			datecha.put(subString, 0);
			line = br.readLine();
		}
		br.close();
		GraphicsNode totalRoot = controller.getTreeLayoutProperties().getRoot();
		GraphicsNode MRCA = (GraphicsNode) totalRoot.getChildAt(1);
		Color color5 = new Color(146, 208, 80);
		HashSet<String> cgbid = new HashSet<>();
		TreeOperationUtil.recursiveIterateTreeIF(MRCA, node -> {
			if(datecha.containsKey(node.getAccessionNumber())) {
				node.getDrawUnit().setNodeSelected(true);
//				TreeDrawUnit bioLine = node.getDrawUnit();
//				bioLine.setLineColor(color5);
			}else if(datecha.containsKey(node.getCGBID())){
				node.getDrawUnit().setNodeSelected(true);
			}
			cgbid.add(node.getCGBID());
		});
		
		
		controller.refreshPhylogeneticTree();
	}

	private void printAllMutationInformation(GraphicsNode root) {

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			int id = node.getID();

			if (id == 9088) {

				EvolNode temp = node;

				while (temp.getParentCount() > 0) {

					temp = temp.getParent();

					System.out.println("Node ID" + temp.getID());
				}
			}

		});

//		GraphicsNode innerTreeRoot = TreePropertyCalculator.getInnerTreeRoot(root);
//		
//		Tuple<Integer> numOfSNPs = new Tuple<Integer>(0);
//		Tuple<Integer> numOfIndels = new Tuple<Integer>(0);
//		Tuple<Integer> numOfAllDays = new Tuple<Integer>(0);
//		
//		
//		TreeOperationUtil.recursiveIterateTreeIF(innerTreeRoot, node ->{
//			Mutation[] mutations = node.getMutation();
//			
//			if (mutations != null && mutations.length > 0) {
//				for (Mutation mutation : mutations) {
//					if (!mutation.isRecFlag()) {
//						if (isSNP(mutation)) {
//							numOfSNPs.setElement(numOfSNPs.getElement() + 1);
//						}else {
//							numOfIndels.setElement(numOfIndels.getElement() + 1);
//						}
//					}
//				}
//			}
//			
//			
//			if (node.getParentCount() > 0) {
//				int diffDays = getDays((GraphicsNode) node.getParent(),node);
//				
//				numOfAllDays.setElement( numOfAllDays.getElement() + diffDays);
//			}
//			
//		});
//		
//		System.out.println("numOfSNPs_all = "+numOfSNPs.getElement()+" numOfIndels_all = " + numOfIndels.getElement() + " all days = "+numOfAllDays.getElement());

	}

	/**
	 * 
	 * 获取lineage上的每段的cgb id ,核苷酸突变和氨基酸突变并输出打印
	 * 
	 * @title getMutationList4Lineage
	 * @createdDate 2022-05-01 14:27
	 * @lastModifiedDate 2022-05-01 14:27
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param controller
	 * @return void
	 */
	void getMutationList4Lineage(SarsCov2ViewerController controller) {
		Node4BasicNCov19 root = controller.getOriginalRootNode();

		Optional<Node4BasicNCov19> interestedNode = CGBNodeUtil.pickOneNode(root, "CGB3264692.3266104");
		Node4BasicNCov19 temp = interestedNode.get();
		while (temp.getParentCount() != 0) {
			System.out.print(temp.getCGBID() + "\t" + temp.getMutations() + "\t");
//			======
//			氨基酸突变获取
			GraphicsNode parent = (GraphicsNode) temp.getParent();
			Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
					.getNodeID2ListOfStateAfterMutations();

			List<StateAfterMutation> parentL = nodeID2ListOfStateAfterMutations.get(parent.getCGBIDInstance());
			if (parent.getLocalDate() == null) {
				return;
			}

			if (parentL == null) {
				System.err.println("Sorry, error happend.");
				return;
			}
			List<StateAfterMutation> parentLiStateAfterMutations = MutationOperator
					.deepCloneListOfStateAfterMutation(parentL);

			List<IMutation> branMutations = new ArrayList<>();

			Map<String, List<NtAndAAMutation>> cDS2AAmutaitonMap = new LinkedHashMap<String, List<NtAndAAMutation>>();
			List<IMutation4Rec> mm = temp.getMutations();
			if (mm != null) {
				for (IMutation m : mm) {
					branMutations.add(m);
				}
			}

			List<NtAndAAMutation> aaMutations = null;
			try {
				EvolTreeBasedNode2NodeAAChangeCalculator evolTreeBasedNode2NodeAAChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();
				aaMutations = evolTreeBasedNode2NodeAAChangeCalculator
						.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(parentLiStateAfterMutations,
								branMutations);
			} catch (ParseException e) {
				aaMutations = Collections.emptyList();
				System.err.println("Has parseException ");
			}

			for (NtAndAAMutation aaMut : aaMutations) {
				System.out.print(aaMut.getcDSName() + ":" + aaMut.getAAmut() + ",");

			}
			System.out.println();

//			======
			temp = EvolNodeUtil.getParent(temp).get();
		}
	}

}
