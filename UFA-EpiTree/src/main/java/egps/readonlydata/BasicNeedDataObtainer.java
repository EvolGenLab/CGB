package egps.readonlydata;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.EGPSFileUtil;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.calculator.translation.CDSRecord;

/**
 * 现在基本要获取的信息包括，基因组，祖先序列，病毒的cds。
 * 
 * @title ObtainData
 * @createdDate 2020-10-17 16:53
 * @lastModifiedDate 2020-10-17 16:53
 * @author "yudalang"
 * @since 1.7
 * 
 */
public class BasicNeedDataObtainer {

	private String genomeString;

	public String getRefGenomeSequence() {

		genomeString = null;
		try {
			LinkedHashMap<String, String> readFastaSequence = EGPSFastaReader
					.readFastaSequence(BasicNeedDataObtainer.class.getResourceAsStream("NC_045512.fasta"));
			genomeString = readFastaSequence.entrySet().iterator().next().getValue();

		} catch (IOException e) {
			System.err.println("This is an internal error!");
			e.printStackTrace();
		}

		return genomeString;
	}
	
	public String getRefGenomeSequence(int startPos, int endPos) {
		return getRefGenomeSequence().substring(startPos - 1, endPos);
	}
	
	public String getCountriesJSONString() {
		
		String ret = null;
		try {
			ret = EGPSFileUtil.getContentFromInputStreamAsString(getClass().getResourceAsStream("countries.json"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return ret;
	}
	public String getProvnceAbbrJSONString() {
		
		String ret = null;
		try {
			ret = EGPSFileUtil.getContentFromInputStreamAsString(getClass().getResourceAsStream("Province_abbreviate.json"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return ret;
	}

	public Map<Float, String> getAncestorStates() {
		if (genomeString == null) {
			getRefGenomeSequence();
		}
		
		Map<Float, String> ancestorStates = new HashMap<>(30000);
		int length = genomeString.length();
		for (int i = 0; i < length; i++) {
			ancestorStates.put(new Float(i + 1), String.valueOf(genomeString.charAt(i)));
		}

		// 现在我们认为参考基因组就是祖先序列所以没有必要处理了。

		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("ancestor.tsv"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		for (String string : lines) {
			if (string.startsWith("#")) {
				continue;
			}
			String trimmedStr = string.trim();
			String[] split = trimmedStr.split("\t");
			Float position = new Float(split[0]);
			String stateString = split[1];
			ancestorStates.put(position, stateString);
		}

		return ancestorStates;
	}
	
	
	public List<String> getLineageTypeContents() {
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("LinageType.txt"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lines;
	}
	
	
	public List<String> getReferenceGenomeInfor() {
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("refGenomeInfor.txt"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lines;
	}
	public List<String> getKeyDomainsInfor() {
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("key_domains.txt"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lines;
	}
	public List<String> getPrimersInfor() {
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("primers.txt"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lines;
	}
	public List<String> getAlignedtSixFastaSequences() {
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("aligned.6.virus.refined.fas"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lines;
	}
	
	public List<CDSRecord> getCDSRecords() {
		List<CDSRecord> ret = new ArrayList<>();
		
		List<String> lines = null;
		try {
			lines = EGPSFileUtil.getContentFromInputStreamAsLines(getClass().getResourceAsStream("nCov19_cds.txt"));
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		int size = lines.size();
		for (int i = 1; i < size; i++) {
			String string = lines.get(i);
			if (string.startsWith("#")) {
				continue;
			}
			
			String[] split = string.split("\t");
			CDSRecord cdsRecord = new CDSRecord();
			cdsRecord.setName(split[0]);
			String[] positionString = split[1].split(",");
			
			List<TwoTuple<Integer, Integer>> regionOfCDS = new ArrayList<>();
			for (String string2 : positionString) {
				String[] split2 = string2.split("\\.\\.");
				TwoTuple<Integer, Integer> t = new TwoTuple<>(
						Integer.parseInt(split2[0]),Integer.parseInt(split2[1]));
				regionOfCDS.add(t);
			}
			
			cdsRecord.setRegionOfCDS(regionOfCDS);
			ret.add(cdsRecord);
		}
		
		return ret;
	}
	
	public Image getOutgroupImage() {
		InputStream resourceAsStream = getClass().getResourceAsStream("pangolin_bat_virus.png");
		BufferedImage ret = null;
		try {
			ret = ImageIO.read(resourceAsStream);
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return ret;
	}
	
	
	
	public static void main(String[] args) {
		String refGenomeSequence = new BasicNeedDataObtainer().getRefGenomeSequence();
		int start = 120; int end = 120;
		System.out.println(refGenomeSequence.substring(start - 1, end));
	}

}
