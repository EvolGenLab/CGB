package genBrowser2.gui.filter;

import java.awt.event.MouseEvent;

import egps.module.ncov.gui.filter.NcovLeftSlider;
import egps.module.ncov.listener.NcovLeftMouseMotionListener;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

public class NcovLeftMouseMotionListener2dot0 extends NcovLeftMouseMotionListener {

	UserOperatorRecoder userOperatorRecoder;

	public NcovLeftMouseMotionListener2dot0(NcovLeftSlider ncovLeftSlider, UserOperatorRecoder userOperatorRecoder) {
		super(ncovLeftSlider);
		this.userOperatorRecoder = userOperatorRecoder;
	}

	public void setUserOperatorRecoder(UserOperatorRecoder userOperatorRecoder) {
		this.userOperatorRecoder = userOperatorRecoder;
	}

	@Override
	public void mouseDragged(MouseEvent e) {

	
		
		if (isStartDrag) {// 拖动的是前一个游标

			int mousePosition = ncovLeftSliderDrawingPositionCalculator
					.calculateCursorLocationAccording2DraggedMousePosition(e.getPoint(), ncovLeftSlider.getWidth(),
							ncovLeftSlider.getHeight());

			int rectDistance = ncovLeftSliderDrawingPositionCalculator
					.calculateTwoThumbRectDistance(ncovLeftSlider.getWidth());

			int tempThumbRectLocation = mousePosition + rectDistance;

			int thumbRectEnd = ncovLeftSlider.getBoundRangeModel().getEndValue();

			if (tempThumbRectLocation >= thumbRectEnd) {// 如果向后拖的
				int tempThumbRectEnd = thumbRectEnd;
				int maximum = ncovLeftSlider.getBoundRangeModel().getMaximum();

				if (tempThumbRectEnd > maximum) {
					return;
				} else {
					int max = Math.max(mousePosition, tempThumbRectEnd);
					int min = Math.min(mousePosition, tempThumbRectEnd);
					ncovLeftSlider.setCurrentEndValue(max);
					ncovLeftSlider.setCurrentStartValue(min);
					if (ncovLeftSlider.getAgeOrDate().equals("age")) {
						userOperatorRecoder.setAgeEnd(min+ncovLeftSlider.getBoundRangeModel().getMinimum());
						userOperatorRecoder.setAgeStart(max+ncovLeftSlider.getBoundRangeModel().getMinimum());
						// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行年龄过滤
						if (userOperatorRecoder.getAgeStart() == ncovLeftSlider.getBoundRangeModel().getMinimum()
								&& userOperatorRecoder.getAgeEnd() == ncovLeftSlider.getBoundRangeModel()
										.getMaximum()) {
							userOperatorRecoder.setHasDoneAgefilter(false);
						} else {
							userOperatorRecoder.setHasDoneAgefilter(true);
						}
					} else {
						userOperatorRecoder.setDateEnd(ncovLeftSlider.getCurrentEndValueInString());
						userOperatorRecoder.setDateStart(ncovLeftSlider.getCurrentStartValueInString());
						// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行日期过滤
						if (userOperatorRecoder.getDateStart().equals(ncovLeftSlider.getMin4SlideRangeInString())
								&& userOperatorRecoder.getDateEnd()
										.equals(ncovLeftSlider.getMax4SlideRangeInString())) {
							userOperatorRecoder.setHasDoneDatefilter(false);
						} else {
							userOperatorRecoder.setHasDoneDatefilter(true);
						}
					}

					ncovLeftSlider.repaint();
				}

			} else {// 向前拖的

				ncovLeftSlider.setCurrentStartValue(mousePosition);
				if (ncovLeftSlider.getAgeOrDate().equals("age")) {
					userOperatorRecoder.setAgeStart(mousePosition+ncovLeftSlider.getBoundRangeModel().getMinimum());
					// 这里虽然没有移动后一个游标，但是如果userOperator的ageEnd没有被设置过，则需要用范围的最大值设置，否则会是默认值0
					if (userOperatorRecoder.getAgeEnd() == 0) {
						userOperatorRecoder.setAgeEnd(ncovLeftSlider.getBoundRangeModel().getMaximum());
					}
					// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行年龄过滤
					if (userOperatorRecoder.getAgeStart() == ncovLeftSlider.getBoundRangeModel().getMinimum()
							&& userOperatorRecoder.getAgeEnd() == ncovLeftSlider.getBoundRangeModel().getMaximum()) {
						userOperatorRecoder.setHasDoneAgefilter(false);
					} else {
						userOperatorRecoder.setHasDoneAgefilter(true);
					}

				} else {
					userOperatorRecoder.setDateStart(ncovLeftSlider.getCurrentStartValueInString());
					// 这里虽然没有移动后一个游标，但是如果userOperator的ageEnd没有被设置过，则需要用范围的最大值设置，否则会是默认值null
					if (userOperatorRecoder.getDateEnd() == null) {
						userOperatorRecoder.setDateEnd(ncovLeftSlider.getMax4SlideRangeInString());
					}
					// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行日期过滤
					if (userOperatorRecoder.getDateStart().equals(ncovLeftSlider.getMin4SlideRangeInString())
							&& userOperatorRecoder.getDateEnd().equals(ncovLeftSlider.getMax4SlideRangeInString())) {
						userOperatorRecoder.setHasDoneDatefilter(false);
					} else {
						userOperatorRecoder.setHasDoneDatefilter(true);
					}
				}

				ncovLeftSlider.repaint();
			}

		} else if (isEndDrag) {// 拖动的是后一个游标

			int mousePosition = ncovLeftSliderDrawingPositionCalculator
					.calculateCursorLocationAccording2DraggedMousePosition(e.getPoint(), ncovLeftSlider.getWidth(),
							ncovLeftSlider.getHeight());

			int calculatorThumbRectValue = ncovLeftSliderDrawingPositionCalculator
					.calculateTwoThumbRectDistance(ncovLeftSlider.getWidth());

			int tempThumbRectLocation = mousePosition - calculatorThumbRectValue;

			int thumbRectStart = ncovLeftSlider.getBoundRangeModel().getStartValue();

			if (tempThumbRectLocation <= thumbRectStart) {
				int tempThumbRectStart = thumbRectStart;
				int minimum = ncovLeftSlider.getBoundRangeModel().getMinimum();

				if (tempThumbRectStart < minimum) {
					return;
				} else {// 向前拖的
					int max = Math.max(mousePosition, tempThumbRectStart);
					int min = Math.min(mousePosition, tempThumbRectStart);
					ncovLeftSlider.setCurrentEndValue(max);
					ncovLeftSlider.setCurrentStartValue(min);
					if (ncovLeftSlider.getAgeOrDate().equals("age")) {
						userOperatorRecoder.setAgeEnd(max+ncovLeftSlider.getBoundRangeModel().getMinimum());
						userOperatorRecoder.setAgeStart(min+ncovLeftSlider.getBoundRangeModel().getMinimum());
						// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行年龄过滤
						if (userOperatorRecoder.getAgeStart() == ncovLeftSlider.getBoundRangeModel().getMinimum()
								&& userOperatorRecoder.getAgeEnd() == ncovLeftSlider.getBoundRangeModel()
										.getMaximum()) {
							userOperatorRecoder.setHasDoneAgefilter(false);
						} else {
							userOperatorRecoder.setHasDoneAgefilter(true);
						}
					} else {
						userOperatorRecoder.setDateEnd(ncovLeftSlider.getCurrentEndValueInString());
						userOperatorRecoder.setDateStart(ncovLeftSlider.getCurrentStartValueInString());
						// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行日期过滤
						if (userOperatorRecoder.getDateStart().equals(ncovLeftSlider.getMin4SlideRangeInString())
								&& userOperatorRecoder.getDateEnd()
										.equals(ncovLeftSlider.getMax4SlideRangeInString())) {
							userOperatorRecoder.setHasDoneDatefilter(false);
						} else {
							userOperatorRecoder.setHasDoneDatefilter(true);
						}
					}

					ncovLeftSlider.repaint();
				}

			} else {// 向后拖的
				ncovLeftSlider.setCurrentEndValue(mousePosition);

				if (ncovLeftSlider.getAgeOrDate().equals("age")) {
					// 这里虽然没有移动前一个游标，但是如果userOperator的ageStart没有被设置过，则需要用范围的最小值设置，否则会是默认值0
					if (userOperatorRecoder.getAgeStart() == 0) {
						userOperatorRecoder.setAgeStart(ncovLeftSlider.getBoundRangeModel().getMinimum());
					}

					userOperatorRecoder.setAgeEnd(mousePosition+ncovLeftSlider.getBoundRangeModel().getMinimum());
					// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行年龄过滤
					if (userOperatorRecoder.getAgeStart() == ncovLeftSlider.getBoundRangeModel().getMinimum()
							&& userOperatorRecoder.getAgeEnd() == ncovLeftSlider.getBoundRangeModel().getMaximum()) {
						userOperatorRecoder.setHasDoneAgefilter(false);
					} else {
						userOperatorRecoder.setHasDoneAgefilter(true);
					}
				} else {
					// 这里虽然没有移动前一个游标，但是如果userOperator的dateStart没有被设置过，则需要用范围的最小值设置，否则会是默认值null
					if (userOperatorRecoder.getDateStart() == null) {
						userOperatorRecoder.setDateStart(ncovLeftSlider.getMin4SlideRangeInString());
					}

					userOperatorRecoder.setDateEnd(ncovLeftSlider.getCurrentEndValueInString());
					// 如果拖动后前一个游标为最小值，后一个游标为最大值，则没有进行日期过滤
					if (userOperatorRecoder.getDateStart().equals(ncovLeftSlider.getMin4SlideRangeInString())
							&& userOperatorRecoder.getDateEnd().equals(ncovLeftSlider.getMax4SlideRangeInString())) {
						userOperatorRecoder.setHasDoneDatefilter(false);
					} else {
						userOperatorRecoder.setHasDoneDatefilter(true);
					}
				}

				ncovLeftSlider.repaint();
			}

		}
		
	}
	


}
