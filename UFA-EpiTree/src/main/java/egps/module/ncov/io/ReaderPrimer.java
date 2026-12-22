package egps.module.ncov.io;

import java.util.ArrayList;
import java.util.List;

import egps.bosscode.GetSequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.util.PrimerUtil;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 读取网络中引物文件(压缩/非压缩)
 *
 * @Author: mhl
 */
public class ReaderPrimer {
	private final int numberOfFieldsInTheFile = 7; // 文件中以空格分割后字段的数量

	public Ncov2019GenomePaintPrimerSet parse(Ncov2019GenomeDataModel dataModel) throws Exception {
		return generateNcov2019GenomePaintPrimerSet(dataModel);
	}

	public Ncov2019GenomePaintPrimerSet generateNcov2019GenomePaintPrimerSet(Ncov2019GenomeDataModel dataModel) {

		List<String> primerLines = NeededResource4SARSCov2.getPrimerLines();
		return generateNcov2019GenomePaintPrimerSet(dataModel,primerLines);
	}

	public Ncov2019GenomePaintPrimerSet generateNcov2019GenomePaintPrimerSet(Ncov2019GenomeDataModel dataModel,
			List<String> primerLines) {
		Ncov2019GenomePaintPrimerSet paintPrimerSet = new Ncov2019GenomePaintPrimerSet();
		List<Ncov2019GenomePaintPrimers> paintPrimers = new ArrayList<>();
		paintPrimerSet.setHeader(primerLines.get(0));
		int size = primerLines.size();
		for (int i = 1; i < size; i++) {
			String readLine = primerLines.get(i);
			if (readLine.trim().isEmpty()) {
				continue;
			}
			Ncov2019GenomePaintPrimers paintPrimer = new Ncov2019GenomePaintPrimers();
			String[] split = readLine.split("\t");
			if (split == null || split.length != numberOfFieldsInTheFile) {
				continue;
			}
			paintPrimer.setInstitution(split[0]);
			paintPrimer.setGene(split[1]);
			paintPrimer.setIndex(Integer.valueOf(split[2]));
			Integer fStart = Integer.valueOf(split[3]);
			Integer fEnd = Integer.valueOf(split[4]);
			Integer rStart = Integer.valueOf(split[5]);
			Integer rEnd = Integer.valueOf(split[6]);

			paintPrimer.setFStart(fStart);
			paintPrimer.setFEnd(fEnd);
			paintPrimer.setRStart(rStart);
			paintPrimer.setREnd(rEnd);

			GetSequence sequence = dataModel.getSequence();
			List<SequenceI> sequenceIS = sequence.returnDNASequence(fStart - 1, fEnd);
			sequence.ridGap(sequenceIS);
			SequenceI sequenceI = sequenceIS.get(0);
			paintPrimer.setForward(sequenceI.getSeqAsString());

			// sequence = dataModel.getSequence();
			sequenceIS = sequence.returnDNASequence(rStart - 1, rEnd);
			sequence.ridGap(sequenceIS);
			sequenceI = sequenceIS.get(0);
			String seqAsString = sequenceI.getSeqAsString();

			char[] chars = seqAsString.toCharArray();
			int length = chars.length;
			StringBuffer sb = new StringBuffer();
			for (int j = 0; j < length; j++) {
				String s = String.valueOf(chars[j]);
				sb.append(PrimerUtil.forwardPrimersToreversePrimers(s));
			}
			paintPrimer.setReverse(sb.toString());
			paintPrimers.add(paintPrimer);
		}
		paintPrimerSet.setPrimers(paintPrimers);
		return paintPrimerSet;
	}

}
