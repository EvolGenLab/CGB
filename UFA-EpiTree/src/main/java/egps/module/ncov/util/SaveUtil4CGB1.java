package egps.module.ncov.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.List;
import java.util.prefs.Preferences;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.apache.commons.io.FileUtils;

import egps.common.gui.VectorGraphicsEncoder;
import egps.common.gui.VectorGraphicsEncoder.VectorGraphicsFormat;
import egps.common.gui.dialog.SwingDialog;
import egps.common.io.ZipFilesWriter;
import egps.common.model.filefilter.FileFilterEPS;
import egps.common.model.filefilter.FileFilterNwk;
import egps.common.model.filefilter.FileFilterPPTX;
import egps.common.model.filefilter.FileFilterPdf;
import egps.common.model.filefilter.FileFilterPng;
import egps.common.model.filefilter.FileFilterSvg;
import egps.common.model.filefilter.FileFilterZip;
import egps.common.util.EGPSPrintUtilities;
import egps.module.evoltree.treelightmodel.TreeCoderLessMemory;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.ImportDataConfigBean;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;

public class SaveUtil4CGB1 {

	public void saveData(GraphicsNode graphicsNode, JComponent treePaintJPanel, JComponent genomePaintJPanel) {
		Preferences pref = Preferences.userNodeForPackage(this.getClass());
		String lastPath = pref.get("lastPath", "");

		// swing thread
		JFileChooser jfc = null;
		if (lastPath.length() > 0) {
			jfc = new JFileChooser(lastPath);
		} else {
			jfc = new JFileChooser();
		}

		jfc.setDialogTitle("Save the results as ... ");

		jfc.setAcceptAllFileFilterUsed(false);
		jfc.setDialogType(JFileChooser.SAVE_DIALOG);

		FileFilterPdf filterPDF = new FileFilterPdf();
		FileFilterSvg filterSVG = new FileFilterSvg();
		FileFilterEPS saveFilterEPS = new FileFilterEPS();
		FileFilterPng filterPNG = new FileFilterPng();
		FileFilterNwk filterNWK = new FileFilterNwk();
		FileFilterZip filterZip = new FileFilterZip();

		jfc.addChoosableFileFilter(filterPDF);
		jfc.addChoosableFileFilter(filterSVG);
		jfc.addChoosableFileFilter(filterPNG);
		jfc.addChoosableFileFilter(filterNWK);
		jfc.addChoosableFileFilter(saveFilterEPS);
		jfc.addChoosableFileFilter(filterZip);

		FileFilterPPTX filterPPTX = new FileFilterPPTX();
		jfc.addChoosableFileFilter(filterPPTX);

		if (jfc.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
			String ext = "";
			File selectedF = jfc.getSelectedFile();
			String extension = jfc.getFileFilter().getDescription();

			if (filterPNG.getDescription().equals(extension)) {
				ext = "png";
			} else if (filterSVG.getDescription().equals(extension)) {
				ext = "svg";
			} else if (filterPDF.getDescription().equals(extension)) {
				ext = "pdf";
			} else if (filterNWK.getDescription().equals(extension)) {
				ext = "nwk";
			} else if (saveFilterEPS.getDescription().equals(extension)) {
				ext = "eps";
			} else if (filterZip.getDescription().equals(extension)) {
				ext = "zip";
			} else if (filterPPTX.getDescription().equals(extension)) {
				ext = "pptx";
			}

			if (selectedF.exists()) {
				int res = JOptionPane.showConfirmDialog(null, "File exists, confirm to overwriting the original file?",
						"Warning", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
				if (res != JOptionPane.OK_OPTION) {
					return;
				}
			}

			File treeFile = new File(jfc.getSelectedFile().getPath() + ".tree." + ext);
			File genomeFile = new File(jfc.getSelectedFile().getPath() + ".genome." + ext);

			try {
				if (ext.equals("jpg") || ext.equals("png") || ext.equals("bmp") || ext.equals("gif")) {
					saveAsGraphics(ext, treePaintJPanel, treeFile);
					saveAsGraphics(ext, genomePaintJPanel, genomeFile);
				} else if (ext.equals("svg")) {
					saveAsSVG(treePaintJPanel, treeFile);
					saveAsSVG(genomePaintJPanel, genomeFile);
				} else if (ext.equals("eps")) {
					saveAsEPS(treePaintJPanel, treeFile);
					saveAsEPS(genomePaintJPanel, genomeFile);
				} else if (ext.equals("pptx")) {
					EGPSPrintUtilities.saveAsPptx(treePaintJPanel, treeFile);
					EGPSPrintUtilities.saveAsPptx(genomePaintJPanel, genomeFile);
				} else if (ext.equals("pdf")) {
					saveAsPDF(treePaintJPanel, treeFile);
					saveAsPDF(genomePaintJPanel, genomeFile);
				} else if (ext.equals("zip")) {
					saveAsZipFile(new File(jfc.getSelectedFile().getPath() + "." + ext));
				} else {
					@SuppressWarnings({ "rawtypes", "unchecked" })
					String code = new TreeCoderLessMemory().code(graphicsNode);
					FileUtils.writeStringToFile(new File(jfc.getSelectedFile().getPath() + ".tree." + ext), code,
							StandardCharsets.US_ASCII);
				}
			} catch (Exception e) {
				e.printStackTrace();
				return;
			}

			jfc.setCurrentDirectory(selectedF.getParentFile());
			pref.put("lastPath", selectedF.getParent());

			// 这个会新开一条线程去下数据
			if (!ext.equals("zip")) {
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Information", "Output successfully !");
			}

		}
	}

	private void saveAsZipFile(File file) {

		new Thread(() -> {
			try {
				ImportDataConfigBean importDataConfigBean = SarsCov2MainFrame.getImportDataConfigBean();

				if (importDataConfigBean.isImportDataFromWeb()) {
					SarsCov2MainFrame.getInstance().glassPaneStart();

					List<String> list = new LinkedList<>();
					if (importDataConfigBean.isImportSampleTreeFromWeb()) {
						list.add(NeededResource4SARSCov2.MAIN_DATA_FILE_ZIPURL_SAMPLE);
						list.add(NeededResource4SARSCov2.ACCESSIONNUMBERS_ZIPURL_SAMPLE);
						new ZipFilesWriter().writeURLs2zipFile(list, file.getAbsolutePath());
					} else {
						list.add(NeededResource4SARSCov2.MAIN_DATA_FILE_ZIPURL);
						list.add(NeededResource4SARSCov2.ACCESSIONNUMBERS_ZIPURL);
						list.add(NeededResource4SARSCov2.FIRST_SUBMITTER_ZIPURL);
						list.add(NeededResource4SARSCov2.S_COF_ZIPURL);
						new ZipFilesWriter().writeXZCompressedURLs2zipFile(list, file.getAbsolutePath());
					}

					SarsCov2MainFrame.getInstance().glassPaneStop();
				} else {
					String last = importDataConfigBean.getFilePaths().getLast();
					FileUtils.copyFile(new File(last), file);
				}
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Information", "Output successfully !");
			} catch (Exception e) {
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Export error",
						"Please check your network!");
			}
		}).start();

	}

