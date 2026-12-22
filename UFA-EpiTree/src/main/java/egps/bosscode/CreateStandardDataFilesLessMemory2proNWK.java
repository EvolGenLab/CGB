package egps.bosscode;

import java.io.File;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import egps.module.ncov.model.ncov19.VirusStrain;

public class CreateStandardDataFilesLessMemory2proNWK {

	protected String standDataFileName = "mainDataFile.txt";
	protected String accessionNumberFileName = "accessionNumbers.txt";
	protected String supplementalFileName = "suppFile.txt";

	protected int referenceGenomeSize = 29903; // bp

	protected int startPosOfConsideredRegionInRefGenome = 100; // 1-based, inclusive
	protected int endPosOfConsideredRegionInRefGenome = 29800; // 1-based, inclusive

	protected Node root;

	protected List<Node> nodes_hcov19 = null;
	protected Node root_hcov19 = null;

	protected HCoV19_GeneFactory hCoV19_GeneFactory = null;

	protected String newLine = "\n"; // It can reduce the file size

	protected double genomeWideMutRate = -1;

	protected int leafIndex = -1;
	protected List<Node> hcov19_leafs; // Only contain the lineages of HCoV19
	protected List<Node> outgroups;

	protected final char mutSeperator = '|';
	protected SimpleDateFormat dateFormat = new SimpleDateFormat("MMddyy");
	protected DecimalFormat oneDecimal = new DecimalFormat("#.#");

	protected DecimalFormat fiveDecimal = new DecimalFormat("#.#####");

	protected DecimalFormat mutRateFormat = new DecimalFormat("0.0000E00");

	protected CountryCode countryCode = new CountryCode();

	public void setHCoV19_GeneFactory(HCoV19_GeneFactory hCoV19_GeneFactory) {

		this.hCoV19_GeneFactory = hCoV19_GeneFactory;

	}

	public double getGenomeWideMutRate() {
		return genomeWideMutRate;
	}

	public void setGenomeWideMutRate(double genomeWideMutRate) {
		this.genomeWideMutRate = genomeWideMutRate;
	}

	public void setAnalyzedRegion(int startPosOfConsideredRegionInRefGenome, int endPosOfConsideredRegionInRefGenome) {
		this.startPosOfConsideredRegionInRefGenome = startPosOfConsideredRegionInRefGenome;
		this.endPosOfConsideredRegionInRefGenome = endPosOfConsideredRegionInRefGenome;
	}

