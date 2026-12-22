package egps.module.ncov.gui.colorscheme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.text.DateFormatter;
import javax.swing.text.DefaultFormatterFactory;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.entity.DateEntity;
import egps.module.ncov.util.Colors;

public class DateElement extends JPanel {
	private JSpinner spinnerFrom;
	private JSpinner spinnerTo;
	private JButton btnCol;
	private DateEntity ageEntity;

	/**
	 * Create the panel.
	 */
	public DateElement() {
		setMaximumSize(new Dimension(450, 30));
		setPreferredSize(new Dimension(450, 30));
		setLayout(new GridLayout(0, 5, 0, 0));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();

		spinnerFrom = new JSpinner();
		spinnerFrom.setModel(new SpinnerDateModel(new Date(1589385600000L), null, null, Calendar.DAY_OF_MONTH));
		final String pattern = "MM-dd-yy";
		spinnerFrom.setEditor(new CustomEditor(spinnerFrom, pattern));
		add(spinnerFrom);

		JLabel lblTo = new JLabel("to");
		lblTo.setHorizontalAlignment(SwingConstants.CENTER);
		add(lblTo);

		spinnerTo = new JSpinner();
		spinnerTo.setModel(new SpinnerDateModel(new Date(1589472000000L), null, null, Calendar.DAY_OF_MONTH));
		spinnerTo.setEditor(new CustomEditor(spinnerTo, pattern));
		add(spinnerTo);

		JLabel lblColor = new JLabel("Color");
		lblColor.setHorizontalAlignment(SwingConstants.CENTER);
		add(lblColor);

		btnCol = new JButton("Col");
		
		add(btnCol);

		Component[] components = getComponents();
		for (Component component : components) {
			component.setFont(globalFont);
		}
	}

	public void initialize(DateEntity ageEntity, boolean firstEnable, boolean secondEnable,Runnable operationIfItemChanged) {

//		private JSpinner spinnerFrom;
//		private JSpinner spinnerTo;
//		private JButton btnCol;
		

		spinnerFrom.setValue(new Date(ageEntity.getFromDate() * 86400000L));
		if (!firstEnable) {

			//spinnerFrom.setEnabled(firstEnable);
			spinnerFrom.setVisible(firstEnable);
			spinnerFrom.setToolTipText("Minimun date, can not be edited!");
		}
		spinnerFrom.setEnabled(firstEnable);
		spinnerFrom.addChangeListener(e ->{
        	Date value = (Date) spinnerFrom.getValue();
        	this.ageEntity.setFromDate(value.getTime());
        	operationIfItemChanged.run();
        });
		
		spinnerTo.setValue(new Date(ageEntity.getToDate() * 86400000L ));
		if (!secondEnable) {
			spinnerTo.setToolTipText("Maximun date,infinty, can not be edited!");
			spinnerTo.setVisible(secondEnable);
		}
		spinnerTo.setEnabled(secondEnable);
		spinnerTo.addChangeListener(e ->{
        	Date value = (Date) spinnerTo.getValue();
        	this.ageEntity.setToDate(value.getTime());
        	operationIfItemChanged.run();
        });
		
		String currentColorHexString = ageEntity.getCurrentColorHexString();
		btnCol.setIcon(new ColorIcon(Color.decode(currentColorHexString)));

		this.ageEntity = ageEntity;
		
		btnCol.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				SwingUtilities.invokeLater(() -> {
					ColorIcon icon = (ColorIcon) btnCol.getIcon();
					
					Color cc = JColorChooser.showDialog(btnCol, "Choose color", icon.getColor());
					if (cc != null) {
						icon.setColor(cc);
						ageEntity.setCurrentColorHexString(Colors.toHexFromColor(cc));
						operationIfItemChanged.run();
						
					}
				});

			}
		});

	}

	public void set2DefaultColor() {
		String defaultColorHexString = ageEntity.getDefaultColorHexString();
		Color cc = Color.decode(defaultColorHexString);
		btnCol.setIcon(new ColorIcon(cc));
		ageEntity.setCurrentColorHexString(Colors.toHexFromColor(cc));
	}

}

class CustomEditor extends JFormattedTextField implements ChangeListener {

	private final JSpinner spinner;

	public CustomEditor(JSpinner spinner, String pattern) {
		super();
		this.spinner = spinner;
		DateFormatter formatter = new DateFormatter(new SimpleDateFormat(pattern));
		formatter.setAllowsInvalid(false);
		formatter.setOverwriteMode(true);
		setFormatterFactory(new DefaultFormatterFactory(formatter));
		updateValue();
		spinner.addChangeListener(this);
		addActionListener((ActionEvent e) -> {
			
			
			
			this.spinner.getModel().setValue(this.getValue());
		});
	}

	@Override
	public void stateChanged(ChangeEvent e) {
		updateValue();
	}

	private void updateValue() {
		setValue((Date) spinner.getModel().getValue());
	}
}
