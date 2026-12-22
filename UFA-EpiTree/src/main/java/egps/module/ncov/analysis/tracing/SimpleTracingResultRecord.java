package egps.module.ncov.analysis.tracing;

/**
 * 
 * 一个属性最简化的记录Tracing结果的record类
 * 
 * @title SimpleTracingResultRecord
 * @createdDate 2023-03-29 20:21
 * @lastModifiedDate 2023-03-29 20:21
 * @author yjn
 * @since 1.7
 *
 */
public class SimpleTracingResultRecord {

	String query = "Query";
	String target = "Target";
	double similarity;
	int mismatch;
	String differences;
	
	public SimpleTracingResultRecord() {

	}

	public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public String getTarget() {
		return target;
	}

	public void setTarget(String target) {
		this.target = target;
	}

	public double getSimilarity() {
		return similarity;
	}

	public void setSimilarity(double similarity) {
		this.similarity = similarity;
	}

	public int getMismatch() {
		return mismatch;
	}

	public void setMismatch(int mismatch) {
		this.mismatch = mismatch;
	}

	public String getDifferences() {
		return differences;
	}

	public void setDifferences(String differences) {
		this.differences = differences;
	}

}
