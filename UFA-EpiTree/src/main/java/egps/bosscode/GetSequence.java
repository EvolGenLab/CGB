package egps.bosscode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import egps.module.geneticcodes.GeneticCode;
import egps.module.geneticcodes.codeTables.TheBacterialPlantPlastidCode;
import egps.module.msaoperator.alignment.sequence.BasicSequenceData;
import egps.module.msaoperator.alignment.sequence.Sequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.msaoperator.io.seqFormat.parser.FastaParser;
import egps.module.ncov.io.ReaderFasta;

public class GetSequence {
    private final int[] CDSStarts = {266, 13468, 266, 21563, 25393, 26245, 26523, 27202, 27394, 27756, 27894, 28274, 29558};
    private final int[] CDSEnds = {13468, 21555, 13483, 25384, 26220, 26472, 27191, 27387, 27759, 27887, 28259, 29533, 29674};
    private final String[] CDSNames = {"ORF1a", "ORF1b", "ORF1a", "S", "ORF3a", "E", "M", "ORF6", "ORF7a", "ORF7b", "ORF8", "N", "ORF10"};
    //  private final String alignmentFile = "config/bioData/aligned.6.virus.refined.fas";
    private SequenceI refSequence = null;
    private List<SequenceI> altSequence = new ArrayList<>();
    private int[] bothEndsCodonLack = new int[2]; // save some bases
    private int[] bothSecondEndsCodonLack = new int[2];

    private List<Integer> gapPos = new ArrayList<>();
    private List<List<Character>> gapBase = new ArrayList<>();

    private List<List<SequenceI>> proteinSeq = new ArrayList<>();

    private PositionConvertor positionConvertor = new PositionConvertor();
    


    public int[] getBothEndsCodonLack() {
        return bothEndsCodonLack;
    }

    public int[] getBothSecondEndsCodonLack() {
        return bothSecondEndsCodonLack;
    }

    private void alignmentReader(boolean ifLocalData,File alignmentFile) throws Exception {

    	BasicSequenceData basicSequenceData = null;
        
        if (ifLocalData) {
          
          FastaParser fastaParser = new FastaParser(alignmentFile);
          fastaParser.parse();
          basicSequenceData = fastaParser.getSeqElements();
		}else {
			ReaderFasta readerFaster = new ReaderFasta();
	        readerFaster.parse();
	        basicSequenceData = readerFaster.getSeqElements();
		}


        List<SequenceI> sequences = basicSequenceData.getDataSequences();
        refSequence = sequences.get(0);
        sequences.remove(0);
        altSequence = sequences;
        positionConvertor.setData(altSequence, refSequence);
    }

    private String translateSeq(String seqString) {
        char[] sequence = seqString.toCharArray();
        List<Character> proteinSeq = new ArrayList<>();
        GeneticCode geneticCode = new TheBacterialPlantPlastidCode();
        boolean hasEnd = false;
        // There is no 2-base-length block in our data. If your data has 2-base-length block,
        // you can't use this algorithm.
        for (int i = 0; i < sequence.length - 2; ) {
//            System.out.println(i);

            char base;
            char[] codon = new char[3];
            if (hasEnd) {
                base = '-';
            } else {
                if (sequence[i] != '-') {
                    codon[0] = sequence[i];
                    if (sequence[i + 1] != '-') {
                        codon[1] = sequence[i + 1];
                        if (sequence[i + 2] != '-') {
                            codon[2] = sequence[i + 2];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                        } else {
                            int gapIndex = skipGap(sequence, i + 3, 1);
                            if (gapIndex == -1) {
                                break;
                            }
                            codon[2] = sequence[gapIndex];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                            sequence[gapIndex] = '-';
                        }
                    } else {
                        if (sequence[i + 2] != '-') {
                            int baseIndex = skipBase(sequence, i + 3);
                            for (int j = i + 1; j < baseIndex - 1; j++) {
                                sequence[j] = sequence[j + 1];
                            }
                            sequence[baseIndex - 1] = '-';
                            codon[1] = sequence[i + 1];
                            codon[2] = sequence[i + 2];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                        } else {
                            int gapIndex = skipGap(sequence, i + 3, 2);
                            if (gapIndex == -1) {
                                break;
                            }
                            codon[1] = sequence[gapIndex - 1];
                            codon[2] = sequence[gapIndex];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                            sequence[gapIndex - 1] = '-';
                            sequence[gapIndex] = '-';
                        }
                    }
                } else {
                    if (sequence[i + 1] != '-') {
                        if (sequence[i + 2] != '-') {
                            int baseIndex = skipBase(sequence, i + 3);
                            for (int j = i; j < baseIndex - 1; j++) {
                                sequence[j] = sequence[j + 1];
                            }
                            sequence[baseIndex - 1] = '-';
                            codon[0] = sequence[i];
                            codon[1] = sequence[i + 1];
                            codon[2] = sequence[i + 2];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                        } else {
                            throw new IllegalArgumentException(); // impossible for our data
                        }
                    } else {
                        if (sequence[i + 2] != '-') {
                            int baseIndex = skipBase(sequence, i + 3);
                            for (int j = i; j < baseIndex - 2; j++) {
                                sequence[j] = sequence[j + 2];
                            }
                            sequence[baseIndex - 2] = '-';
                            sequence[baseIndex - 1] = '-';
                            codon[0] = sequence[i];
                            codon[1] = sequence[i + 1];
                            codon[2] = sequence[i + 2];
                            base = geneticCode.translateNotConsiderOther(String.valueOf(codon)).charAt(0);
                        } else {
                            codon[0] = '-';
                            codon[1] = '-';
                            codon[2] = '-';
                            base = '-';
                        }
                    }
                }
            }

//            System.out.print(String.valueOf(codon));
            proteinSeq.add(base);
            if (base == '*') {
                hasEnd = true;
            }
            i = i + 3;
        }

//        System.out.println();
        StringBuilder str = new StringBuilder();
        for (Character character : proteinSeq) {
            str.append(character);
        }
//        System.out.println(str.length());
        return str.toString();
    }

