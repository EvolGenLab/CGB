package egps.module.ncov.gui.filter;

public class NcovLeftDataDefaultBoundedRangeModel implements NcovLeftBoundedRangeModel {

	/**
	 * 当前选中区间的开始
	 */
	private int startValue;

	/**
	 * 当前选中区间的结束
	 */
	private int endValue;

	/**
	 * 区间允许设置的最小值，初始为0
	 */
	private int minimum;

	/**
	 * 区间允许设置的最大值
	 */
	private int maximum;

	public NcovLeftDataDefaultBoundedRangeModel(int startValue, int endValue, int min, int max) {
		if ((max >= min) && (endValue >= startValue) && (startValue >= min) && (endValue <= max)) {
			this.startValue = startValue;
			this.endValue = endValue;
			this.minimum = min;
			this.maximum = max;
		} else {
			throw new IllegalArgumentException("invalid range properties");
		}
	}

	public int getStartValue() {
		return startValue;
	}

	public void setStartValue(int startValue) {
		this.startValue = startValue;
	}

	public int getEndValue() {
		return endValue;
	}

	public void setEndValue(int endValue) {
		this.endValue = endValue;
	}

	public int getMinimum() {
		return minimum;
	}

	public void setMinimum(int minimum) {
		this.minimum = minimum;
	}

	public int getMaximum() {
		return maximum;
	}

	public void setMaximum(int maximum) {
		this.maximum = maximum;
	}

}
