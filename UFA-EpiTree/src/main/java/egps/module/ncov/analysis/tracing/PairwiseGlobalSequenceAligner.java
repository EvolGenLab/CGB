package egps.module.ncov.analysis.tracing;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.multiple.seq.aligner.cli.MafftAlignerAutoMode;
import egps.plugin.unified.NeededResource4SARSCov2;

public class PairwiseGlobalSequenceAligner {

	private String refAlignedGenomeString;
	static MafftAlignerAutoMode mode;
	
	public PairwiseGlobalSequenceAligner() {
		if (mode == null) {
			initializeTheMafftAligner(Optional.empty());
			System.err.println("Warnings: you have not provides the software path, use default.");
			System.err.println("Class: " + this.getClass());
		}
	}
	
	public static void initializeTheMafftAligner(Optional<String> softwarePath) {
		if (softwarePath.isPresent()) {
			mode = new MafftAlignerAutoMode(softwarePath.get());
		}else {
			mode = new MafftAlignerAutoMode();
		}
	}

	public List<TwoTuple<String, String>> alignAndGetResults(File inputFile) {
		List<TwoTuple<String, String>> sequences = new ArrayList<>();

		try {
			mode.getAlignment(SequencePreparer.TEMP_FASTA_FILE);
		} catch (Exception e) {
			e.printStackTrace();
		}
		List<String> seqNames = mode.getSeqNames();
		List<String> sequences2 = mode.getSequences();
		

		int size = seqNames.size();
		for (int i = 0; i < size; i++) {

			String seqName = seqNames.get(i);
			String seq = sequences2.get(i);

			if (seqName.startsWith(NeededResource4SARSCov2.REFERENCE_GENOME_ID)) {
				refAlignedGenomeString = seq;
			}else {
				TwoTuple<String, String> twoTuple = new TwoTuple<>(seqName, seq);
				sequences.add(twoTuple);
			}
		}

		return sequences;
	}

	public String getRefAlignedGenomeString() {
		return refAlignedGenomeString;
	}
}
