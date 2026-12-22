package genBrowser2.server.tracing;


import genBrowser2.server.getsampletree.SampleParamBean;

/**
 * 这个Bean用于产生 JSON字符串
 * @author yudalang
 *
 */
public class TracingParamBean extends SampleParamBean {

	protected Integer numberOfRecord2keep;
	protected Integer ambiguousNucletideStrategy;
	protected Integer tracingMode;

	public Integer getNumberOfRecord2keep() {
		return numberOfRecord2keep;
	}

	public void setNumberOfRecord2keep(Integer numberOfRecord2keep) {
		this.numberOfRecord2keep = numberOfRecord2keep;
	}

	public Integer getAmbiguousNucletideStrategy() {
		return ambiguousNucletideStrategy;
	}

	public void setAmbiguousNucletideStrategy(Integer ambiguousNucletideStrategy) {
		this.ambiguousNucletideStrategy = ambiguousNucletideStrategy;
	}

	public Integer getTracingMode() {
		return tracingMode;
	}

	public void setTracingMode(Integer tracingMode) {
		this.tracingMode = tracingMode;
	}

}
