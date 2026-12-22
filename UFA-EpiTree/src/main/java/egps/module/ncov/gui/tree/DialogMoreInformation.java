package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.dialog.JIMSendTextPane;
import egps.plugin.unified.SarsCov2MainFrame;

public class DialogMoreInformation extends JDialog {

	private StringBuilder sBuilder;
	private JTextPane jTextPane;

	public DialogMoreInformation(List<String> contentLists, List<IMutation> allMutationsFromRoot) {
		super(SarsCov2MainFrame.getInstance(), true);

		Container contentPane = getContentPane();
		contentPane.setLayout(new BorderLayout());

		contentPane.add(getContentPanel(contentLists), BorderLayout.CENTER);

		JPanel buttonJPanel = new JPanel();
		buttonJPanel.setLayout(new BoxLayout(buttonJPanel, BoxLayout.X_AXIS));
		JButton oKButton = new JButton("OK");
		buttonJPanel.add(oKButton);
		contentPane.add(buttonJPanel, BorderLayout.SOUTH);

		buttonJPanel.add(Box.createHorizontalGlue());
		JCheckBox chckbxNewCheckBox = new JCheckBox("Detailed mutation");
		buttonJPanel.add(chckbxNewCheckBox);

		// 需要移除一个
		contentLists.remove(contentLists.size() - 1);
		chckbxNewCheckBox.addActionListener(e -> {
			JCheckBox source = (JCheckBox) e.getSource();

			if (source.isSelected()) {
				
				sBuilder.setLength(0);
				for (String string : contentLists) {
					sBuilder.append(string).append("\n");
				}
				
				sBuilder.append(MutationOperator.mutationList2FullString(allMutationsFromRoot));
				jTextPane.setText(sBuilder.toString());
				
			} else {
				
				sBuilder.setLength(0);
				for (String string : contentLists) {
					sBuilder.append(string).append("\n");
				}
				
				sBuilder.append(MutationOperator.mutationList2AbbrString(allMutationsFromRoot));
				jTextPane.setText(sBuilder.toString());
			}
		});

		oKButton.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				setVisible(false);
			}
		});

		setSize(400, 400);
		setLocationRelativeTo(SarsCov2MainFrame.getInstance());
	}

	private Component getContentPanel(List<String> contentLists) {

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		sBuilder = new StringBuilder(1024);

		jTextPane = new JIMSendTextPane();

		for (String string : contentLists) {
			sBuilder.append(string).append("\n");
		}
		jTextPane.setText(sBuilder.toString());
		jTextPane.setFont(globalFont);

		jTextPane.setCaretPosition(0);
		JScrollPane jScrollPane = new JScrollPane(jTextPane);
		jScrollPane.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
		jScrollPane.setBackground(Color.white);
		return jScrollPane;
	}

}
