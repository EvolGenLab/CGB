package egps.module.ncov.dialog;

import javax.swing.JComponent;
import javax.swing.tree.DefaultMutableTreeNode;


public abstract class AbstarctShowAnnotationDialog extends DefaultMutableTreeNode {

	/**
	 * Put back the right side of each node <code>JPanel</code>
	 * 
	 * @author mhl
	 * 
	 * @Date Created on: 2019-04-25 09:02
	 * 
	 */
	public abstract JComponent getViewJPanel();


	public abstract void configurateAnnotationProperty2preview();

}
