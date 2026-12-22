package egps.module.ncov.gui.tracing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.ncov.SarsCov2ViewerController;

public class TracingFormatStatementSpecification extends JDialog {

	private final JPanel contentPanel = new JPanel();

	private final String newline = "\n";


	/**
	 * Create the dialog.
	 * @param list 
	 */
	public TracingFormatStatementSpecification(List<String> list) {
		getContentPane().setLayout(new BorderLayout());
		contentPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		getContentPane().add(contentPanel, BorderLayout.CENTER);
		contentPanel.setLayout(new BorderLayout(0, 0));

		//JTextPane textPane = createTextPane();
		JTextArea jTextArea = new JTextArea();
		jTextArea.setFont(SarsCov2ViewerController.getGlobalFont().deriveFont(18f));
		jTextArea.setLineWrap(true);
		
		//jdk自动会用stringbuilder
		String string2show = "";
		for (String string : list) {
			string2show += string;
		}
		jTextArea.setText(string2show);
		JScrollPane paneScrollPane = new JScrollPane(jTextArea);
		paneScrollPane.setBackground(Color.white);

		contentPanel.add(paneScrollPane,BorderLayout.CENTER);
		getContentPane().add(contentPanel, BorderLayout.CENTER);
		JPanel buttonPane = new JPanel();
		buttonPane.setLayout(new FlowLayout(FlowLayout.RIGHT));
		getContentPane().add(buttonPane, BorderLayout.SOUTH);
		
		JButton okButton = new JButton("Exit");
		okButton.setFont(SarsCov2ViewerController.getGlobalFont());
		okButton.addActionListener(e -> {
			this.dispose();
		});
		okButton.setActionCommand("Exit");
		buttonPane.add(okButton);
		getRootPane().setDefaultButton(okButton);
	}


	private JTextPane createTextPane() {
		List<TwoTuple<String, String>> linkedStringAndStyles = getLinkedStringAndStyles();

		JTextPane textPane = new JTextPane();
		StyledDocument doc = textPane.getStyledDocument();
		addStylesToDocument(doc);
		textPane.setEditable(false);
		try {
			int size = linkedStringAndStyles.size();
			for (int i = 0; i < size; i++) {
				TwoTuple<String, String> twoTuple = linkedStringAndStyles.get(i);
				doc.insertString(doc.getLength(), twoTuple.first, doc.getStyle(twoTuple.second));
			}
		} catch (BadLocationException ble) {
			System.err.println("Couldn't insert initial text into text pane.");
		}

		return textPane;
	}

	protected void addStylesToDocument(StyledDocument doc) {
		// Initialize some styles.
		Style def = StyleContext.getDefaultStyleContext().getStyle(StyleContext.DEFAULT_STYLE);

		Style regular = doc.addStyle("regular", def);
		StyleConstants.setFontFamily(def, "SansSerif");

		Style s = doc.addStyle("italic", regular);
		StyleConstants.setItalic(s, true);

		s = doc.addStyle("bold", regular);
		StyleConstants.setBold(s, true);

		s = doc.addStyle("large", regular);
		StyleConstants.setFontSize(s, 20);

	}

	private List<TwoTuple<String, String>> getLinkedStringAndStyles() {
//		String[] elements = { 
//				"    The coronavirus genome browser was financially supported by a grant from National Key Research and Development Project (No. 2020YFC0847000), China."
//				+ ""  + newline + newline,"large",
//				"    The coronavirus genome sequences were obtained from the multiple resources, i.e., ","large",
//				"CNGBdb, GenBank, GISAID, GWH and NMDC databases.", "large",
//				"The sequences were collected and maintained by the National Genomics Data Center, China. ","large", 
//				"We thank all the researchers who promptly generated and kindly shared the sequences with the community. ", "large", 
//				"The complete list of the sample providers and data submitters is available here."+newline + newline,"large",
//				
//				"     ", "button", 
//				"      https://ngdc.cncb.ac.cn/ncov/release_genome?lang=en", "large", 
//				
//				};

		String[] elements = {
				"    The tracing model has two running modes and supports two types of file. Our software will judge your file format and choose the proper mode."
						+ "" + newline + newline,
				"large", "The first mode "+ newline,
				"bold", "    You have to load a file in fasta format and make sure that it contains the reference sequence of cov-19 named “NC_045512” and all sequences are aligned. The  In this mode, the software will directly use the tracing algorithm to trace the nearest node in the tree for the query sequence."+ newline+ newline, "large",
				"The second mode"+ newline, "bold",
				"    You only need to load a file in fasta format and not need to be aligned. We will remove the gaps in the sequence if there are and add the reference sequence of cov-19 to the file , then use the new file to conduct sequences alignment with Mafft. After all this pretreatment, the tracking algorithm is used for calculation."+ newline,
				"large", 
				"     ", "button",

		};

		int size = elements.length / 2;
		List<TwoTuple<String, String>> ret = new ArrayList<>();
		for (int i = 0; i < size; i++) {
			int index = 2 * i;
			ret.add(new TwoTuple<String, String>(elements[index], elements[index + 1]));
		}
		return ret;
	}

}
