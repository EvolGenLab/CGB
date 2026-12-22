package egps.plugin.unified;

import java.io.File;
import java.io.IOException;
import java.util.LinkedList;

import egps.common.util.EGPSObjectsUtil;

public class ImportDataConfigBean {
	// 初始应该是true
	boolean showDataChosenDialog = true;

	public boolean importDataFromWeb = true;
	
	boolean importSampleTreeFromWeb = false;

	LinkedList<String> filePaths = new LinkedList<>();

	public boolean isShowDataChosenDialog() {
		return showDataChosenDialog;
	}

	public void setShowDataChosenDialog(boolean showDataChosenDialog) {
		this.showDataChosenDialog = showDataChosenDialog;
	}

	public boolean isImportDataFromWeb() {
		return importDataFromWeb;
	}

	public void setImportDataFromWeb(boolean importDataFromWeb) {
		this.importDataFromWeb = importDataFromWeb;
	}
	

	public boolean isImportSampleTreeFromWeb() {
		return importSampleTreeFromWeb;
	}

	public void setImportSampleTreeFromWeb(boolean importSampleTreeFromWeb) {
		this.importSampleTreeFromWeb = importSampleTreeFromWeb;
	}

	public LinkedList<String> getFilePaths() {
		return filePaths;
	}
	

	public void setFilePaths(LinkedList<String> filePaths) {
		this.filePaths = filePaths;
	}
	
	public void ensureMaxSize() {
		int size = filePaths.size();
		if (size > 10) {
			int removedSize = size - 10;
			
			
			while (removedSize > 0) {
				filePaths.removeFirst();
				removedSize --;
			}
		}
	}
	
	public void addOneImportFilePath(String filePath) {
		filePaths.remove(filePath);
		filePaths.add(filePath);
		ensureMaxSize();
	}
	
	public static void main(String[] args) throws IOException {
		ImportDataConfigBean bean = new ImportDataConfigBean();
		
		for (int i = 0; i < 30; i++) {
			String string = String.valueOf(i);
			bean.filePaths.add(string);
			
		}
		
		bean.ensureMaxSize();
		
		File outFile = new File("/Users/yudalang/Desktop/readme.txt");
		EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(bean, outFile);
		
		ImportDataConfigBean obtainJavaBeanByFastaJSON = EGPSObjectsUtil.obtainJavaBeanByFastaJSON(ImportDataConfigBean.class, outFile);
		System.out.println(obtainJavaBeanByFastaJSON.filePaths);
		System.out.println(obtainJavaBeanByFastaJSON.filePaths.size());
	}

}
