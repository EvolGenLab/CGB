package egps.module.ncov.gui.nonneutralevo;

import java.awt.BorderLayout;
import java.awt.Font;
import java.io.IOException;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.ITabChanged;

/**
 * non-neutral evolution面板
 * 
 * @author yjn
 *
 */
public class nonNeutralEvoPanel extends JPanel implements ITabChanged {
	private JTabbedPane outterTabbedPane;

	private MutationRateBasedPanel mutationRate;
//	private AlleleFrequencyBasedPanel alleleFrequency;
	private IceRelatedPanel iceRelatedPanel;
	private AccumulatedMutationPanel accumulatedMutationPanel;
	public boolean isInitialize = false;
	private SarsCov2ViewerController controller;

	public nonNeutralEvoPanel(SarsCov2ViewerController controller) {
		setLayout(new BorderLayout());

		this.controller = controller;
	}

	public MutationRateBasedPanel getMutationRate() {
		return mutationRate;
	}

	@Override
	public void action4tabChanged() {
//		===================
		// SelectivityCoefficientCalculator类的测试
//		MutationFreqByDateCalculator mutationFreqByDateCalculator = new MutationFreqByDateCalculator(
//				controller.getNodeID2ListOfStateAfterMutations(), 5);
//		mutationFreqByDateCalculator.setData(controller.getOriginalRootNode());
//		SelectivityCoefficientCalculator aCalculator = new SelectivityCoefficientCalculator(
//				mutationFreqByDateCalculator);
//		List<GraphicsNode> leavesWithoutOutgroup =mutationFreqByDateCalculator.getLeavesData4Sel();
//		
//		try {
//			aCalculator.calculateSelectionCofficient(23403,leavesWithoutOutgroup);
//		} catch (ParseException e1) {
//			// TODO Auto-generated catch block
//			e1.printStackTrace();
//		}
//		  aCalculator.calculateSumFreq(23063,mutationFreqByDateCalculator.getMutatedState2Frequency(mutationFreqByDateCalculator
//					.getMutatedLeavesDateWithoutOG(23063)));
//		  aCalculator.calculateScofChange4OnePosition(23403,leavesWithoutOutgroup);
//	      aCalculator.getSelectedPos(23063,23063);

		
//		========   临时输出文件
//		System.out.println("Start generate file.");
//		TwoTuple<Boolean, List<SelectivityCofficientRecord>> scofOutcome = aCalculator.getSelectedPos(1, 29903);
//		List<SelectivityCofficientRecord> recordSet = new ArrayList<>();
//		if (!scofOutcome.first) {
//			recordSet = scofOutcome.second;
//		}
//		String jsonString = JSON.toJSONString(recordSet);
//		File outputSelectionCofFile = new File("totalDoc/currentDATA/newPiplineData/", "selectionCof.json");
//		try {
//			FileUtils.writeStringToFile(outputSelectionCofFile, jsonString);
//		} catch (IOException e1) {
//			
//			e1.printStackTrace();
//		}
//		System.out.println("File generate finished");
//		========================
////
//		CountLongTimeNoMutationSample  a=new CountLongTimeNoMutationSample(controller);
//		a.countNoMutationSample();
//		=====
		
		//氨基酸突变加速的临时输出调用
//		AAmutAccelerateSampleCalculator aAmutAccelerateSampleCalculator=new AAmutAccelerateSampleCalculator(controller);
//		aAmutAccelerateSampleCalculator.countAAmutAccelerateSample(100, controller.getTreeLayoutProperties().getRoot(), "S");
//		
		
		//expand的临时输出
//		expandMutFinder finder=new expandMutFinder(controller);
		
		
//		branchRegression branchRegression=new branchRegression();
//		branchRegression.useBranchRegression(controller.getOriginalRootNode());
//		branchRegression.multBranch(controller.getOriginalRootNode());
		
		
		JPanel temPanel = new JPanel();// 一个当重组标签还没加完时用的空panel
		temPanel.setLayout(new BorderLayout());
		if (outterTabbedPane == null) {
			Font globalFont = SarsCov2ViewerController.getGlobalFont();
			outterTabbedPane = new JTabbedPane();
			outterTabbedPane.setTabPlacement(SwingConstants.LEFT);
			outterTabbedPane.setFont(globalFont);

			try {
//				alleleFrequency = new AlleleFrequencyBasedPanel(controller);
				iceRelatedPanel=new IceRelatedPanel(controller);
				accumulatedMutationPanel=new AccumulatedMutationPanel(controller);
			} catch (IOException e) {
//				System.out.println("Error in AlleleFrequencyBasedPanel");
				e.printStackTrace();
			}

			// 移除正选择检测面板
//			outterTabbedPane.add("On-going selection test", alleleFrequency);

			outterTabbedPane.addTab("Reduced rate test", null, iceRelatedPanel, "Evidence for cold-chain related transmission.");
//			outterTabbedPane.add("Accelerated rate test", temPanel);
			outterTabbedPane.add("Accelerated rate test",accumulatedMutationPanel);
			add(outterTabbedPane, BorderLayout.CENTER);
			

		}

//		outterTabbedPane.addChangeListener(new ChangeListener() {
//
//			@Override
//			public void stateChanged(ChangeEvent e) {
//				JTabbedPane tabbedPane = (JTabbedPane) e.getSource();
//				int selectedIndex = tabbedPane.getSelectedIndex();
//
//				if (selectedIndex == 2) {
//					if (!controller.getTreeLayoutProperties().isAddRecFinish()) {
//						// 如果重组标签还没加完需等待，不然结果会出错
//						tabbedPane.setSelectedIndex(0);
//						SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Wait",
//								"<html><body>"+"Before using this function, CGB has to flag mutations to consider the effect of recombination."+"<br> "+"The flagging is still on-going, please wait for a while."+"</body></html>");
//					} else {
//						if (mutationRate == null) {
//							mutationRate = new MutationRateBasedPanel(controller);
//							temPanel.add(mutationRate);
//							
//						}
//						
//						mutationRate.updateJtableContents();
//						
//						isInitialize = true;
//					}
//				}
//			}
//		});
	}

}
