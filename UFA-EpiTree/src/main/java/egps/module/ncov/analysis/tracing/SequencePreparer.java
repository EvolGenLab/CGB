package egps.module.ncov.analysis.tracing;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.io.FileUtils;

import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

public class SequencePreparer {

	public static final String TEMP_FASTA_FILE = "config/temp_fasta_file_for_mafft.fasta";
	String refGenomeSequence = new BasicNeedDataObtainer().getRefGenomeSequence();

	public String getReferenceGenomeSequence() {
		return refGenomeSequence;
	}

	public void mergeTheFile(File file) throws IOException {

		File tempFile = new File(TEMP_FASTA_FILE);

		String referenceGenomeId = NeededResource4SARSCov2.REFERENCE_GENOME_ID;
		List<String> asList = Arrays.asList(">" + referenceGenomeId, refGenomeSequence);
		FileUtils.writeLines(tempFile, asList);

		/** 去掉原来序列所有的gap */
		String replaceAll = FileUtils.readFileToString(file).replaceAll("-", "");
		FileUtils.writeStringToFile(tempFile, replaceAll, true);
	}

}
