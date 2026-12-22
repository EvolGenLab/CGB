package egps.module.ncov.gui.tracing;

import java.awt.Color;
import java.awt.Component;
import java.util.Map;

import javax.swing.AbstractCellEditor;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;

import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.util.Colors;

public class MyRender extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
	private static final long serialVersionUID = 1L;
	private final Map<Integer, JButton> mapOfJbutton;

	public MyRender(Map<Integer, JButton> mapOfJbutton) {
		this.mapOfJbutton = mapOfJbutton;
	}
	
	private JButton produceJButton() {
		Color decode = Color.decode("#a20a0a");
		ColorIcon colorIcon = new ColorIcon(decode);
		JButton button = new JButton(colorIcon);
		button.addActionListener(e ->{
			
			ColorIcon cc = (ColorIcon) button.getIcon();
			Color quickColorChooser = Colors.quickColorChooser(cc.getColor());
			
			if (quickColorChooser != null) {
				cc.setColor(quickColorChooser);
			}
		});
		
		return button;
	}

	@Override
	public Object getCellEditorValue() {
		return null;
	}

	@Override
	public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
			int row, int column) {
		
		JButton jButton = mapOfJbutton.get(row);
		if (jButton == null) {
			JButton produceJButton = produceJButton();
			mapOfJbutton.put(row, produceJButton);
			return produceJButton;
		}else {
			return jButton;
		}
	}


	@Override
	public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
		JButton jButton = mapOfJbutton.get(row);
		if (jButton == null) {
			JButton produceJButton = produceJButton();
			mapOfJbutton.put(row, produceJButton);
			return produceJButton;
		}else {
			return jButton;
		}
	}

}