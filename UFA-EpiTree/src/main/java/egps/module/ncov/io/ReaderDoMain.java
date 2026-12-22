package egps.module.ncov.io;

import java.util.ArrayList;
import java.util.List;

import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 读取domain文件(压缩/非压缩)
 *
 * @Author: mhl
 */
public class ReaderDoMain {

	public Ncov2019GenomePaintElementModelItem parse() throws Exception {
		return parseWithLocalFile();
	}


	/**
	 * 读取本地文件,非压缩形式的
	 *
	 * @Author: mhl
	 * @Date Created on: 2020-07-03 10:26
	 */
	public Ncov2019GenomePaintElementModelItem parseWithLocalFile() throws Exception {
		StringBuilder stringBuilder = new StringBuilder();
		List<String> domainInforStrings = NeededResource4SARSCov2.getDomainInforStrings();

		domainInforStrings.forEach(line -> {
			stringBuilder.append(line).append("\n");
		});

		Ncov2019GenomePaintElementModelItem ncov2019GenomePaintElementModelItem = generateNcov2019GenomeElementModels(
				stringBuilder.toString());

		return ncov2019GenomePaintElementModelItem;
	}

	public Ncov2019GenomePaintElementModelItem generateNcov2019GenomeElementModels(String text) throws Exception {
		Ncov2019GenomePaintElementModelItem ncov2019GenomePaintElementModelItem = new Ncov2019GenomePaintElementModelItem();
		List<Ncov2019GenomePaintElement> genomeElementModels = new ArrayList<>();
		String[] splits = text.split("\n");
		ncov2019GenomePaintElementModelItem.setHeader(splits[0]);
		for (int i = 1; i < splits.length; i++) {
			String readLine = splits[i];
			if ("".equals(readLine.trim())) {
				continue;
			}
			String[] split = readLine.split("\t");
			if (split.length != 9) {
				continue;
			}
			try {
				Ncov2019GenomePaintElement genomeElementModel = new Ncov2019GenomePaintElement();
				genomeElementModel.setName(split[0]);
				genomeElementModel.setGene(split[1]);
				genomeElementModel.setAa_start(Integer.parseInt(split[2]));
				genomeElementModel.setAa_end(Integer.parseInt(split[3]));
				genomeElementModel.setNt_start(Integer.parseInt(split[4]));
				genomeElementModel.setNt_end(Integer.parseInt(split[5]));
				genomeElementModel.setPfam_IdOrCDD_Id(split[6]);
				genomeElementModel.setNote(split[7]);
				genomeElementModel.setWebsite(split[8]);
				genomeElementModels.add(genomeElementModel);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		ncov2019GenomePaintElementModelItem.setGenomeElementModels(genomeElementModels);
		return ncov2019GenomePaintElementModelItem;
	}
}
