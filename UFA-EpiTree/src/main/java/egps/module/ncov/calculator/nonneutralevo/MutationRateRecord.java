package egps.module.ncov.calculator.nonneutralevo;

import java.text.DecimalFormat;

/**
 * mutation rate分析面板结果表格的一条记录
 * @author yjn
 *
 */
public class MutationRateRecord {

	String regionName;
	int regionStart;
	int regionEnd;
	
	double mutationRate4GlobalTree;
	double mutationRate4CurrentTree;
	double pvalue;
	String significance;
	
	public String getRegion() {
		 DecimalFormat df2 = new DecimalFormat("#,###");
		 String startString=df2.format(regionStart);
		 String endString=df2.format(regionEnd);
		return regionName + " : "+startString + "-" +endString;
	}
	public void setRegion(String regionName,int regionStart,int regionEnd) {
		this.regionName = regionName;
		this.regionStart = regionStart;
		this.regionEnd = regionEnd;
	}
	public double getMutationRate4GlobalTree() {
		return mutationRate4GlobalTree;
	}
	public void setMutationRate4GlobalTree(double mutationRate4GlobalTree) {
		this.mutationRate4GlobalTree = mutationRate4GlobalTree;
	}
	public double getMutationRate4CurrentTree() {
		return mutationRate4CurrentTree;
	}
	public void setMutationRate4CurrentTree(double mutationRate4CurrentTree) {
		
		this.mutationRate4CurrentTree = mutationRate4CurrentTree;
	}
	
	public String getStringP() {
		DecimalFormat df = new DecimalFormat("0.####E0");
		DecimalFormat df2 = new DecimalFormat("0.####");
		String pString;
		if(pvalue<0.01) {
			
			pString=df.format(pvalue);
		}
		else {
			pString=df2.format(pvalue);
		}
		return pString;
	}
	public double getPvalue() {
		return pvalue;
	}
	public void setPvalue(double pvalue) {
		this.pvalue = pvalue;
	}
	
	public int getRegionEnd() {
		return regionEnd;
	}
	
	public int getRegionStart() {
		return regionStart;
	}
	public String getSignificance() {
		return significance;
	}
	public void setSignificance(String significance) {
		this.significance = significance;
	}
	
	
}