    private int skipGap(char[] seq, int start, int numOfSkippedGap) {
        int posOfEndGap = -1;
        int count = 0;
        for (int i = start; i < seq.length; i++) {
            if (seq[i] != '-') {
                posOfEndGap = i;
                count++;
                if (count == numOfSkippedGap) {
                    break;
                }
            }
        }
        return posOfEndGap;
    }

    private int skipBase(char[] seq, int start) {
        int posOfEndBase = -1;
        for (int i = start; i < seq.length; i++) {
            if (seq[i] == '-') {
                posOfEndBase = i;
                break;
            }
        }
        if (posOfEndBase == -1) {
            posOfEndBase = seq.length;
        }
        return posOfEndBase;
    }

    // start and end are 0 based.
    public List<SequenceI> returnDNASequence(int start, int end) {
        List<SequenceI> returnedSeq = new ArrayList<>();

        int alignStart = positionConvertor.convertRefGenomePos2AlignPos(start);
        int alignEnd = positionConvertor.convertRefGenomePos2AlignPos(end - 1);
//        int alignStart2 = convertRefPos2AlignedPos(start, refSequence); // 0 based
//        int alignEnd2 = convertRefPos2AlignedPos(end, refSequence); // 0 based open
//        System.out.println(alignStart);
//        System.out.println(alignEnd);
//        System.out.println(alignStart2);
//        System.out.println(alignEnd2);
//        System.out.println();

        SequenceI refSeq = new Sequence(refSequence.getSeqName(), refSequence.getSeqAsString(alignStart, alignEnd + 1));
        refSeq.setStartRes(start);
        refSeq.setEndRes(end);
        returnedSeq.add(refSeq);

        for (int i = 0; i < altSequence.size(); i++) {
            SequenceI altSeq = new Sequence(altSequence.get(i).getSeqName(), altSequence.get(i).getSeqAsString(alignStart, alignEnd + 1));
            altSeq.setStartRes(start);
            altSeq.setEndRes(end);
            returnedSeq.add(altSeq);
        }


        return returnedSeq;
    }

    /*private int excludeExtraCodonEnd(int start, int end) {
        int usedEnd = -1;

        if ((end - start) % 3 == 0) {
            usedEnd = end;
        } else if ((end - start) % 3 == 1) {
            usedEnd = end - 1;
        } else {
            usedEnd = end - 2;
        }
        return usedEnd;
    }*/

