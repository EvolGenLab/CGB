package egps.module.ncov.calculator.mutationfreq;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import egps.module.ncov.model.tree.GraphicsNode;

/**
 * 
 * 这里有一些公共的东西可以用
 */
public class MarginDateResult {
	LocalDate earliestDate = null;
	LocalDate latestDate = null;
	
	Map<Integer, LocalDate> leafID2DateMap;
	List<GraphicsNode> leavesWithoutOutgroup;
	
	boolean hasMarginDate = true;
	

	public MarginDateResult(LocalDate earliestDate, LocalDate latest, Map<Integer, LocalDate> leafID2DateMap,List<GraphicsNode> leavesWithoutOutgroup) {
		super();
		
		if (earliestDate == null && latestDate == null) {
			hasMarginDate = false;
		}
		this.earliestDate = earliestDate;
		this.latestDate = latest;
		this.leafID2DateMap = leafID2DateMap;
		this.leavesWithoutOutgroup = leavesWithoutOutgroup;
	}

	/**
	 * @return the earliestDate
	 */
	public LocalDate getEarliestDate() {
		return earliestDate;
	}

	/**
	 * @param earliestDate the earliestDate to set
	 */
	public void setEarliestDate(LocalDate earliestDate) {
		this.earliestDate = earliestDate;
	}

	

	/**
	 * @return the latestDate
	 */
	public LocalDate getLatestDate() {
		return latestDate;
	}

	/**
	 * @param latestDate the latestDate to set
	 */
	public void setLatestDate(LocalDate latestDate) {
		this.latestDate = latestDate;
	}

	/**
	 * @return the leafID2DateMap
	 */
	public Map<Integer, LocalDate> getLeafID2DateMap() {
		return leafID2DateMap;
	}

	/**
	 * @param leafID2DateMap the leafID2DateMap to set
	 */
	public void setLeafID2DateMap(Map<Integer, LocalDate> leafID2DateMap) {
		this.leafID2DateMap = leafID2DateMap;
	}

	/**
	 * @return the leavesWithoutOutgroup
	 */
	public List<GraphicsNode> getLeavesWithoutOutgroup() {
		return leavesWithoutOutgroup;
	}

	/**
	 * @param leavesWithoutOutgroup the leavesWithoutOutgroup to set
	 */
	public void setLeavesWithoutOutgroup(List<GraphicsNode> leavesWithoutOutgroup) {
		this.leavesWithoutOutgroup = leavesWithoutOutgroup;
	}
	
	

	public boolean isHasMarginDate() {
		return hasMarginDate;
	}
}
