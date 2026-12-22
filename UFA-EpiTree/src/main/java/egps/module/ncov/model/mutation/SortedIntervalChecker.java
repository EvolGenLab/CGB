package egps.module.ncov.model.mutation;

public class SortedIntervalChecker {
	private int[] starts;
	private int[] ends;
	private int index;
	private int lengthOfIntervals;

	/**
	 * 这个方法给需要重复使用这个类的调用者使用
	 */
	public SortedIntervalChecker() {
	}
	public SortedIntervalChecker(int[] starts, int[] ends, int lengthOfIntervals) {
		this.starts = starts;
		this.ends = ends;
		
		this.index = 0;
		this.lengthOfIntervals = lengthOfIntervals;
	}

	public boolean check(int value) {
		while (index < lengthOfIntervals && ends[index] < value) {
			index++;
		}
		return index < lengthOfIntervals && starts[index] <= value;
	}

	public boolean[] checkAll(int[] values) {
		int size = values.length;
		boolean[] results = new boolean[size];
		for (int i = 0; i < size; i++) {
			results[i] = check(values[i]);
		}
		return results;
	}

	public void reset(int[] starts, int[] ends, int lengthOfIntervals) {
		this.starts = starts;
		this.ends = ends;

		this.index = 0;
		this.lengthOfIntervals = lengthOfIntervals;
	}
	public void reset() {
		this.index = 0;
	}

	public static void main(String[] args) {
		int[] starts = { 5, 98, 1000, 2300 };
		int[] ends = { 5, 105, 1005, 2310 };

		SortedIntervalChecker checker = new SortedIntervalChecker(starts, ends, starts.length);

		int[] values = { 1, 2, 4, 5, 6, 51, 56, 77, 100, 104, 344, 1003 };
		boolean[] results = checker.checkAll(values);
		for (int i = 0; i < values.length; i++) {
			System.out.printf("%d: %b\n", values[i], results[i]);
		}
	}
}
