package egps.module.ncov.calculator.likelihood;


/**
 * 
* @author zjw
* @date 2023年5月22日
*用来拟合线性回归方程
 */
public class LinearRegression {
    private double slope; // 斜率
    private double intercept; // 截距

    public void fit(double[] x, double[] y) {
        if (x.length != y.length) {
            throw new IllegalArgumentException("输入的x和y数组长度不匹配");
        }

        int n = x.length;
        double sumX = 0;
        double sumY = 0;
        double sumXY = 0;
        double sumXX = 0;

        for (int i = 0; i < n; i++) {
            sumX += x[i];
            sumY += y[i];
            sumXY += x[i] * y[i];
            sumXX += x[i] * x[i];
        }

        double meanX = sumX / n;
        double meanY = sumY / n;
        
        slope = (sumXY - n * meanX * meanY) / (sumXX - n * meanX * meanX);
        intercept = meanY - slope * meanX;
    }

    public double predict(double x) {
        return slope * x + intercept;
    }

    public void printEquation() {
        System.out.println("拟合的线性方程为: y = " + slope + "x + " + intercept);
    }

    public static void main(String[] args) {
        double[] x = {1, 2, 3, 4, 5}; // 输入的x值
        double[] y = {2, 4, 5, 4, 6}; // 输入的y值

        LinearRegression linearRegression = new LinearRegression();
        linearRegression.fit(x, y);
        linearRegression.printEquation();

        // 预测新的x值
        double newX = 6;
        double newY = linearRegression.predict(newX);
        System.out.println("预测的y值为: " + newY);
    }
}