    private int excludeExtraCodonEnd(int end, TranslatedRegion[] tR) {
        int usedEnd = end;
        boolean overlap = true;

        for (int i = 0; i < tR.length; i++) {
            if (end <= tR[i].endPos) {
                if ((tR[i].endPos - end) % 3 == 0) {
                    ;
                } else if ((tR[i].endPos - end) % 3 == 1) {
                    usedEnd = end + 1;
                } else {
                    usedEnd = end + 2;
                }
//                if (end > 27755 && end <= 27759 && overlap) {
//                    overlap = false;
//                    continue;
//                } else {
//                    break;
//                }
                break;
            }
        }

        return usedEnd;
    }

    private int excludeExtraCodonStart(int start, TranslatedRegion[] tR) {
        int usedStart = 265;
        boolean overlap = true;

        if (start > tR[tR.length - 1].endPos) {
            return start;
        }
        for (int i = tR.length - 1; i >= 0; i--) {
            if (tR[i].startPos == -1) {
                continue;
            }
            if (start >= tR[i].startPos) {
                if (start >= tR[i].endPos) {
                    if (tR[i + 1].startPos != -1) {
                        usedStart = tR[i + 1].startPos;
                    } else {
                        usedStart = tR[i + 2].startPos;
                    }

                    if (start >= 27755 && start < 27759 && overlap) {
                        overlap = false;
                        continue;
                    } else {
                        break;
                    }
                }
                if ((start - tR[i].startPos) % 3 == 0) {
                    usedStart = start;
                } else if ((start - tR[i].startPos) % 3 == 1) {
                    usedStart = start - 1;
                    /*if (usedStart > CDSStarts[i + 1] - 1) {
                        usedStart = CDSStarts[i + 1] - 1;
                    }*/
                } else {
                    usedStart = start - 2;
                    /*if (usedStart > CDSStarts[i + 1] - 1) {
                        usedStart = CDSStarts[i + 1] - 1;
                    }*/
                }

                if (start >= 27755 && start < 27759 && overlap) {
                    overlap = false;
                } else {
                    break;
                }
            }
        }

        return usedStart;
    }

    private List<SequenceI> writeProteinSequence(int start, int end) {
        List<SequenceI> returnedSeq = new ArrayList<>();

        int alignStart = positionConvertor.convertRefGenomePos2AlignPos(start);
        int alignEnd = positionConvertor.convertRefGenomePos2AlignPos(end - 1) + 1;

        String singleVirusSeq = translateSeq(refSequence.getSeqAsString().substring(alignStart, alignEnd));
        SequenceI singleVirus = new Sequence(refSequence.getSeqName(), singleVirusSeq);
        singleVirus.setStartRes(start);
        singleVirus.setEndRes(end);
        returnedSeq.add(singleVirus);

        for (int j = 0; j < altSequence.size(); j++) {
            singleVirusSeq = translateSeq(altSequence.get(j).getSeqAsString().substring(alignStart, alignEnd));
            singleVirus = new Sequence(altSequence.get(j).getSeqName(), singleVirusSeq);
            returnedSeq.add(singleVirus);
        }

        return returnedSeq;
    }

    private List<SequenceI> returnSingleProSeq(int startPro, int endPro, List<SequenceI> singleProSeq, int startSeq, int endSeq, int index) {
        List<SequenceI> seq = new ArrayList<>();
        PositionConvertor convertPro = new PositionConvertor();
        convertPro.setData(singleProSeq, singleProSeq.get(0));
        int startProAlign = convertPro.convertRefGenomePos2AlignPos(startPro);
        int endProAlign = convertPro.convertRefGenomePos2AlignPos(endPro - 1) + 1;

        for (SequenceI sequenceI : singleProSeq) {
            String singleVirusSeq;
            if (endProAlign < sequenceI.getSeqAsString().length()) {
                singleVirusSeq = sequenceI.getSeqAsString().substring(startProAlign, endProAlign);
            } else {
                singleVirusSeq = sequenceI.getSeqAsString().substring(startProAlign);
            }
            SequenceI singleVirus = new Sequence(sequenceI.getSeqName(), singleVirusSeq);
            singleVirus.setStartRes(startSeq);
            singleVirus.setEndRes(endSeq);
            singleVirus.setProteinName(CDSNames[index]);
//            if (concat) {
//                singleVirus.setStartPro(startPro + 4401);
//                singleVirus.setEndPro(endPro + 4401);
//            } else {
//                singleVirus.setStartPro(startPro);
//                singleVirus.setEndPro(endPro);
//            }
            singleVirus.setStartPro(startPro);
            singleVirus.setEndPro(endPro);
            seq.add(singleVirus);
        }

        return seq;
    }

