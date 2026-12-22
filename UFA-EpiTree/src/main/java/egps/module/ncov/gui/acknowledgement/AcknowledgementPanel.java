/*
 * Copyright (c) 1995, 2008, Oracle and/or its affiliates. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *   - Redistributions of source code must retain the above copyright
 *     notice, this list of conditions and the following disclaimer.
 *
 *   - Redistributions in binary form must reproduce the above copyright
 *     notice, this list of conditions and the following disclaimer in the
 *     documentation and/or other materials provided with the distribution.
 *
 *   - Neither the name of Oracle or the names of its
 *     contributors may be used to endorse or promote products derived
 *     from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS
 * IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO,
 * THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
 * PURPOSE ARE DISCLAIMED.  IN NO EVENT SHALL THE COPYRIGHT OWNER OR
 * CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
 * EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO,
 * PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package egps.module.ncov.gui.acknowledgement;

//for layout managers and more
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;

import egps.SarsCov2Icons;
import egps.common.model.datatransfer.TwoTuple;

public class AcknowledgementPanel extends JPanel {
	private static String newline = "\n";
	protected static final String buttonString = "JButton";

	protected JLabel actionLabel;

	private String url = "https://ngdc.cncb.ac.cn/ncov/release_genome?lang=en";
	private String citeUrl="https://doi.org/10.1093/bib/bbab583";
//	private JFXPanel jfxPanel;

	public AcknowledgementPanel() {
		setBorder(new EmptyBorder(30, 30, 30, 30));
		setLayout(new BorderLayout());

		// Create a text pane.
		JTextPane textPane = createTextPane();
		JScrollPane paneScrollPane = new JScrollPane(textPane);
		paneScrollPane.setBackground(Color.white);

		add(paneScrollPane);

		// 因为egps2中不再支持java fx,且前面给出超链接的情况下再嵌入一个网页的意义不大，所以移除嵌入
//		jfxPanel = new JFXPanel();
//		Platform.runLater(this::createJFXContent);
//
//		jfxPanel.setPreferredSize(new Dimension(800, 500));
//
//		add(jfxPanel, BorderLayout.CENTER);

		setBackground(Color.white);
	}

//	private void createJFXContent() {
//		WebView webView = new WebView();
//		webView.getEngine().load(url);
//		Scene scene = new Scene(webView);
//		jfxPanel.setScene(scene);
//	}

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

		s = doc.addStyle("icon1", regular);
		StyleConstants.setAlignment(s, StyleConstants.ALIGN_CENTER);
		ImageIcon pigIcon = createImageIcon("eGPS_logo32x32.png", "a cute pig");
		StyleConstants.setIcon(s, pigIcon);

		s = doc.addStyle("button", regular);
		StyleConstants.setAlignment(s, StyleConstants.ALIGN_CENTER);
		// ImageIcon soundIcon = createImageIcon("eGPS_logo32x32.png", "sound icon");
		ImageIcon soundIcon = null;
		JButton button = new JButton("Go to BIGD");
		if (soundIcon != null) {
			button.setIcon(soundIcon);
		}
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		// button.setMargin(new Insets(0, 0, 0, 0));
		button.setActionCommand(buttonString);
		// StyleConstants.setComponent(s, button);

		JLabel webJLabel = new JLabel(url);
		webJLabel.setFont(new java.awt.Font("Dialog", 1, 20));
		webJLabel.setForeground(Color.BLUE);
		webJLabel.setEnabled(true);
		StyleConstants.setComponent(s, webJLabel);
		webJLabel.addMouseListener(new MouseListener() {

			@Override
			public void mouseReleased(MouseEvent e) {

			}

			@Override
			public void mousePressed(MouseEvent e) {

			}

			@Override
			public void mouseExited(MouseEvent e) {

			}

			@Override
			public void mouseEntered(MouseEvent e) {

			}

			@Override
			public void mouseClicked(MouseEvent e) {
				boolean desktopSupported = Desktop.isDesktopSupported();
				if (desktopSupported) {
					try {
						Desktop.getDesktop().browse(new URI(url));
					} catch (IOException | URISyntaxException e1) {
						e1.printStackTrace();
					}
				}
			}
		});

//		button.addActionListener(e ->{
//			boolean desktopSupported = Desktop.isDesktopSupported();
//			if (desktopSupported) {
//				try {
//					Desktop.getDesktop().browse(new URI(url));
//				} catch (IOException | URISyntaxException e1) {
//					e1.printStackTrace();
//				}
//			}
//		});

		s = doc.addStyle("cite", regular);
		StyleConstants.setAlignment(s, StyleConstants.ALIGN_CENTER);
	

		JLabel citeJLabel = new JLabel(citeUrl);
		citeJLabel.setFont(new java.awt.Font("Dialog",1, 20));
		citeJLabel.setForeground(Color.BLUE);
		citeJLabel.setEnabled(true);
		StyleConstants.setComponent(s, citeJLabel);
		citeJLabel.addMouseListener(new MouseListener() {

			@Override
			public void mouseReleased(MouseEvent e) {

			}

			@Override
			public void mousePressed(MouseEvent e) {

			}

			@Override
			public void mouseExited(MouseEvent e) {

			}

			@Override
			public void mouseEntered(MouseEvent e) {

			}

			@Override
			public void mouseClicked(MouseEvent e) {
				boolean desktopSupported = Desktop.isDesktopSupported();
				if (desktopSupported) {
					try {
						Desktop.getDesktop().browse(new URI(citeUrl));
					} catch (IOException | URISyntaxException e1) {
						e1.printStackTrace();
					}
				}
			}
		});
		
	}

	/**
	 * 
	 * 获取致谢框中的文字和文字对应格式。
	 *  
	 * @title getLinkedStringAndStyles
	 * @createdDate
	 * @lastModifiedDate 2022-07-15 09:53
	 * @author 
	 * @since 1.7
	 *   
	 * @return
	 * @return List<TwoTuple<String,String>>
	 */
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
//				url, "large", 
//				
//				};

		String[] elements = {
				"    The Coronavirus GenBrowser was financially supported by a grant from National Key Research and Development Project (No. 2020YFC0847000), China."
						+ "" + newline + newline,
				"large", "    The coronavirus genome sequences were obtained from the multiple resources, i.e., ",
				"large", "CNGBdb, GenBank, GISAID, GWH and NMDC databases.", "large",
				"The sequences were collected and maintained by the National Genomics Data Center, China. ", "large",
				"We thank all the researchers who promptly generated and kindly shared the sequences with the community. ",
				"large", "The complete list of the sample providers and data submitters is available here." + newline,
				"large",

				"     ", "button", 
				newline+newline+"How to cite:"+newline+" Yu et al, (2022) Coronavirus GenBrowser for monitoring the transmission and evolution of SARS-CoV-2, Briefings in Bioinformatics, bbab583"+newline,"large","https://doi.org/10.1093/bib/bbab583",
				"cite",newline,"large",

		};

		int size = elements.length / 2;
		List<TwoTuple<String, String>> ret = new ArrayList<>();
		for (int i = 0; i < size; i++) {
			int index = 2 * i;
			ret.add(new TwoTuple<String, String>(elements[index], elements[index + 1]));
		}
		return ret;
	}

	/** Returns an ImageIcon, or null if the path was invalid. */
	protected static ImageIcon createImageIcon(String path, String description) {
		return SarsCov2Icons.get(path, description);
	}

	/**
	 * Create the GUI and show it. For thread safety, this method should be invoked
	 * from the event dispatch thread.
	 */
	private static void createAndShowGUI() {
		// Create and set up the window.
		JFrame frame = new JFrame("TextSamplerDemo");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		// Add content to the window.
		frame.getContentPane().add(new AcknowledgementPanel());

		// Display the window.
		frame.setSize(1000, 600);
		frame.setVisible(true);
	}

	public static void main(String[] args) {
		// Schedule a job for the event dispatching thread:
		// creating and showing this application's GUI.
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				// Turn off metal's use of bold fonts
				UIManager.put("swing.boldMetal", Boolean.FALSE);
				createAndShowGUI();
			}
		});
	}
}