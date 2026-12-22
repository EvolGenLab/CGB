package egps.module.ncov.model.genome;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 用于病毒的每个block位置信息封装
 */
public class VirusStrainsInfo {

    public String[] geneNames;
    public Integer[] startPoses; // inclusive
    public Integer[] endPoses; // inclusive
    public Integer[] listOfNucleotideUsedTwice; // 1-based
    public Color[] colors;

    public VirusStrainsInfo() {
        try {
            GenomeInformation tt = GenomeInformation.obtaionADefaultVirusGenomeInformation();
            ORFInformation[] orfInformations = tt.getOrfInformations();
            ArrayList<String> geneNames = new ArrayList<>();
            ArrayList<Integer> startPoses = new ArrayList<>();
            ArrayList<Integer> endPoses = new ArrayList<>();
            ArrayList<Color> colors = new ArrayList<>();
            ArrayList<Integer> listOfNucleotideUsedTwice = new ArrayList<>();
            int tempIndex = -1;
            int preEndPos = -1;
            for (ORFInformation orfInformation : orfInformations) {
                geneNames.add(orfInformation.getGeneName());
                int startPos = orfInformation.getStartPos();
                startPoses.add(startPos);
                int endPos = orfInformation.getEndPos();
                endPoses.add(endPos);
                colors.add(orfInformation.getColor());
                if (preEndPos > startPos) {
                    listOfNucleotideUsedTwice.add(startPos);
                    preEndPos = endPos;
                    continue;
                }
                listOfNucleotideUsedTwice.add(tempIndex);
                preEndPos = endPos;
            }
            this.geneNames = geneNames.toArray(new String[]{});
            this.startPoses = startPoses.toArray(new Integer[]{});
            this.endPoses = endPoses.toArray(new Integer[]{});
            this.colors = colors.toArray(new Color[]{});
            this.listOfNucleotideUsedTwice = listOfNucleotideUsedTwice.toArray(new Integer[]{});
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 通过位置获取改区域的颜色信息
     */
    public Color getColorByPosition(int pos) {
        for (int i = 0; i < startPoses.length; i++) {
            int start = startPoses[i];
            int end = endPoses[i];
            if (pos >= start && pos <= end) {
                return colors[i];
            }
        }
        return Color.black;
    }

    /**
     * 计算排除block位置之外的信息
     */
    public List<Integer[]> calculateBlank(int dataLength) {

        ArrayList<Integer[]> blanks = new ArrayList<>();

        ArrayList<Integer> blankStartPos = new ArrayList<>();
        ArrayList<Integer> blankEndPos = new ArrayList<>();

        for (int i = 0; i < startPoses.length; i++) {

            if (i == 0) {
                blankStartPos.add(0);
                blankEndPos.add(startPoses[i]);
            } else {
                if (i == startPoses.length - 1) {
                    blankStartPos.add(endPoses[i]);
                    blankEndPos.add(dataLength);
                } else {
                    if (startPoses[i + 1] > endPoses[i]) {
                        blankStartPos.add(endPoses[i]);
                        blankEndPos.add(startPoses[i + 1]);
                    }
                }
            }
        }

        Integer[] blankStartIntegers = blankStartPos.toArray(new Integer[blankStartPos.size()]);
        Integer[] blankendIntegers = blankEndPos.toArray(new Integer[blankStartPos.size()]);

        blanks.add(blankStartIntegers);
        blanks.add(blankendIntegers);
        return blanks;
    }

    public static void main(String[] args) {
        VirusStrainsInfo virusStrainsInfo = new VirusStrainsInfo();
        int length = virusStrainsInfo.geneNames.length;
        for (int i = 0; i < length; i++) {
            String ss = virusStrainsInfo.geneNames[i] + "\t" + virusStrainsInfo.startPoses[i] + "\t" + virusStrainsInfo.endPoses[i] + "\t" + getSS(virusStrainsInfo.colors[i]);
            System.out.println(ss);
        }
    }

    private static String getSS(Color color) {
        return color.getRed() + "," + color.getGreen() + "," + color.getBlue();
    }

	public String[] getGeneNames() {
		return geneNames;
	}

	public void setGeneNames(String[] geneNames) {
		this.geneNames = geneNames;
	}

	public Integer[] getStartPoses() {
		return startPoses;
	}

	public void setStartPoses(Integer[] startPoses) {
		this.startPoses = startPoses;
	}

	public Integer[] getEndPoses() {
		return endPoses;
	}

	public void setEndPoses(Integer[] endPoses) {
		this.endPoses = endPoses;
	}

	public Integer[] getListOfNucleotideUsedTwice() {
		return listOfNucleotideUsedTwice;
	}

	public void setListOfNucleotideUsedTwice(Integer[] listOfNucleotideUsedTwice) {
		this.listOfNucleotideUsedTwice = listOfNucleotideUsedTwice;
	}

	public Color[] getColors() {
		return colors;
	}

	public void setColors(Color[] colors) {
		this.colors = colors;
	}
    
    
}
