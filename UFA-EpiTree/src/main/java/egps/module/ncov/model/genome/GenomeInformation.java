package egps.module.ncov.model.genome;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 从网页中获取数据,同时进行封装
 */
public class GenomeInformation {

    ORFInformation[] orfInformations;
    public static int GENOME_SIZE = 29903;
    public static int TRIMMED_ANALYSIS_GENOME_SIZE = 29800 - 100 + 1;
    String genomeAccessionNumber = "MN908947";
    String annotation = "Severe acute respiratory syndrome coronavirus 2 isolate Wuhan-Hu-1| complete genome|China|Homo sapiens|Severe acute respiratory syndrome-related coronavirus|complete";


    public ORFInformation[] getOrfInformations() {
        return orfInformations;
    }

    public void setOrfInformations(ORFInformation[] orfInformations) {
        this.orfInformations = orfInformations;
    }

    public int getGENOME_SIZE() {
        return GENOME_SIZE;
    }

    public void setGENOME_SIZE(int genomeSize) {
        this.GENOME_SIZE = genomeSize;
    }

    public String getGenomeAccessionNumber() {
        return genomeAccessionNumber;
    }

    public void setGenomeAccessionNumber(String genomeAccessionNumber) {
        this.genomeAccessionNumber = genomeAccessionNumber;
    }

    public String getAnnotation() {
        return annotation;
    }

    public void setAnnotation(String annotation) {
        this.annotation = annotation;
    }

    public static GenomeInformation obtaionADefaultVirusGenomeInformation() throws IOException {
        List<ORFInformation> list = new ArrayList<ORFInformation>();
        
        List<String> referenceGemoneInfor = NeededResource4SARSCov2.getReferenceGemoneInfor();
        Iterator<String> iterator = referenceGemoneInfor.iterator();
        //第一行不用
        iterator.next();
        while (iterator.hasNext()) {
            String[] splitStrings = iterator.next().split("\t");
            ORFInformation geneInfor = new ORFInformation();
            geneInfor.setGeneName(splitStrings[0]);
            geneInfor.setStartPos(Integer.parseInt(splitStrings[1]));
            geneInfor.setEndPos(Integer.parseInt(splitStrings[2]));
            geneInfor.setColor(getColor(splitStrings[3]));
            list.add(geneInfor);
        }
        
        
        ORFInformation[] results = list.toArray(new ORFInformation[]{});
        GenomeInformation genomeInformation = new GenomeInformation();
        genomeInformation.setOrfInformations(results);
        return genomeInformation;
    }


    private static Color getColor(String string) {
        String[] split = string.split(",");
        int r = Integer.parseInt(split[0]);
        int g = Integer.parseInt(split[1]);
        int b = Integer.parseInt(split[2]);

        return new Color(r, g, b);
    }

    public static void main(String[] args) throws IOException {
        GenomeInformation tt = GenomeInformation.obtaionADefaultVirusGenomeInformation();
        System.out.println(Arrays.toString(tt.getOrfInformations()));
    }

	public static double getTotalAnalysisGenomeSize() {
		return TRIMMED_ANALYSIS_GENOME_SIZE;
	}

}
