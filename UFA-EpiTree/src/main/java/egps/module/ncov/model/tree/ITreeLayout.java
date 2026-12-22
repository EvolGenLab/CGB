package egps.module.ncov.model.tree;

import java.awt.Graphics2D;
/**
 * BaseLayout引用了这个接口
 * @author 
 *
 */
public interface ITreeLayout {
	
	/**
	 * 
	 * 最最顶层的布局所要实现的方法，传入宽和高，计算各种需要的位置。
	 *  
	 * @title calculateForPainting
	 * @createdDate 2020-11-05 16:39
	 * @lastModifiedDate 2020-11-05 16:39
	 * @author yudalang
	 * @since 1.7
	 *   
	 * @param width
	 * @param height
	 * @return void
	 */
	void calculateForPainting(int width, int height);
	
	/**
	 * 
	 * 最最顶层的布局所要实现的方法，在上面一个函数计算好了位置的基础上，直接画。
	 *  
	 * @title calculateForPainting
	 * @createdDate 2020-11-05 16:39
	 * @lastModifiedDate 2020-11-05 16:39
	 * @author yudalang
	 * @since 1.7
	 *   
	 * @param width
	 * @param height
	 * @return void
	 */
	void paintGraphics(Graphics2D g2d);
}
