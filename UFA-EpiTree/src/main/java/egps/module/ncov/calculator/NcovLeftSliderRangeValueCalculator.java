package egps.module.ncov.calculator;

import java.text.ParseException;

import egps.module.ncov.model.tree.GraphicsNode;

/**
 * 
 * 一个用于计算自定义slider的range的接口
 *  
 * @title NcovLeftSliderCalculatorRangeValue
 * @createdDate 
 * @lastModifiedDate 2020-11-30 15:21
 * @author
 * @since 1.7
 *
 */
public interface NcovLeftSliderRangeValueCalculator {

	// 通过传入节点,算取SliderRange的最大值
	int calculatorRangeMaxValue(GraphicsNode rootNode) throws ParseException;

	String getCurrentValue(int sliderValue);

}
