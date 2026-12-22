package egps.module.ncov.io;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.plugin.unified.NeededResource4SARSCov2;

public class BulkyXZDataReader extends CompressedFileReader {

	private File zipFile;

	public void setZipFile(String path) {
		this.zipFile = new File(path);

	}

	@Override
	public Pair<List<String>, List<String>> getPhylogeneticTreeDataInformation() throws IOException {
		List<String> mainData = null;
		List<String> accStrings = null;

		TarArchiveInputStream fin = new TarArchiveInputStream(
				new XZCompressorInputStream(new FileInputStream(zipFile)));
		TarArchiveEntry entry;
		// 将 tar 文件解压到 extractPath 目录下
		while ((entry = fin.getNextTarEntry()) != null) {
			if (entry.isDirectory()) {
				continue;
			}
			String fileName = entry.getName();
			if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
				mainData = IOUtils.readLines(fin);
			} else if (fileName.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
				accStrings = IOUtils.readLines(fin);
			}
		}

		return Pair.of(mainData, accStrings);
	}

	@Override
	public Pair<byte[], byte[]> getPhylogeneticTreeDataInformationArray() throws IOException {
		byte[] mainFileArray = null;
		byte[] accessNumFileArray = null;

		TarArchiveInputStream fin = new TarArchiveInputStream(
				new XZCompressorInputStream(new FileInputStream(zipFile)));
		TarArchiveEntry entry;
		// 将 tar 文件解压到 extractPath 目录下
		while ((entry = fin.getNextTarEntry()) != null) {
			if (entry.isDirectory()) {
				continue;
			}
			String fileName = entry.getName();
			int available = (int) entry.getSize();
			if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
				mainFileArray = IOUtils.toByteArray(fin,available);
//				int available = fin.available();
//				mainFileArray = new byte[available];
//				int read = fin.read(mainFileArray, 0, available);
			} else if (fileName.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
				accessNumFileArray = IOUtils.toByteArray(fin,available);
//				int available = fin.available();
//				accessNumFileArray = new byte[available];
//				int read = fin.read(accessNumFileArray, 0, available);
			}
		}

		return Pair.of(mainFileArray, accessNumFileArray);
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
		try (TarArchiveInputStream fin = new TarArchiveInputStream(
				new XZCompressorInputStream(new FileInputStream(zipFile)))) {

			TarArchiveEntry entry;
			// 将 tar 文件解压到 extractPath 目录下
			while ((entry = fin.getNextTarEntry()) != null) {
				if (entry.isDirectory()) {
					continue;
				}
				String fileName = entry.getName();
				if (fileName.startsWith(neededPrefixFile)) {
					ret = IOUtils.readLines(fin);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return ret;
	}

}