	public void create() {

		hcov19_leafs.clear();
		outgroups.clear();

		File dirFile = MainAnalysis.outputDir;
		File standDataFile = new File(dirFile, standDataFileName);
		File accessionNumberFile = new File(dirFile, accessionNumberFileName);
		// File supplementalFile = new File(dirFile, supplementalFileName);

		GenealogyAnalyzer ga = new GenealogyAnalyzer();
		ga.setGenealogy(root);
		List<Node> temp = ga.getLeaves();
		for (int i = 0; i < temp.size(); i++) {
			Node leaf = temp.get(i);
			String leafName = leaf.getName();

			if (leafName == null || leafName.isEmpty()) {
				// do nothing
			} else {
				if (!isOutgroup(leafName)) {
					hcov19_leafs.add(leaf);
				}
			}
		}

		int numOfHCoV19 = hcov19_leafs.size();
		HashMap<String, Integer> map = new HashMap<>(numOfHCoV19);

		for (int i = 0; i < numOfHCoV19; i++) {
			Node leaf = hcov19_leafs.get(i);
			VirusStrain virusStrain = leaf.getVirusStrain();
			String region = virusStrain.region;

			// The information of region could be missing.
			if (!region.isEmpty()) {
				map.put(region, !map.containsKey(region) ? 1 : (map.get(region) + 1));
			}
		}

		ArrayList<String> listOfDuplicatedRegions = new ArrayList<String>(map.size());

		for (String region : map.keySet()) {
			int countOfRegions = map.get(region);
			if (countOfRegions > 1) {
				listOfDuplicatedRegions.add(region);
			}

			if (MainAnalysis.DEBUG && MainAnalysis.DETAILED)
				System.out.println("region: " + region + " count: " + map.get(region));
		}

		// To assign the region index for duplicated regions.
		for (int i = 0; i < numOfHCoV19; i++) {
			Node leaf = hcov19_leafs.get(i);
			VirusStrain virusStrain = leaf.getVirusStrain();
			String region = virusStrain.region;

			// The information of region could be missing.
			if (!region.isEmpty()) {

				int regionIndex = listOfDuplicatedRegions.indexOf(region);
				if (regionIndex != -1) {
					virusStrain.regionIndex = regionIndex;
				}
			}
		}

		hcov19_leafs.clear();
		outgroups.clear();

		// hcov19_leafs and outgroups are filled.
		StringBuilder sBuilder = new StringBuilder(262144);
		code(root,sBuilder);
		String nwkLine = sBuilder.toString();

		QSortLeaves.sort(hcov19_leafs);

		try {
			//////////////////////////////////////////////////////////////////////
			FileOutputStream out_standDataFile = new FileOutputStream(standDataFile);

			String head = getHeadLine();
			String secondLine = getUpdatedTime();
			String thirdLine = getLineOfGenomeSize();
			String mutationLine = getMutationLine();

			out_standDataFile.write(head.getBytes());
			out_standDataFile.write(newLine.getBytes());

			out_standDataFile.write(secondLine.getBytes());
			out_standDataFile.write(newLine.getBytes());

			out_standDataFile.write(thirdLine.getBytes());
			out_standDataFile.write(newLine.getBytes());

			out_standDataFile.write(mutationLine.getBytes());
			out_standDataFile.write(newLine.getBytes());

			out_standDataFile.write(nwkLine.getBytes());
			out_standDataFile.write(newLine.getBytes());

			for (int regionIndex = 0; regionIndex < listOfDuplicatedRegions.size(); regionIndex++) {

				String regionLine = regionIndex + "\t" + listOfDuplicatedRegions.get(regionIndex);

				out_standDataFile.write(regionLine.getBytes());
				out_standDataFile.write(newLine.getBytes());
			}

			out_standDataFile.close();

			//////////////////////////////////////////////////////////////////////
			FileOutputStream out_accessionNumberFile = new FileOutputStream(accessionNumberFile);

			out_accessionNumberFile.write(head.getBytes());
			out_accessionNumberFile.write(newLine.getBytes());

			out_accessionNumberFile.write(secondLine.getBytes());
			out_accessionNumberFile.write(newLine.getBytes());

			for (int i = 0; i < hcov19_leafs.size(); i++) {
				Node leaf = hcov19_leafs.get(i);
				VirusStrain virusStrain = leaf.getVirusStrain();

				String accessionNumLine = Integer.toString(leaf.getNameID()) + "\t";
				accessionNumLine += virusStrain.isolate + "	" + virusStrain.accessionNumber;

				out_accessionNumberFile.write(accessionNumLine.getBytes());
				out_accessionNumberFile.write(newLine.getBytes());
			}

			for (int i = 0; i < outgroups.size(); i++) {
				Node leaf = outgroups.get(i);

				int outgroupIndex = -1 * (i + 1);

				String accessionNumLine = Integer.toString(outgroupIndex) + "\t";
				accessionNumLine += leaf.getName() + "\t" + leaf.getName();

				out_accessionNumberFile.write(accessionNumLine.getBytes());
				out_accessionNumberFile.write(newLine.getBytes());
			}

			out_accessionNumberFile.close();

			//////////////////////////////////////////////////////////////////////
//			FileOutputStream out_supplementalFile = new FileOutputStream(supplementalFile);
//			
//			out_supplementalFile.write(head.getBytes());
//			out_supplementalFile.write(newLine.getBytes());
//			
//			out_supplementalFile.write(secondLine.getBytes());
//			out_supplementalFile.write(newLine.getBytes());
//			
//			for (int i = 0; i < hcov19_leafs.size(); i ++) {
//				Node leaf = hcov19_leafs.get(i);
//				VirusStrain virusStrain = leaf.getVirusStrain();
//				
//				String accessionNumLine = Integer.toString(i + 1) + "\t";
//				accessionNumLine += getLink(virusStrain.accessionNumber);
//				
//				out_supplementalFile.write(accessionNumLine.getBytes());
//				out_supplementalFile.write(newLine.getBytes());
//			}
//			
//			for (int i = 0; i < outgroups.size(); i ++) {
//				Node leaf = outgroups.get(i);
//				
//				int outgroupIndex = -1 * (i + 1);
//				
//				String accessionNumLine = Integer.toString(outgroupIndex) + "\t";
//				accessionNumLine += getLink(leaf.getName());
//				
//				out_supplementalFile.write(accessionNumLine.getBytes());
//				out_supplementalFile.write(newLine.getBytes());
//			}
//			
//			out_supplementalFile.close();

		} catch (Exception e) {
			throw new IllegalAccessError("The CreateStandardDataFiles class: " + e.getMessage());
		}

	}

