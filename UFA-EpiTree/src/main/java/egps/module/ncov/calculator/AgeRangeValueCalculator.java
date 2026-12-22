package egps.module.ncov.calculator;

import java.text.ParseException;
import java.util.function.Consumer;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;

/**
 * 
 *年龄的slider使用的range计算类，继承了NcovLeftSliderCalculatorRangeValue接口
 *  
 * @title CalculatorAgeRangeValue
 * @createdDate 
 * @lastModifiedDate 2020-11-30 15:20
 * @author 
 * @since 1.7
 *
 */
public class AgeRangeValueCalculator implements NcovLeftSliderRangeValueCalculator {

    private int minAge = Integer.MAX_VALUE;

    private int maxAge = Integer.MIN_VALUE;

    private final Consumer<GraphicsNode> calculatorMaxAndMinValue = (node) -> {
        double age = node.getAge();

        if (age < minAge) {
            minAge = (int) age;
        }

        if (maxAge < age) {
            maxAge = (int) age;
        }

    };
    
    

    public void setMinAge(int minAge) {
		this.minAge = minAge;
	}

	public void setMaxAge(int maxAge) {
		this.maxAge = maxAge;
	}

	/**
	 * 
	 * <p>Title: calculatorRangeMaxValue</p>   
	 * <p>Description: 
	 *    计算取值范围的长度，即max-min
	 * </p>   
	 * @param rootNode
	 * @return
	 * @throws ParseException   
	 * @see egps.module.ncov.calculator.NcovLeftSliderRangeValueCalculator#calculatorRangeMaxValue(egps.module.ncov.model.tree.GraphicsNode)   
	 *
	 */
	@Override
    public int calculatorRangeMaxValue(GraphicsNode rootNode) throws ParseException {

        TreeOperationUtil.recursiveIterateTreeIF(rootNode, calculatorMaxAndMinValue);

        return maxAge - minAge;
    }

	
	
    @Override
    public String getCurrentValue(int sliderValue) {

        long dateLong = sliderValue + minAge;

        return "" + dateLong;
    }
}
