package egps.module.ncov.gui.filter;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;

import javax.swing.JPanel;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.NcovLeftSliderDrawingPositionCalculator;
import egps.module.ncov.calculator.NcovLeftSliderRangeValueCalculator;
import egps.module.ncov.listener.NcovLeftMouseMotionListener;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * filter中date和age使用的slider
 * 
 * @author mhl,yjn
 *
 */
public class NcovLeftSlider extends JPanel {

	/**
	 * 
	 */
	private static final long serialVersionUID = -2587876545088364646L;

	protected NcovLeftSliderDrawingPositionCalculator drawingPositionCalculator;

	/**
	 * 计算当前树的所有节点的年龄/日期取值范围长度，即max-min
	 */
	protected NcovLeftSliderRangeValueCalculator rangeValueCalculator;
	/**
	 * slider使用的设定区间的模型
	 */
	protected NcovLeftBoundedRangeModel boundedRangeModel;

	protected SarsCov2ViewerController controller;
	/**
	 * slider的标题
	 */
	protected String title;
	protected Font defaultFont = SarsCov2ViewerController.getGlobalFont();
	protected Color trackRectColor = new Color(204, 204, 204);
	DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd");

	/**
	 * 对左右两个thumb的监听器
	 */
	protected NcovLeftMouseMotionListener mouseMotionListener;

	/**
	 * 是age的slider还是date的slider的判定标签
	 */
	protected String ageOrDate;

	/**
	 * 存储所有filter是否有被选择的状态
	 */
	private FilterState filterState;

	public NcovLeftSlider() {

	}

	public NcovLeftSlider(String title, SarsCov2ViewerController controller, String ageOrDate,
			FilterState filterState) {
		this.filterState = filterState;
		this.title = title;
		this.ageOrDate = ageOrDate;
		// 这里先暂时设置一个默认的boundrange，在slider初始化后需要根据树的信息重新设置BoundRangeModel
		setBoundRangeModel(new NcovLeftDataDefaultBoundedRangeModel(0, 100, 0, 100));
		this.drawingPositionCalculator = new NcovLeftSliderDrawingPositionCalculator(this);
		mouseMotionListener = new NcovLeftMouseMotionListener(this);
		addMouseListener(mouseMotionListener);
		addMouseMotionListener(mouseMotionListener);
		this.controller = controller;
	}

	@Override
	public void setEnabled(boolean enabled) {
		if (enabled) {
			addMouseMotionListener(mouseMotionListener);
			addMouseListener(mouseMotionListener);
		} else {
			removeMouseMotionListener(mouseMotionListener);
			removeMouseListener(mouseMotionListener);
		}
		super.setEnabled(enabled);
	}

	public void setBoundRangeModel(NcovLeftBoundedRangeModel boundedRangeModel) {

		this.boundedRangeModel = boundedRangeModel;
	}

	public NcovLeftBoundedRangeModel getBoundRangeModel() {
		return boundedRangeModel;

	}

	public NcovLeftSliderDrawingPositionCalculator getNcovLeftSliderDrawingPositionCalculator() {
		return drawingPositionCalculator;
	}

