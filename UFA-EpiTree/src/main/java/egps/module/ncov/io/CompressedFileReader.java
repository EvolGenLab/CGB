package egps.module.ncov.io;

import java.io.IOException;
import java.util.List;

import org.apache.commons.lang3.tuple.Pair;

public abstract class CompressedFileReader {

	public abstract void setZipFile(String path);

	public abstract Pair<List<String>, List<String>> getPhylogeneticTreeDataInformation() throws IOException;
	public abstract Pair<byte[], byte[]> getPhylogeneticTreeDataInformationArray() throws IOException;

	public abstract List<String> getJsonContentAAMutAcce();

	public abstract List<String> getJsonContentFirstSub();

	public abstract List<String> getJsonContentSelection();

}
