package egps.bosscode;

/*
 * ClassOfAverage.java
 *
 * Created on April 6, 2005, 12:13 PM
 */

/**
 *
 * @author  haipeng
 */
public class ClassOfAverageAndSummation {
    private double[] log_xs; // ln(x_i)
    private double[] exp_temp_zs; // ln(x_i) + positiveC
    private int initialSize;
    
    private double[] tempZeros;
    
    /** Creates a new instance of ClassOfAverage */
    public ClassOfAverageAndSummation(int initialSize) {
        this.initialSize = initialSize;
        
        log_xs = new double[initialSize];
        exp_temp_zs = new double[initialSize];
        
        tempZeros = new double[initialSize];
    }
    
    private double max(double[] in, int startIndex, int endIndex) {
        double max = in[startIndex];
        
        for (int i = startIndex; i < endIndex; i ++) {
            max = (max < in[i]? in[i] : max);
        }
        return max;
    }
    
    private double mean(double[] in, int startIndex, int endIndex) {
        double sum = 0;
        int countNaN = 0;
        for (int i = startIndex; i < endIndex; i ++) {
            if (Double.isNaN(in[i]) || Double.isInfinite(in[i]))
                countNaN ++;
            else
                sum += in[i];
        }
        double mean = sum / (endIndex - startIndex - countNaN);
        
        return mean;
    }
    
    private double sum(double[] in, int startIndex, int endIndex) {
        double sum = 0;
        int countNaN = 0;
        for (int i = startIndex; i < endIndex; i ++) {
            if (Double.isNaN(in[i]) || Double.isInfinite(in[i]))
                countNaN ++;
            else
                sum += in[i];
        }
        
        return sum;
    }
    
    public void clear() {
    	// src, srcPos, dest, destPos, length
    	System.arraycopy(tempZeros, 0, log_xs, 0, initialSize);
    }
    
    public void setValue(int index, double log_x) {
        log_xs[index] = log_x;
    }
    
    public void setValues(double[] values, int length) {
    	// src, srcPos, dest, destPos, length
    	System.arraycopy(values, 0, log_xs, 0, length);
    }
    
    /**
     * Return log(Math.mean(x))
     */
    public double getMean_Log(int startIndex, int endIndex) {
        double c = max(log_xs, startIndex, endIndex); // a negative value
        
        // System.out.println("c = " + c);
        // Note: zs[i] could be zero, but it doesn't contribute to the average value because xs[i] is too small
        for (int i = startIndex; i < endIndex; i ++) exp_temp_zs[i] = Math.exp(log_xs[i] - c);  // Note: c is negative
        double mean = mean(exp_temp_zs, startIndex, endIndex);
        
        mean = Math.log(mean) + c;
        
        return mean;
    }
    
    /**
     * Return log(sum(x))
     * startIndex: 0-based, inclusive
     *   endIndex: 0-based, exclusive
     */
    public double getSum_Log(int startIndex, int endIndex) {
        double c = max(log_xs, startIndex, endIndex); // a negative value
        
        // System.out.println("c = " + c);
        // Note: zs[i] could be zero, but it doesn't contribute to the average value because xs[i] is too small
        for (int i = startIndex; i < endIndex; i ++) exp_temp_zs[i] = Math.exp(log_xs[i] - c);  // Note: c is negative
        double sum = sum(exp_temp_zs, startIndex, endIndex);
        
        sum = Math.log(sum) + c;
        
        return sum;
    }
    
    
    /**
     * YDL: 一个直接概率的方法，就直接normalization
     * @param logValues
     * @return
     */
    public double[] directGetNormalizedProbalities(double[] logValues) {
    	int length = logValues.length;
		double[] probabilities = new double[length];

		this.log_xs = logValues;
		this.exp_temp_zs = new double[length];
		double logSum = getSum_Log(0, length);

		for (int i = 0; i < length; i++) {
			double substracted = logValues[i] - logSum;
			probabilities[i] = Math.exp(substracted);
		}

		return probabilities;
	}
    
    /**
     * Return Math.mean(x)
     */
    public double getMean(int startIndex, int endIndex) {
        // Note: zs[i] could be zero, but it doesn't contribute to the average value because xs[i] is too small
        for (int i = startIndex; i < endIndex; i ++) exp_temp_zs[i] = Math.exp(log_xs[i]);
        double mean = mean(exp_temp_zs, startIndex, endIndex);
        
        return mean;
    }
}