	/**
	 * 
	 * 进行过滤设置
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
		JPanel parentJPanel = (JPanel) this.getParent();
		if (ageOrDate.equals("age")) {
			filterState.setAgeStart(Integer.parseInt(this.getCurrentStartValueInString()));
			filterState.setAgeEnd(Integer.parseInt(this.getCurrentEndValueInString()));
			new Thread(new Runnable() {

				@Override
				public void run() {
					SarsCov2MainFrame.getInstance().glassPaneStart();
					// 运算过程中filter面板按钮禁用
					for (java.awt.Component c : parentJPanel.getComponents())
						c.setEnabled(false);
					filterState.setAgeFilterState(true);

					controller.processAllFilter(filterState);

					for (java.awt.Component c : parentJPanel.getComponents())
						c.setEnabled(true);
					SarsCov2MainFrame.getInstance().glassPaneStop();
				}
			}).start();
		}
		if (ageOrDate.equals("date")) {
			filterState.setDateStart(this.getCurrentStartValueInString());
			filterState.setDateEnd(this.getCurrentEndValueInString());
			new Thread(new Runnable() {

				@Override
				public void run() {
					SarsCov2MainFrame.getInstance().glassPaneStart();
					for (java.awt.Component c : parentJPanel.getComponents())
						c.setEnabled(false);
					filterState.setDateFilterState(true);
					controller.processAllFilter(filterState);

					for (java.awt.Component c : parentJPanel.getComponents())
						c.setEnabled(true);
					SarsCov2MainFrame.getInstance().glassPaneStop();
				}
			}).start();
		}

	}

	public String getAgeOrDate() {
		return ageOrDate;
	}

	/**
	 * 
	 * <p>
	 * Title: paintComponent
	 * </p>
	 * <p>
	 * Description: slider的绘制
	 * </p>
	 * 
	 * @param g
	 * @see javax.swing.JComponent#paintComponent(java.awt.Graphics)
	 *
	 */
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);

		Graphics2D g2d = (Graphics2D) g;

		FontMetrics fontMetrics = g2d.getFontMetrics();

		int fontMetricsHeight = fontMetrics.getHeight();

		boolean isConvertTitle = "".equals(title) || title == null ? false : true;

		drawingPositionCalculator.calculateGeometry(isConvertTitle);

		g2d.setFont(defaultFont);

		g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		Rectangle trackRect = drawingPositionCalculator.trackRect;

		g2d.drawString(title, trackRect.x - 13, trackRect.y - fontMetricsHeight - 3);

		g2d.setColor(trackRectColor);
		g2d.fillRect(trackRect.x, trackRect.y, trackRect.width, trackRect.height);

		Rectangle thumbRectStart = drawingPositionCalculator.thumbRectStart;
		Rectangle thumbRectEnd = drawingPositionCalculator.thumbRectEnd;

		g2d.setColor(Color.darkGray);
		g2d.fillRect(thumbRectStart.x, thumbRectStart.y + 8, thumbRectEnd.x - thumbRectStart.x, trackRect.height - 3);

		g2d.setColor(Color.white);
		g2d.fillOval(thumbRectStart.x, thumbRectStart.y, thumbRectStart.width, thumbRectStart.height);

		g2d.fillOval(thumbRectEnd.x, thumbRectEnd.y, thumbRectEnd.width, thumbRectEnd.height);

		g2d.setColor(Color.black);
		g2d.drawOval(thumbRectStart.x, thumbRectStart.y, thumbRectStart.width, thumbRectStart.height);
		// g2d.setColor(Color.red);

		g2d.drawOval(thumbRectEnd.x, thumbRectEnd.y, thumbRectEnd.width, thumbRectEnd.height);

		// if (labelTable != null) {

		String currentValue = getCurrentStartValueInString();

		g2d.drawString(currentValue, trackRect.x - 8, trackRect.y + trackRect.height + fontMetricsHeight + 5);

		String currentValue2 = getCurrentEndValueInString();

		int stringWidth = fontMetrics.stringWidth(currentValue2);
		g2d.drawString(currentValue2, trackRect.x + trackRect.width - stringWidth+20,
				trackRect.y + trackRect.height + fontMetricsHeight + 5);
	
		// }
	}

	// 下面这四个函数，有别于再后面的四个，获得的是String,用于filter。主要是针对日期。
	/**
	 * 
	 * 获取当前的筛选的年龄/日期下限，就是前一个圆圈的位置。返回的是String，主要针对日期过滤面板显示的是“yyyy-mm-dd”形式。
	 * 
	 * @title getCurrentStartValueInString
	 * @createdDate
	 * @lastModifiedDate 2020-11-30 17:18
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return String
	 */
	public String getCurrentStartValueInString() {
		return rangeValueCalculator.getCurrentValue(boundedRangeModel.getStartValue());
	}

	/**
	 * 
	 * 获取当前的筛选的年龄/日期上限，就是后一个圆圈的位置。返回的是String，主要针对日期过滤面板显示的是“yyyy-mm-dd”形式
	 * 
	 * @title getCurrentEndValueInString
	 * @createdDate
	 * @lastModifiedDate 2020-11-30 17:18
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return String
	 */
	public String getCurrentEndValueInString() {
		return rangeValueCalculator.getCurrentValue(boundedRangeModel.getEndValue());
	}

	/**
	 * 
	 * 年龄/日期选择条的允许筛选的最小值。返回的是String，主要针对日期过滤面板显示的是“yyyy-mm-dd”形式
	 * 
	 * @title getMin
	 * @createdDate
	 * @lastModifiedDate
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return String
	 */
	public String getMin4SlideRangeInString() {
		return rangeValueCalculator.getCurrentValue(boundedRangeModel.getMinimum());
	}

	/**
	 * 
	 * 年龄/日期选择条的允许筛选的最大值。返回的是String，主要针对日期过滤面板显示的是“yyyy-mm-dd”形式
	 * 
	 * @title getMax
	 * @createdDate
	 * @lastModifiedDate
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return String
	 */
	public String getMax4SlideRangeInString() {
		return rangeValueCalculator.getCurrentValue(boundedRangeModel.getMaximum());
	}

	/**
	 * 设置取当前的筛选的年龄/日期上限，就是后一个圆圈的位置。
	 * 
	 * @title setCurrentEndValue
	 * @createdDate 2022-11-14 15:38
	 * @lastModifiedDate 2022-11-14 15:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param endValue
	 * @return void
	 */
	public void setCurrentEndValue(int endValue) {
		getBoundRangeModel().setEndValue(endValue);
	}

	/**
	 * 
	 * 获取当前的筛选的年龄/日期下限，就是前一个圆圈的位置。
	 * 
	 * @title setCurrentStartValue
	 * @createdDate 2022-11-14 15:39
	 * @lastModifiedDate 2022-11-14 15:39
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param startValue
	 * @return void
	 */
	public void setCurrentStartValue(int startValue) {
		getBoundRangeModel().setStartValue(startValue);
	}

	public void setNcovLeftSliderCalculatorRangeValue(NcovLeftSliderRangeValueCalculator rangeValue) {
		this.rangeValueCalculator = rangeValue;
	}

	public SarsCov2ViewerController getController() {
		return controller;
	}

	public NcovLeftMouseMotionListener getMouseMotionListener() {
		return mouseMotionListener;
	}

	public void setMouseMotionListener(NcovLeftMouseMotionListener mouseMotionListener) {
		this.mouseMotionListener = mouseMotionListener;
	}

	// TODO
//	public String getCurrentValue(int sliderValue) {
//
//		if(ageOrDate=="age") {
//			  long dateLong = sliderValue + boundedRangeModel.getMinimum();
//
//		        return "" + dateLong;
//		}else {
//			return format.format(minDate.plusDays(sliderValue));
//		}
//      
//    }

}