	private final void saveAsPDF(JComponent component, File outFile) throws Exception {
		if (component == null) {
			return;
		}
		VectorGraphicsEncoder.saveVectorGraphic(component, outFile.getAbsolutePath(), VectorGraphicsFormat.PDF);
	}

	private final void saveAsSVG(JComponent component, File selectedF) throws Exception {
		if (component == null) {
			return;
		}
		VectorGraphicsEncoder.saveVectorGraphic(component, selectedF.getAbsolutePath(), VectorGraphicsFormat.SVG);

	}

	private final void saveAsEPS(JComponent component, File selectedF) throws Exception {
		if (component == null) {
			return;
		}

		VectorGraphicsEncoder.saveVectorGraphic(component, selectedF.getAbsolutePath(), VectorGraphicsFormat.EPS);
	}

	private final void saveAsGraphics(String format, JComponent component, File selectedF) throws IOException {

		if (component == null) {
			return;
		}
		int imageType = BufferedImage.TYPE_INT_RGB;

		if (format.equals("png")) {
			imageType = BufferedImage.TYPE_INT_ARGB;
		}

		BufferedImage bi = new BufferedImage(component.getSize().width, component.getSize().height, imageType);
		Graphics g = bi.createGraphics();

		if (!format.equals("png")) {
			g.setColor(Color.WHITE);
			g.fillRect(0, 0, bi.getWidth(), bi.getHeight());
		}
		component.paint(g);
		g.dispose();
		ImageIO.write(bi, format, selectedF);
	}

}
