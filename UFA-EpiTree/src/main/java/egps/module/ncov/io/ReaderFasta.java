package egps.module.ncov.io;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import egps.module.msaoperator.alignment.sequence.BasicSequenceData;
import egps.module.msaoperator.alignment.sequence.Sequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 读取网络中fast文件(压缩/非压缩)
 *
 * @Author: mhl
 * @Date Created on: 2020-05-25 12:51
 */
public class ReaderFasta {

	private List<String> seqNames = new ArrayList<>();
	private List<String> sequences = new ArrayList<>();
	private List<SequenceI> seqElements;

	public void parse() throws Exception {
		processReader();
		int len = sequences.size();
		seqElements = new ArrayList<>(30);
		for (int i = 0; i < len; i++) {
			seqElements.add(new Sequence(seqNames.get(i), sequences.get(i)));
		}
	}

	public void processReader() throws IOException {
		LinkedHashMap<String, String> dnaSequences = readFastaZIPSequence();
		for (Map.Entry<String, String> entry : dnaSequences.entrySet()) {
			String key = entry.getKey();
			seqNames.add(key.trim());
			sequences.add(entry.getValue().toUpperCase());
		}
	}

	private LinkedHashMap<String, String> readFastaZIPSequence() throws IOException {
		return EGPSFastaReader.readFastaSequence(NeededResource4SARSCov2.getSixFastaSequences());
	}


	public BasicSequenceData getSeqElements() {
		return new BasicSequenceData(seqElements);
	}
}
