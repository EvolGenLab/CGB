package egps.module.ncov.util;

import java.awt.Component;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JList;

public class ToolTipComboBoxRenderer extends DefaultListCellRenderer {
		private String[] tooltips;

		public ToolTipComboBoxRenderer(String[] tooltips) {
			this.tooltips = tooltips;
		}

		@Override
		public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
				boolean cellHasFocus) {
			Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
			if (index > -1 && component instanceof JComponent) {
				JComponent jComponent = (JComponent) component;
				jComponent.setToolTipText(tooltips[index]);
			}
			return component;
		}
	}