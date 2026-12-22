package egps.module.ncov.calculator.mutationfreq;

/**
 * 
 * 提供日期和对应的突变频率，供Mutation frequency bar的tooltip的折线图使用。（即提供x,y坐标）
 *  
 * @title MutationFrequencyValuesByDate
 * @createdDate 
 * @lastModifiedDate 2020-10-10 19:55
 * @author 
 *
 */
public class MutationFrequencyValuesByDate {

    String[] xAxisName = {"01/20", "02/20", "03/20", "04/20", "05/20", "06/20", "07/20"};
    double[] yAxisValues = {0.1, 0.5, 0.4, 0.6, 0.5, 0.7, 0.2};


    public MutationFrequencyValuesByDate(String[] xAxisName,double[] yAxisValues) {
        super();
        this.xAxisName = xAxisName;
        this.yAxisValues = yAxisValues;
    }

    /**
     * @return the xAxisName
     */
    public String[] getxAxisName() {
        return xAxisName;
    }

    /**
     * @param xAxisName the xAxisName to set
     */
    public void setxAxisName(String[] xAxisName) {
        this.xAxisName = xAxisName;
    }

    /**
     * @return the yAxisValues
     */
    public double[] getyAxisValues() {
        return yAxisValues;
    }

    /**
     * @param yAxisValues the yAxisValues to set
     */
    public void setyAxisValues(double[] yAxisValues) {
        this.yAxisValues = yAxisValues;
    }


}
