package genBrowser2.gui.filter;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.NcovLeftSliderDrawingPositionCalculator;
import egps.module.ncov.gui.filter.NcovLeftDataDefaultBoundedRangeModel;
import egps.module.ncov.gui.filter.NcovLeftSlider;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * filter中date和age使用的slider
 * 
 * @author yjn
 *
 */
public class NcovLeftSlider2dot0 extends NcovLeftSlider {

	private UserOperatorRecoder userOperator;

	NcovLeftSlider2dot0(String title, SarsCov2ViewerController controller, String ageOrDate,
			UserOperatorRecoder userOperator) {
		this.title = title;
		this.ageOrDate = ageOrDate;
		this.controller = controller;
		this.userOperator = userOperator;
		// 这里先暂时设置一个默认的boundrange，在slider初始化后需要根据树的信息重新设置BoundRangeModel
		setBoundRangeModel(new NcovLeftDataDefaultBoundedRangeModel(0, 80, 0, 80));
		this.drawingPositionCalculator = new NcovLeftSliderDrawingPositionCalculator(this);
		mouseMotionListener = new NcovLeftMouseMotionListener2dot0(this, this.userOperator);
		addMouseListener(mouseMotionListener);
		addMouseMotionListener(mouseMotionListener);

	}


	
	public void setUserOperator(UserOperatorRecoder userOperator) {
		this.userOperator = userOperator;
	}



	/**
	 * 
	 * 发起过滤请求，在NcovLeftMouseMotionListener的mouseReleased时调用。在涉及userOperator的变更时需要先调用setUserOperator()
	 * 
	 * @title showFilterTree
	 * @createdDate
	 * @lastModifiedDate 2020-11-30 15:27
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param ageOrDate
	 * @return void
	 */
	public void showFilterTree(String ageOrDate) {
		if (ageOrDate.equals("age")) {
			userOperator.setAgeStart(Integer.parseInt(this.getCurrentStartValueInString()));
			userOperator.setAgeEnd(Integer.parseInt(this.getCurrentEndValueInString()));

			LeftDataOperationPanel2dot0 leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller
					.getLeftControlPanelContainner().getLeftDataOperationPanel();
			leftDataOperationPanel.updateTheTreeAccording2userOperations();
		}
		if (ageOrDate.equals("date")) {
			userOperator.setDateStart(this.getCurrentStartValueInString());
			userOperator.setDateEnd(this.getCurrentEndValueInString());

			LeftDataOperationPanel2dot0 leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller
					.getLeftControlPanelContainner().getLeftDataOperationPanel();
			leftDataOperationPanel.updateTheTreeAccording2userOperations();
		}

	}

}
