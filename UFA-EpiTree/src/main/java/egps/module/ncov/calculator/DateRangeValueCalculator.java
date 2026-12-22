package egps.module.ncov.calculator;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;

/**
 * 
 * 日期的slider使用的range计算类，继承了NcovLeftSliderCalculatorRangeValue接口
 * 
 * @title CalculatorDateRangeValue
 * @createdDate
 * @lastModifiedDate 2020-11-30 15:20
 * @author
 * @since 1.7
 *
 */
public class DateRangeValueCalculator implements NcovLeftSliderRangeValueCalculator {

	private LocalDate minDate;

	private LocalDate maxDate;

	DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd");

	private final Consumer<GraphicsNode> calculatorMaxAndMinValue = (node) -> {
		LocalDate date = node.getLocalDate();

		// 并不是所有数据都有日期，添加一层保护
		if (date == null) {
			return;
		}

		LocalDate tempDate = date;

		if (minDate == null) {
			minDate = tempDate;
			maxDate = tempDate;
		} else {
			if (tempDate.isBefore(minDate)) {
				minDate = tempDate;
			}

			if (maxDate.isBefore(tempDate)) {
				maxDate = tempDate;
			}
		}

	};

	public void setMinDate(LocalDate minDate) {
		this.minDate = minDate;
	}

	public void setMaxDate(LocalDate maxDate) {
		this.maxDate = maxDate;
	}

	@Override
	public int calculatorRangeMaxValue(GraphicsNode rootNode) throws ParseException {

		TreeOperationUtil.recursiveIterateTreeIF(rootNode, calculatorMaxAndMinValue);

		int maxSliderValue = (int) ChronoUnit.DAYS.between(minDate, maxDate);

		return maxSliderValue;
	}

	@Override
	public String getCurrentValue(int sliderValue) {
		return format.format(minDate.plusDays(sliderValue));
	}

}