    public List<List<SequenceI>> returnProteinSequence(int refStart, int refEnd) {
        List<List<SequenceI>> returnedSeq = new ArrayList<>();

        if (refStart >= 29674 || refEnd <= 265) {
            return returnedSeq;
        }

        TranslatedRegion[] tRUsed = new TranslatedRegion[CDSStarts.length];
        for (int i = 0; i < tRUsed.length; i++) {
            tRUsed[i] = new TranslatedRegion();
            tRUsed[i].startPos = CDSStarts[i] - 1; // 0 based
            tRUsed[i].endPos = CDSEnds[i];
        }

        if (refEnd <= 13483) {
            tRUsed[0].startPos = -1;
            tRUsed[0].endPos = -1;
            tRUsed[1].startPos = -1;
            tRUsed[1].endPos = -1;
        } else {
            tRUsed[2].startPos = -1;
            tRUsed[2].endPos = -1;
        }

        int start = excludeExtraCodonStart(refStart, tRUsed);
        int end = excludeExtraCodonEnd(refEnd, tRUsed);

        bothEndsCodonLack[0] = 0;
        bothEndsCodonLack[1] = 0;
        bothSecondEndsCodonLack[0] = 0;
        bothSecondEndsCodonLack[1] = 0;
        if (start == 13467 && (refStart != 13468 && refStart != 13469)) {
            start = 13465;
        }
        for (int i = 0; i < tRUsed.length; i++) {
            if (tRUsed[i].startPos == -1) {
                continue;
            }
            if (refStart >= tRUsed[i].startPos && refStart < tRUsed[i].endPos) {
                bothEndsCodonLack[0] = refStart - start;
                break;
            }
        }

        for (int i = 0; i < tRUsed.length; i++) {
            if (tRUsed[i].startPos == -1) {
                continue;
            }
            if (refEnd >= tRUsed[i].startPos && refEnd < tRUsed[i].endPos) {
                bothEndsCodonLack[1] = end - refEnd;
                break;
            }
        }

//        if (bothEndsCodonLack[0] == 1) {
//            start = start - 1;
//        } else if (bothEndsCodonLack[0] == 2) {
//            start = start - 2;
//        }
//        if (bothEndsCodonLack[1] == 1) {
//            end = end + 1;
//        } else if (bothEndsCodonLack[1] == 2) {
//            end = end + 2;
//        }

        int i = 0;
        boolean concat;
        boolean overlap = true;
        while (i < tRUsed.length) {
            if (i == 0 && (refStart == 13468 || refStart == 13469)) {
                i++;
//                bothEndsCodonLack[0] = refStart - start;
                continue;
            }
            if (i == 1) {
                concat = true;
            } else {
                concat = false;
            }
            if (end <= tRUsed[i].startPos) {
                break;
            } else if (start >= tRUsed[i].startPos && end <= tRUsed[i].endPos) {
                int startPro = (start - tRUsed[i].startPos) / 3;
                int endPro = (end - tRUsed[i].startPos) / 3;
                returnedSeq.add(returnSingleProSeq(startPro, endPro, proteinSeq.get(i), start, end, i));
                if (refEnd > 27755 && refEnd <= 27759 && overlap) {
                    i++;
                    overlap = false;
                    bothSecondEndsCodonLack[1] = bothEndsCodonLack[1];

                    if (refEnd == 27759) {
                        end = 27761;
                        bothEndsCodonLack[1] = 27761 - refEnd;
                    } else {
                        end = 27758;
                        bothEndsCodonLack[1] = 27758 - refEnd;
                    }
//                    if (end <= 27759) { //inclusive
//                        bothEndsCodonLack[1] = 27759 - refEnd;
//                        end = 27757; // exclusive
//                    } else {
//                        bothEndsCodonLack[1] = 27761 - refEnd;
//                        end = 27761;
//                    }
                } else {
                    break;
                }
            } else if (start >= tRUsed[i].endPos) {
                i++;
            } else if (start <= tRUsed[i].startPos && end <= tRUsed[i].endPos) {
                int startPro = 0;
                int endPro = (end - tRUsed[i].startPos) / 3;
                returnedSeq.add(returnSingleProSeq(startPro, endPro, proteinSeq.get(i), tRUsed[i].startPos, end, i));
                if (refEnd > 27755 && refEnd <= 27759 && overlap) {
                    i++;
                    overlap = false;
                    bothSecondEndsCodonLack[1] = bothEndsCodonLack[1];

                    if (refEnd == 27759) {
                        end = 27761;
                        bothEndsCodonLack[1] = 27761 - refEnd;
                    } else {
                        end = 27758;
                        bothEndsCodonLack[1] = 27758 - refEnd;
                    }
                } else {
                    break;
                }
            } else if (start <= tRUsed[i].startPos && end >= tRUsed[i].endPos) {
                int startPro = 0;
                int endPro = (tRUsed[i].endPos - tRUsed[i].startPos) / 3;
                if (i != 8 || (refStart != 27759 && refStart != 27760)) {
                    returnedSeq.add(returnSingleProSeq(startPro, endPro, proteinSeq.get(i), tRUsed[i].startPos, tRUsed[i].endPos, i));
                }
                i++;
                if (refStart > 27755 && refStart < 27758) {
                    start = 27755;
                    bothSecondEndsCodonLack[0] = refStart - 27755;
                } else if (refStart == 27758) {
                    start = 27758;
                    bothSecondEndsCodonLack[0] = 0;
                }
            } else if (start >= tRUsed[i].startPos && end >= tRUsed[i].endPos) {
                int startPro = (start - tRUsed[i].startPos) / 3;
                int endPro = (tRUsed[i].endPos - tRUsed[i].startPos) / 3;
                if (i != 8 || (refStart != 27759 && refStart != 27760)) {
                    returnedSeq.add(returnSingleProSeq(startPro, endPro, proteinSeq.get(i), start, tRUsed[i].endPos, i));
                }
                i++;
                if (refStart > 27755 && refStart < 27758) {
                    start = 27755;
                    bothSecondEndsCodonLack[0] = refStart - 27755;
                } else if (refStart == 27758) {
                    start = 27758;
                    bothSecondEndsCodonLack[0] = 0;
                }
            } else {
                throw new IllegalArgumentException();
            }
        }

        return returnedSeq;
    }


