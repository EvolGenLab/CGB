package egps.module.ncov.model.structure;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.valuable.CGBNodeUtil;

public class NCov19Data<T extends Node4BasicNCov19> {

	public final static String[] LEAF_ELEMENT_NAMES = { 
			"Leaf name", "Accession number", "CGB ID", "Branch length",
			"Mutation", "Collect date", "Age", "Sexul", 
			"Country", "Province", "All mutations from root" };
	/** 第1行：COVID-19 format eGPS v0.1 */
	private String versionInfo = "COVID-19 format eGPS v0.1";
	/** 第2行：Updated on 033120，写明数据更新的时间 */
	private LocalDate date;
	/** 第3行：10000 */
	private String genomeSizeString = "";

	private final String mutationRateHeader = "Mutation rate per site per year";
	private String mutationRateString = "";

	T rootNode;

	private int constrainedFromLocation;
	private int constrainedToLocation;
	
	public NCov19Data() {
		
	}

	public String getVersionInfo() {
		return versionInfo;
	}

	/**
	 * 
	 * @return String : include "v"
	 */
	public String getVersion() {
		return versionInfo.substring(versionInfo.indexOf("v"), versionInfo.length());
	}

	public boolean isFormatVersion2() {
		return Objects.equals(getVersion(), "v2.0");
	}
	public boolean isFormatVersion3() {
		return Objects.equals(getVersion(), "v3.0");
	}

	public void setVersionInfo(String versionInfo) {
		this.versionInfo = versionInfo;
	}

	public LocalDate getDate() {
		return date;
	}

	public String getDateString() {
		DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd");
		return simpleDateFormat.format(date);
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	public String getGenomeSizeString() {
		return genomeSizeString;
	}

	public void setGenomeSizeString(String scale) {
		this.genomeSizeString = scale;
	}

	public void setMutationRateString(String str) {
		int index = str.indexOf(":");
		if (index == -1) {
			System.err.println("Sorry! This format is not correct for Mutation rate string!" + getClass());
		}
		mutationRateString = str.substring(index + 1, str.length()).trim();
	}

	public List<TwoTuple<String, String>> getMutationRateValues() {
		String[] split = mutationRateString.split("\\s+");
		List<TwoTuple<String, String>> ret = new ArrayList<>();

		int length = split.length;

		for (int i = 0; i < length; i += 2) {
			ret.add(new TwoTuple<String, String>(split[i], split[i + 1]));
		}

		return ret;

	}

	public void setConstrainedFromLocation(int constrainedFromLocation) {
		this.constrainedFromLocation = constrainedFromLocation;

	}

	public int getConstrainedFromLocation() {
		return constrainedFromLocation;
	}

	public void setConstrainedToLocation(int constrainedToLocation) {
		this.constrainedToLocation = constrainedToLocation;

	}

	public int getConstrainedToLocation() {
		return constrainedToLocation;
	}

	public String getMutationRateHeader() {
		return mutationRateHeader;
	}

	public String getMutationRateString() {
		return mutationRateString;
	}

	public void setMutationRateBody(String str) {
		this.mutationRateString = str;
	}

	/**
	 * @return the {@link #rootNode}
	 */
	public T getRootNode() {
		return rootNode;
	}

	/**
	 * @param rootNode the {@link #rootNode} to set
	 */
	public void setRootNode(T rootNode) {
		this.rootNode = rootNode;
	}

	public GraphicsNode getGraphicsRootNode() {
		
		if (rootNode instanceof GraphicsNode) {
			return (GraphicsNode) rootNode;
		}else {
			return CGBNodeUtil.convertBasicNode2graphicsNode(rootNode);
		}
	}

}
