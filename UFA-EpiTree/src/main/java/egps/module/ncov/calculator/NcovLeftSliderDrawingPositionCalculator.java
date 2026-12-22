package egps.module.ncov.calculator;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;

import javax.swing.JPanel;

import egps.module.ncov.gui.filter.NcovLeftSlider;

/**
 * Copyright (c) 2019 Chinese Academy of Sciences. All rights reserved.
 * 
 * @ClassName NcovLeftSlider
 * 
 * @author mhl
 * 
 * @Date Created on:2020-04-10 17:20
 * 
 */
public class NcovLeftSliderDrawingPositionCalculator {

	/**
	 * 
	 */
	private static final long serialVersionUID = 9129459363148233974L;

	/**
	 * 左右两边的留白
	 */
	private int blinkSpaceLength = 25;
	
	private int topBlinkSpaceLength = 30;
	public Rectangle thumbRectStart = null;
	public Rectangle thumbRectEnd = null;
	public Rectangle trackRect = null;

	private NcovLeftSlider leftSlider;

	public NcovLeftSliderDrawingPositionCalculator(NcovLeftSlider leftSlider) {

		this.leftSlider = leftSlider;

		this.thumbRectStart = new Rectangle();

		this.thumbRectEnd = new Rectangle();

	}

	public void calculateGeometry(boolean isConvertTitle) {
		if (!isConvertTitle) {
			topBlinkSpaceLength = 0;
		}
		calculateTrackRect();
		calculateThumbSize();
		calculateThumbLocation();
	}

	private void calculateTrackRect() {
		int availableWidth = leftSlider.getWidth() - blinkSpaceLength - blinkSpaceLength;

		this.trackRect = new Rectangle(blinkSpaceLength, topBlinkSpaceLength + 7, availableWidth, 5);

	}

	protected void calculateThumbSize() {

		Dimension size = getThumbSize();

		this.thumbRectStart.setSize(size.width, size.height);

		this.thumbRectEnd.setSize(size.width, size.height);
	}

	protected Dimension getThumbSize() {
		Dimension size = new Dimension();
		size.width = 15;
		size.height = 16;
		return size;
	}

	public void calculateThumbLocation() {
		int thumbRectStartValue = leftSlider.getBoundRangeModel().getStartValue();

		int thumbRectEndValue = leftSlider.getBoundRangeModel().getEndValue();

		int valueStartPosition = xPositionForValue(thumbRectStartValue);

		thumbRectStart.x = valueStartPosition - (thumbRectStart.width / 2);

		thumbRectStart.y = topBlinkSpaceLength;

		int valueEndPosition = xPositionForValue(thumbRectEndValue);

		thumbRectEnd.x = valueEndPosition - (thumbRectEnd.width / 2);

		thumbRectEnd.y = topBlinkSpaceLength;
	}

	private int xPositionForValue(int thumbRectValue) {

		int min = leftSlider.getBoundRangeModel().getMinimum();
		int max = leftSlider.getBoundRangeModel().getMaximum();
		int trackLength = trackRect.width;
		double valueRange = (double) max - (double) min;
		double pixelsPerValue = (double) trackLength / valueRange;
		int xPosition = (int) Math.round(pixelsPerValue * ((double) thumbRectValue - min)) + trackRect.x;

		return xPosition;

	}

	/**
	 * 根据鼠标的位置计算组件中游标的位置(包含左右游标)
	 *
	 *
	 * @param point  鼠标的位置
	 * @param width  界面的宽度
	 * @param height 界面的高度
	 * 
	 *
	 * @Date Created on:2020-04-11 15:14
	 */
	public int calculateCursorLocationAccording2DraggedMousePosition(Point point, double width, double height) {

		int x = point.x - blinkSpaceLength;

		if (x <= 0) {
			return 0;
		}
		// 绘制界面的宽度
		double availableWidth = width - blinkSpaceLength - blinkSpaceLength;

		int min = leftSlider.getBoundRangeModel().getMinimum();
		int max = leftSlider.getBoundRangeModel().getMaximum();
		int valueRange = max - min;

		if (x >= availableWidth) {

			return valueRange;
		}
		double perX = availableWidth / valueRange;

		int drawLocation = (int) (x / perX);

		return drawLocation;
	}

	/**
	 * 计算两个圆心距离
	 * 
	 * @author mhl
	 * @throws SecurityException
	 * @throws NoSuchFieldException
	 *
	 * @Date Created on:2020-04-11 15:12
	 */
	public int calculateTwoThumbRectDistance(double width) {

		double availableWidth = width - blinkSpaceLength - blinkSpaceLength;

		int min = leftSlider.getBoundRangeModel().getMinimum();

		int max = leftSlider.getBoundRangeModel().getMaximum();

		int valueRange = max - min;

		double perX = availableWidth / valueRange;

		return (int) (thumbRectStart.width / perX);
	}

}