    public void setGetSequence() throws Exception {
        alignmentReader(false,null);

        for (int i = 0; i < CDSStarts.length; i++) {
            proteinSeq.add(writeProteinSequence(CDSStarts[i] - 1, CDSEnds[i]));
        }
    }
    public void setGetSequenceByLocal(File alignmentFile) throws Exception {
    	alignmentReader(true,alignmentFile);
    	
    	for (int i = 0; i < CDSStarts.length; i++) {
    		proteinSeq.add(writeProteinSequence(CDSStarts[i] - 1, CDSEnds[i]));
    	}
    }

    public void ridGap(List<SequenceI> sequenceIS) {
        List<Integer> posAux = new ArrayList<>();
        gapPos = new ArrayList<>();
        gapBase = new ArrayList<>(6);
        char[] refSeq = sequenceIS.get(0).getSeq();
        List<Integer> pos = new ArrayList<>();
        for (int i = 0; i < refSeq.length; i++) {
            if (refSeq[i] != '-') {
                pos.add(i);
            } else {
                posAux.add(i);
            }
        }

        PositionConvertor convertor = new PositionConvertor();
        convertor.setData(sequenceIS, sequenceIS.get(0));
        for (Integer p : posAux) {
        	//convertAlignPos2RefGenomePos()返回的是0-based,所以这里要+1
            gapPos.add(convertor.convertAlignPos2RefGenomePos(p)+1);
        }

        for (int i = 0; i < sequenceIS.size(); i++) {
            gapBase.add(new ArrayList<>());
            char[] seq = new char[pos.size()];
            char[] transferSeq = sequenceIS.get(i).getSeq();
            for (int j = 0; j < pos.size(); j++) {
                seq[j] = transferSeq[pos.get(j)];
            }
            for (int j = 0; j < posAux.size(); j++) {
                gapBase.get(i).add(transferSeq[posAux.get(j)]);
            }
            sequenceIS.get(i).setSeq(String.valueOf(seq));
        }
    }

    public List<Integer> getGapPos() {
        return gapPos;
    }

    public List<List<Character>> getGapBase() {
        return gapBase;
    }