	protected String getMutationLine() {
		String line = "Mutation rate per site per year: ";

		line += "genomeWide " + mutRateFormat.format(getGenomeWideMutRate()) + " ";

		int numOfGenes = hCoV19_GeneFactory.numOfGenes;

		List<Gene> geneList = hCoV19_GeneFactory.getGeneList();
		for (int i = 0; i < numOfGenes; i++) {
			Gene gene = geneList.get(i);

			line += gene.name + " " + mutRateFormat.format(gene.mutRatePerSitePerYear) + " ";
		}

		return line;
	}

	protected String getHeadLine() {
		String head = "#SARS-CoV-2 format eGPS " + MainAnalysis.version;

		return head;
	}

	protected String getUpdatedTime() {

		Calendar dateCalendar = Calendar.getInstance();
		String line = "Updated on " + dateFormat.format(dateCalendar.getTime());

		return line;
	}

	protected String getLineOfGenomeSize() {
		String line = "Genome size " + referenceGenomeSize + " | considered from "
				+ startPosOfConsideredRegionInRefGenome + " to " + endPosOfConsideredRegionInRefGenome;

		return line;
	}

	protected void code(Node node, StringBuilder sBuilder) {
		if (node.getChildCount() == 0) {
			String name = node.getName();
			if (name == null)
				throw new IllegalArgumentException("Error! One leaf has no name.");


			if (isOutgroup(name)) {
				outgroups.add(node);

				int nodeIndex = -1 * (outgroups.size());

				//str += nodeIndex + "::::::";
				sBuilder.append(nodeIndex).append("::::::");
			} else {
				hcov19_leafs.add(node);

				int nodeIndex = node.getNameID();

				//str += nodeIndex + ":";
				sBuilder.append(nodeIndex).append(":");

				DefaultBranch branch = (DefaultBranch) (node.getBranch());
				ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

				int numOfMuts = listedMuts.size();
				for (int i = 0; i < numOfMuts; i++) {
					Mutation oneMutation = listedMuts.get(i);

					// the output position is 1-based.
					//str += oneMutation.toString();
					sBuilder.append(oneMutation.toString());
					if (i < numOfMuts - 1) {
						//str += mutSeperator;
						sBuilder.append(mutSeperator);
					}
				}

				//str += ":";
				sBuilder.append(":");

				Date date = node.getDate();
				if (date != null) {
					//str += dateFormat.format(date);
					sBuilder.append(dateFormat.format(date));
				}

				//str += ":";
				sBuilder.append(":");

				VirusStrain virusStrain = node.getVirusStrain();
				if (virusStrain == null) {
					//str += ":::";
					sBuilder.append(":::");
				} else {
					if (virusStrain.patientSex == -1) {
						// The information is missing
						//str += ":";
						sBuilder.append(":");
					} else if (virusStrain.patientSex == ReadVirusStrainsInfo.MALE) {
						//str += "M:";
						sBuilder.append("M:");
					} else {
						//str += "F:";
						sBuilder.append("F:");
					}

					if (virusStrain.patientAge == -1) {
						// The information is missing
						//str += ":";
						sBuilder.append(":");
					} else if (virusStrain.patientAge < 1.0) {
						//str += oneDecimal.format(virusStrain.patientAge) + ":";
						sBuilder.append(oneDecimal.format(virusStrain.patientAge)).append(":");
					} else {
						//str += Integer.toString((int) (Math.round(virusStrain.patientAge))) + ":";
						sBuilder.append(Integer.toString((int) (Math.round(virusStrain.patientAge)))).append(":");
					}

					//str += countryCode.getCountryCode(virusStrain.country);
					sBuilder.append(countryCode.getCountryCode(virusStrain.country));

					//str += ":";
					sBuilder.append(":");

					if (virusStrain.regionIndex == -1) {
						//str += virusStrain.region;
						sBuilder.append(virusStrain.region);
					} else {
						//str += Integer.toString(virusStrain.regionIndex);
						sBuilder.append(virusStrain.regionIndex);
					}
				}
			}

			//return str;
		}
		else {
			//String code = "(";
			sBuilder.append("(");
			for (int i = 0; i < node.getChildCount(); i++) {
				//code += code(node.getChildAt(i),sBuilder);
				code(node.getChildAt(i),sBuilder);
				if (i < node.getChildCount() - 1)
					sBuilder.append(",");
			}

			//code += ")";
			sBuilder.append(")");

			if (nodes_hcov19.indexOf(node) != -1) {
				DefaultBranch branch = (DefaultBranch) (node.getBranch());
				ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

				if (node != root_hcov19) {
					int numOfMuts = listedMuts.size();
					for (int i = 0; i < numOfMuts; i++) {
						Mutation oneMutation = listedMuts.get(i);
						//code += oneMutation.toString();
						sBuilder.append(oneMutation.toString());
						if (i < numOfMuts - 1) {
							//code += mutSeperator;
							sBuilder.append(mutSeperator);
						}
					}
				}

			}

			//code += ":";
			sBuilder.append(":");

			Date date = node.getDate();
			if (date != null) {
				//code += dateFormat.format(date);
				sBuilder.append(dateFormat.format(date));
				
				int dateIndex = node.getDayIndex();

				int leftBoundShift = node.getLeftBoundOfEstDayIndex() - dateIndex; // Early date, with larger index
				int rightBoundShift = dateIndex - node.getRightBoundOfEstDayIndex(); // recent days, with smaller index

				//code += ":" + leftBoundShift + ":" + rightBoundShift;
				sBuilder.append(":").append(leftBoundShift).append(":").append(rightBoundShift);
			} else {
				//code += "::";
				sBuilder.append("::");
			}

			//return code;
		}
	}

//	protected String code(Node node) {
//        if (node.getChildCount() == 0) {
//            String name = node.getName();
//            if (name == null) throw new IllegalArgumentException("Error! One leaf has no name.");
//            
//            String str = "";
//            
//            if (isOutgroup(name)) {
//            	outgroups.add(node);
//            	
//            	int nodeIndex = -1 * (outgroups.size());
//            	
//            	str += nodeIndex + "::::::";
//            }
//            else {
//            	hcov19_leafs.add(node);
//            	
//            	int nodeIndex = node.getNameID();
//                
//                str += nodeIndex + ":";
//            	
//            	DefaultBranch branch = (DefaultBranch)(node.getBranch());
//    			ArrayList<Mutation> listedMuts = (ArrayList<Mutation>)(branch.getUserObject());
//    			
//    			int numOfMuts = listedMuts.size();
//    			for (int i = 0; i < numOfMuts; i ++) {
//    				Mutation oneMutation = listedMuts.get(i);
//    				
//    				// the output position is 1-based.
//    				str += oneMutation.toString();
//    				if (i < numOfMuts - 1) {
//    					str += mutSeperator;
//    				}
//    			}
//    			
//    			str += ":";
//    			
//    			Date date = node.getDate();
//    			if (date != null) {
//    				str += dateFormat.format(date);
//    			}
//    			
//    			str += ":";
//    			
//    			VirusStrain virusStrain = node.getVirusStrain();
//    			if (virusStrain == null) {
//    				str += ":::";
//    			}
//    			else {
//    				if (virusStrain.patientSex == -1) {
//    					// The information is missing
//    					str += ":";
//    				}
//    				else if (virusStrain.patientSex == ReadVirusStrainsInfo.MALE ){
//    					str += "M:";
//    				}
//    				else {
//    					str += "F:";
//    				}
//    				
//    				if (virusStrain.patientAge == -1) {
//    					// The information is missing
//    					str += ":";
//    				}
//    				else if (virusStrain.patientAge < 1.0) {
//    					str += oneDecimal.format(virusStrain.patientAge) + ":";
//    				}
//    				else {
//    					str += Integer.toString( (int)(Math.round(virusStrain.patientAge)) ) + ":";
//    				}
//    				
//    				str += countryCode.getCountryCode(virusStrain.country);
//    				
//    				str += ":";
//    				
//    				if (virusStrain.regionIndex == -1) {
//    					str += virusStrain.region;
//    				}
//    				else {
//    					str += Integer.toString( virusStrain.regionIndex );
//    				}
//    			}
//            }
//			
//            return str;
//        }
//        
//        String code = "(";
//        for (int i = 0; i < node.getChildCount(); i ++) {
//            code += code( node.getChildAt(i) );
//            if (i < node.getChildCount() - 1) code += ",";
//        }
//        
//        code += ")";
//        
//        if ( nodes_hcov19.indexOf(node) != -1 ) {
//        	DefaultBranch branch = (DefaultBranch)(node.getBranch());
//    		ArrayList<Mutation> listedMuts = (ArrayList<Mutation>)(branch.getUserObject());
//    		
//    		if (node != root_hcov19) {
//    			int numOfMuts = listedMuts.size();
//        		for (int i = 0; i < numOfMuts; i ++) {
//        			Mutation oneMutation = listedMuts.get(i);
//        			code += oneMutation.toString();
//        			if (i < numOfMuts - 1) {
//        				code += mutSeperator;
//        			}
//        		}
//    		}
//    		
//        }
//		
//		code += ":";
//        
//		Date date = node.getDate();
//		if (date != null) {
//			code += dateFormat.format(date);
//			
//			int dateIndex = node.getDayIndex();
//			
//			int  leftBoundShift = node.getLeftBoundOfEstDayIndex() - dateIndex; // Early date, with larger index
//			int rightBoundShift = dateIndex - node.getRightBoundOfEstDayIndex(); // recent days, with smaller index
//			
//			code += ":" + leftBoundShift + ":" + rightBoundShift;
//		}
//		else {
//			code += "::";
//		}
//        
//        return code;
//    }

	protected boolean isOutgroupSisiter(Node node) {
		boolean outgroupSister = false;

		Node parent = node.getParent();

		if (parent != null) {
			for (int i = 0; i < parent.getChildCount(); i++) {
				Node child = parent.getChildAt(i);

				if (child != node) {
					String childName = child.getName();
					if (childName != null && isOutgroup(childName)) {
						outgroupSister = true;
						break;
					}
				}
			}
		}

		return outgroupSister;
	}

	protected boolean isOutgroup(String name) {
		name = name.toLowerCase();

		boolean is_outgroup = (name.indexOf("outgroup") == 0);

		return is_outgroup;
	}

	public void setRoot(Node root, Node root_hcov19, List<Node> nodes_hcov19) {
		this.root = root;

		this.root_hcov19 = root_hcov19;
		this.nodes_hcov19 = new ArrayList<Node>(nodes_hcov19);

		hcov19_leafs = new ArrayList<Node>(root.getSize());
		outgroups = new ArrayList<Node>(10);

		// System.out.println("root.size = " + root.getSize());
	}

//	public static void main(String[] args) {
//		CreateStandardDataFiles create = new CreateStandardDataFiles();
//		create.run();
//	}
}
