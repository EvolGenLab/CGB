package egps.module.ncov.analysis.treebuilder.multithread;

import org.apache.commons.math3.linear.MatrixUtils;
import org.apache.commons.math3.linear.RealMatrix;

/** 
 *
 * 想简单测试一下标准数学库的矩阵的使用。 
 *
 *
 * @createdDate Sep 28, 2020
 * @lastModifiedDate Sep 28, 2020
 * @author "yudalang"
 */
public class Matrix {

	public static void main(String[] args) {
		
		double[][] aa = new double[][] {{1,2},
				{3,4},
				{5,6}};
		RealMatrix createRealMatrix = MatrixUtils.createRealMatrix(aa);
		
	}
}