    public static void main(String[] args) throws Exception {
        GetSequence getSequence = new GetSequence();
        getSequence.setGetSequence();
//        for (int i = 0; i < getSequence.proteinSeq.size(); i++) {
//            System.out.println(getSequence.proteinSeq.get(i).get(0).getStartRes() + " " + getSequence.proteinSeq.get(i).get(0).getEndRes());
//            for (int j = 0; j < getSequence.proteinSeq.get(i).size(); j++) {
//                System.out.println(getSequence.proteinSeq.get(i).get(j).getSeqName());
//                System.out.println(getSequence.proteinSeq.get(i).get(j).getSeqAsString());
//            }
//            System.out.println();
//        }

//        GetSequence getSequence = new GetSequence();
//        getSequence.alignmentReader();

        int start = 27342; // 0 based, inclusive
        int end = 27707; // 0 based, exclusive


        List<SequenceI> DNASeq = getSequence.returnDNASequence(start, end);
        System.out.println(DNASeq.get(0).getStartRes() + " " + DNASeq.get(0).getEndRes());
        for (int i = 0; i < DNASeq.size(); i++) {
            System.out.println(DNASeq.get(i).getSeqName());
            System.out.println(DNASeq.get(i).getSeqAsString());
        }
        System.out.println();
        getSequence.ridGap(DNASeq);
        List<Integer> gapPos = getSequence.getGapPos();
        List<List<Character>> gapBase = getSequence.getGapBase();
        System.out.println("gap pos and base");
        for (Integer pos : gapPos) {
            System.out.print(pos);
            System.out.print(" ");
        }
        System.out.println();
        for (List<Character> oneSeq : gapBase) {
            for (Character base : oneSeq) {
                System.out.print(base);
            }
            System.out.println();
        }
        System.out.println();
        // position information stored in the first sequence (.get(0))
        System.out.println(DNASeq.get(0).getStartRes() + " " + DNASeq.get(0).getEndRes());
        for (int i = 0; i < DNASeq.size(); i++) {
            System.out.println(DNASeq.get(i).getSeqName());
            System.out.println(DNASeq.get(i).getSeqAsString());
        }
        System.out.println();


        List<List<SequenceI>> proteinSeq = getSequence.returnProteinSequence(start, end);
        int[] w = getSequence.getBothEndsCodonLack();
        System.out.println(w[0] + " " + w[1]);
        int[] w2 = getSequence.getBothSecondEndsCodonLack();
        System.out.println(w2[0] + " " + w2[1]);

        for (int i = 0; i < proteinSeq.size(); i++) {
            // position information stored in the first sequence (.get(0))
            for (int j = 0; j < proteinSeq.get(i).size(); j++) {
                System.out.println(proteinSeq.get(i).get(j).getStartRes() + " " +
                        proteinSeq.get(i).get(j).getEndRes() + " " +
                        proteinSeq.get(i).get(j).getStartPro() + " " +
                        proteinSeq.get(i).get(j).getEndPro());
                System.out.println(proteinSeq.get(i).get(j).getProteinName());
                System.out.println(proteinSeq.get(i).get(j).getSeqName());
                System.out.println(proteinSeq.get(i).get(j).getSeqAsString());
            }
            System.out.println();
        }

        for (List<SequenceI> singlePro : proteinSeq) {
            getSequence.ridGap(singlePro);
            gapPos = getSequence.getGapPos();
            gapBase = getSequence.getGapBase();
            System.out.println("gap pos and base");
            for (Integer pos : gapPos) {
                System.out.print(pos);
                System.out.print(" ");
            }
            System.out.println();
            for (List<Character> oneSeq : gapBase) {
                for (Character base : oneSeq) {
                    System.out.print(base);
                }
                System.out.println();
            }
            System.out.println();
        }
        for (int i = 0; i < proteinSeq.size(); i++) {
            // position information stored in the first sequence (.get(0))
            for (int j = 0; j < proteinSeq.get(i).size(); j++) {
                System.out.println(proteinSeq.get(i).get(j).getStartRes() + " " +
                        proteinSeq.get(i).get(j).getEndRes() + " " +
                        proteinSeq.get(i).get(j).getStartPro() + " " +
                        proteinSeq.get(i).get(j).getEndPro());
                System.out.println(proteinSeq.get(i).get(j).getProteinName());
                System.out.println(proteinSeq.get(i).get(j).getSeqName());
                System.out.println(proteinSeq.get(i).get(j).getSeqAsString());
            }
            System.out.println();
        }

    }

    public SequenceI getRefSequence() {
        return refSequence;
    }

    public List<SequenceI> getAltSequence() {
        return altSequence;
    }
}
