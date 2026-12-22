package egps.module.ncov.calculator;

import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;

/**
 * 通过计算每个Track的位置信息,进行绘制
 *
 * @param <T> 绘制界面返回的具体模块的类型
 * @author mhl
 */
public interface LocationCalculator<T> {
    int BLINKLEFTSPACELENGTH = 150;//左侧空白区宽度
    //int BLINKRIGHTSPACELENGTH = BLINKLEFTSPACELENGTH / 2;
    int BLINKRIGHTSPACELENGTH = 30;
    int BLINKTOPSPACELENGTH = 20;
    String GENOMESTRUCTURE = "Show/Hide genome structure";
    String KEYDOMAINS = "Show/Hide key domains";
    String SNPFREQUENCY = "Show/Hide SNP frequency";
    String COVSEQIDENTITY = "Show/Hide CoV seq identity";
    String COVALIGNMENT = "Show/Hide CoV alignment";
    String PRIMERSETS = "Show/Hide primer sets";
    String GENOMESTRUCTURETRACK = "Genome struct";
    String KEYDOMAINSTRACK = "Key domains";
    String SNPFREQUENCYTRACK = "Allele freq";
    String COVSEQIDENTITYTRACK = "Seq similarity";
    String COVALIGNMENTTRACK = "CoV alignment";
    String PRIMERSETSTRACK = "Primer sets";


    T calculatePaintingLocations(Ncov2019GenomeDrawProperties drawProperties, Ncov2019GenomeDataModel dataModel,
                                 int width, int height);

}
