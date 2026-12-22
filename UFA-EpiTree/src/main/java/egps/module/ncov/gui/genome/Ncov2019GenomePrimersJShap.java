package egps.module.ncov.gui.genome;

import java.awt.geom.Rectangle2D;
import java.util.List;

import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimersNucleotide;

public class Ncov2019GenomePrimersJShap extends Ncov2019GenomeJShap {

    private Ncov2019GenomePrimers primers;

    public Ncov2019GenomePrimersJShap(Ncov2019GenomePrimers primers) {

        this.primers = primers;
    }

    @Override
    public boolean contains(double x, double y) {

        Ncov2019GenomePaintPrimerSet primerSet = primers.getPrimerSet();
        if (primerSet == null) {
            return false;
        }
        Rectangle2D.Double rect = new Rectangle2D.Double();
        List<Ncov2019GenomePaintPrimers> primers = primerSet.getPrimers();


        for (Ncov2019GenomePaintPrimers primer : primers) {
            if (primer.isReferencePrimers()) {
                continue;
            }
            List<Ncov2019GenomePaintPrimersNucleotide> forwardPrimersNucleotides = primer.getForwardPrimersNucleotides();

            for (Ncov2019GenomePaintPrimersNucleotide forwardPrimersNucleotide : forwardPrimersNucleotides) {
                rect.setRect(forwardPrimersNucleotide.getX(), forwardPrimersNucleotide.getY(), forwardPrimersNucleotide.getW(), forwardPrimersNucleotide.getH());
                if (rect.contains(x, y)) {
                    StringBuffer sb = new StringBuffer();
                    String institution = primer.getInstitution();
                    sb.append("Institution: ").append(institution).append("<br>");
                    String gene = primer.getGene();
                    sb.append("Target gene: ").append(gene).append("<br>");
                    String forward = primer.getForward();
                    sb.append("Forward primer: 5’-").append(forward).append("-3’").append("<br>");

                    String reverse = primer.getReverse();
                    sb.append("Reverse primer: 5’-").append(strReverseWithXor(reverse)).append("-3’").append("<br>");

                    int size = primer.getREnd() - primer.getFStart() + 1;
                    sb.append("PCR product size: ").append(size);
                    //  toolTip = sb.toString();
                    toolTip = sb.toString();
                    return true;
                }
            }
        }

        return false;
    }

    public static String strReverseWithXor(String string) {
        if (string == null || string.length() == 0) return string;
        char[] array = string.toCharArray();
        int length = string.length() - 1;
        for (int i = 0; i < length; i++, length--) {
            array[i] ^= array[length];
            array[length] ^= array[i];
            array[i] ^= array[length];
        }
        return new String(array);
    }
}
