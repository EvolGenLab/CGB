package egps.module.ncov.io;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.plugin.unified.NeededResource4SARSCov2;

public class BulkyZipDataReader extends CompressedFileReader{

	private File zipFile;
	private final String zipSuffixString = "zip";

	@Override
	public void setZipFile(String path) {
		this.zipFile = new File(path);
	}

	public boolean available(File zipFile) {
		boolean hasMainDataFile = false;
		boolean hasAccessionNumbersFile = false;
		try {
			ZipFile zipFile2 = new ZipFile(zipFile);
			Enumeration<? extends ZipEntry> entries = zipFile2.entries();

			while (entries.hasMoreElements()) {
				ZipEntry nextElement = entries.nextElement();
				String name = nextElement.getName();
				if (name.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
					hasMainDataFile = true;
				} else if (name.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
					hasAccessionNumbersFile = true;
				}
			}

			zipFile2.close();
		} catch (IOException e) {
			e.printStackTrace();
		}

		return hasMainDataFile && hasAccessionNumbersFile;
	}
	
	@Override
	public Pair<byte[], byte[]> getPhylogeneticTreeDataInformationArray() throws IOException {
		
		byte[] mainFileArray = null; byte[] accessNumFileArray = null;
		ZipFile zipFile2 = new ZipFile(zipFile);
		Enumeration<? extends ZipEntry> entries = zipFile2.entries();
		while (entries.hasMoreElements()) {
			ZipEntry nextElement = entries.nextElement();
			String fileName = nextElement.getName();
			if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
				InputStream inputStream = zipFile2.getInputStream(nextElement);
				mainFileArray = IOUtils.toByteArray(inputStream);
//				int available = inputStream.available();
//				mainFileArray = new byte[available];
//				int read = inputStream.read(mainFileArray, 0, available);
			} else if (fileName.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
				InputStream inputStream = zipFile2.getInputStream(nextElement);
				accessNumFileArray = IOUtils.toByteArray(inputStream);
//				int available = inputStream.available();
//				accessNumFileArray = new byte[available];
//				int read = inputStream.read(accessNumFileArray, 0, available);
			}
		}
		
		zipFile2.close();
		return Pair.of(mainFileArray, accessNumFileArray);
		
	}

	@Override
	public Pair<List<String>, List<String>> getPhylogeneticTreeDataInformation() {
		List<String> mainData = null;
		List<String> accStrings = null;
		try (ZipFile zipFile2 = new ZipFile(zipFile)) {

			Enumeration<? extends ZipEntry> entries = zipFile2.entries();
			while (entries.hasMoreElements()) {
				ZipEntry nextElement = entries.nextElement();
				String fileName = nextElement.getName();
				if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
					mainData = getEnteryContents(zipFile2, nextElement);
				} else if (fileName.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
					accStrings = getEnteryContents(zipFile2, nextElement);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}

		return Pair.of(mainData, accStrings);
	}
	
	@Override
	public List<String> getJsonContentAAMutAcce() {
		return getSpecificEnteryInZipFile(NeededResource4SARSCov2.JSONFILENAME_AAMUTACCE);
	}
	
	@Override
	public List<String> getJsonContentFirstSub() {
		return getSpecificEnteryInZipFile(NeededResource4SARSCov2.JSONFILENAME_FIRSTSUB);
	}
	
	@Override
	public List<String> getJsonContentSelection() {
		return getSpecificEnteryInZipFile(NeededResource4SARSCov2.JSONFILENAME_SELEC);
	}
	
	
	private List<String> getSpecificEnteryInZipFile(String neededPrefixFile) {
		List<String> ret = Collections.emptyList();
		try (ZipFile zipFile2 = new ZipFile(zipFile)) {

			Enumeration<? extends ZipEntry> entries = zipFile2.entries();
			while (entries.hasMoreElements()) {
				ZipEntry nextElement = entries.nextElement();
				String fileName = nextElement.getName();
				if (fileName.startsWith(neededPrefixFile)) {
					ret = getEnteryContents(zipFile2, nextElement);
					break;
				} 
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return ret;
	}

	private List<String> getEnteryContents(ZipFile zipFile2, ZipEntry nextElement) throws IOException {
		List<String> ret = null;

		String name = nextElement.getName();
		InputStream inputStream = zipFile2.getInputStream(nextElement);
		if (name.endsWith(zipSuffixString)) {
			File tempFile = File.createTempFile("tempFile", "zip");

			FileOutputStream tempOut = new FileOutputStream(tempFile);
			IOUtils.copy(inputStream, tempOut);
			inputStream.close();
			IOUtils.closeQuietly(tempOut);

			ZipFile innerZipFile = new ZipFile(tempFile);
			Enumeration<? extends ZipEntry> entries = innerZipFile.entries();
			ZipEntry firstContent = entries.nextElement();
			InputStream inputStreamInner = innerZipFile.getInputStream(firstContent);
			ret = IOUtils.readLines(inputStreamInner);
			innerZipFile.close();
		} else {
			ret = IOUtils.readLines(inputStream);
			inputStream.close();
		}
		
		return ret;
	}

	

}
