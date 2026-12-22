package egps.module.ncov.listener;

import java.awt.Cursor;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import javax.swing.event.MouseInputListener;

import egps.module.ncov.calculator.NcovLeftSliderDrawingPositionCalculator;
import egps.module.ncov.gui.filter.NcovLeftSlider;
import egps.module.ncov.model.tree.GraphicsNode;

public class NcovLeftMouseMotionListener implements MouseInputListener {

	protected NcovLeftSlider ncovLeftSlider;

	protected NcovLeftSliderDrawingPositionCalculator ncovLeftSliderDrawingPositionCalculator;

	protected boolean isStartDrag;
	protected boolean isEndDrag;
	// 通过这四个量判断拖动前后取值区间是否发生变化，从而判断是否需要从新计算
	protected double startPositionBeforeDrug;
	protected double startPositionAfterDrug;
	protected double endPositionBeforeDrug;
	protected double endPositionAfterDrug;

	public NcovLeftMouseMotionListener(NcovLeftSlider ncovLeftSlider) {

		this.ncovLeftSlider = ncovLeftSlider;

		this.ncovLeftSliderDrawingPositionCalculator = ncovLeftSlider.getNcovLeftSliderDrawingPositionCalculator();
	}

	@Override
	public void mouseDragged(MouseEvent e) {


//		GraphicsNode beforeRoot=ncovLeftSlider.getController().getTreeLayoutProperties().getRoot();

		if (isStartDrag) {// 如果拖的是前一个

			int mousePosition = ncovLeftSliderDrawingPositionCalculator
					.calculateCursorLocationAccording2DraggedMousePosition(e.getPoint(), ncovLeftSlider.getWidth(),
							ncovLeftSlider.getHeight());

			int rectDistance = ncovLeftSliderDrawingPositionCalculator
					.calculateTwoThumbRectDistance(ncovLeftSlider.getWidth());

			int tempThumbRectLocation = mousePosition + rectDistance;

			int thumbRectEnd = ncovLeftSlider.getBoundRangeModel().getEndValue();

			if (tempThumbRectLocation >= thumbRectEnd) {// 如果向后拖的

//				int dragDistance = mousePosition - ncovLeftSlider.getStartValue();

//				int tempThumbRectEnd = thumbRectEnd + dragDistance;
				int tempThumbRectEnd = thumbRectEnd;
				int maximum = ncovLeftSlider.getBoundRangeModel().getMaximum();

				if (tempThumbRectEnd > maximum) {
					return;
				} else {
					int max = Math.max(mousePosition, tempThumbRectEnd);
					int min = Math.min(mousePosition, tempThumbRectEnd);
					ncovLeftSlider.setCurrentEndValue(max);
					ncovLeftSlider.setCurrentStartValue(min);
					ncovLeftSlider.repaint();
				}

			} else {
				ncovLeftSlider.setCurrentStartValue(mousePosition);
				ncovLeftSlider.repaint();
			}

		} else if (isEndDrag) {// 如果拖的是后一个

			int mousePosition = ncovLeftSliderDrawingPositionCalculator
					.calculateCursorLocationAccording2DraggedMousePosition(e.getPoint(), ncovLeftSlider.getWidth(),
							ncovLeftSlider.getHeight());

			int calculatorThumbRectValue = ncovLeftSliderDrawingPositionCalculator
					.calculateTwoThumbRectDistance(ncovLeftSlider.getWidth());

			int tempThumbRectLocation = mousePosition - calculatorThumbRectValue;

			int thumbRectStart = ncovLeftSlider.getBoundRangeModel().getStartValue();

			if (tempThumbRectLocation <= thumbRectStart) {
				int endValue = ncovLeftSlider.getBoundRangeModel().getEndValue();
				int dragDistance = endValue - mousePosition;

//				int tempThumbRectStart = thumbRectStart - dragDistance;
				int tempThumbRectStart = thumbRectStart;
				int minimum = ncovLeftSlider.getBoundRangeModel().getMinimum();

				if (tempThumbRectStart < minimum) {
					return;
				} else {
					int max = Math.max(mousePosition, tempThumbRectStart);
					int min = Math.min(mousePosition, tempThumbRectStart);
					ncovLeftSlider.setCurrentEndValue(max);
					ncovLeftSlider.setCurrentStartValue(min);
					ncovLeftSlider.repaint();
				}

			} else {
				ncovLeftSlider.setCurrentEndValue(mousePosition);
				ncovLeftSlider.repaint();
			}

		}

	}

	@Override
	public void mouseMoved(MouseEvent e) {
		startPositionBeforeDrug = ncovLeftSlider.getBoundRangeModel().getStartValue();
		endPositionBeforeDrug = ncovLeftSlider.getBoundRangeModel().getEndValue();
		Point point = e.getPoint();
		if (ncovLeftSliderDrawingPositionCalculator.thumbRectStart.contains(point)) {
			isStartDrag = true;
			ncovLeftSlider.setCursor(new Cursor(Cursor.HAND_CURSOR));
			ncovLeftSlider.setToolTipText("Inclusive");
		} else if (ncovLeftSliderDrawingPositionCalculator.thumbRectEnd.contains(point)) {
			isEndDrag = true;
			ncovLeftSlider.setCursor(new Cursor(Cursor.HAND_CURSOR));
			ncovLeftSlider.setToolTipText("Inclusive");
		} else {
			isStartDrag = false;
			isEndDrag = false;
			ncovLeftSlider.setCursor(Cursor.getDefaultCursor());

			// 给age range 添加tooltip
			Rectangle trackRect = ncovLeftSliderDrawingPositionCalculator.trackRect;
			Rectangle title = new Rectangle(trackRect.x - 13, trackRect.y - 40, 70, 20);
			if (title.contains(point) && ncovLeftSlider.getAgeOrDate() == "age") {
				ncovLeftSlider.setToolTipText(
						"If the age value is -1, it indicates that the information of patient age is missing.");
			} else {
				ncovLeftSlider.setToolTipText(null);
			}
		}
	}

	@Override
	public void mouseReleased(MouseEvent e) {
		startPositionAfterDrug = ncovLeftSlider.getBoundRangeModel().getStartValue();
		endPositionAfterDrug = ncovLeftSlider.getBoundRangeModel().getEndValue();
		if (startPositionBeforeDrug == startPositionAfterDrug & endPositionBeforeDrug == endPositionAfterDrug) {

		} else {
			ncovLeftSlider.showFilterTree(ncovLeftSlider.getAgeOrDate());
		}
	}

	@Override
	public void mouseClicked(MouseEvent e) {

	}

	@Override
	public void mousePressed(MouseEvent e) {

	}

	@Override
	public void mouseEntered(MouseEvent e) {

	}

	@Override
	public void mouseExited(MouseEvent e) {

	}

}
