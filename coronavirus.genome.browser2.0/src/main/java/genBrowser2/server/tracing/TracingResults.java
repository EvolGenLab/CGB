package genBrowser2.server.tracing;

import java.util.ArrayList;
import java.util.List;

import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import genBrowser2.server.getsampletree.SampleResults;

/**
 * 存储Tracing服务的所有结果信息
 * 
 * @title TracingResults
 * @createdDate 2023-03-31 14:11
 * @lastModifiedDate 2023-03-31 14:11
 * @author yjn
 * @since 1.7
 * 
 */
public class TracingResults {
	SampleResults sampleResults;
	List<SimpleTracingResultRecord> simpleTracingResultRecords = new ArrayList<>();
	String information;

	public SampleResults getSampleResults() {
		return sampleResults;
	}

	public void setSampleResults(SampleResults sampleResults) {
		this.sampleResults = sampleResults;
	}

	public List<SimpleTracingResultRecord> getSimpleTracingResultRecords() {
		return simpleTracingResultRecords;
	}

	public void setSimpleTracingResultRecords(List<SimpleTracingResultRecord> simpleTracingResultRecords) {
		this.simpleTracingResultRecords = simpleTracingResultRecords;
	}

	public String getInformation() {
		return information;
	}

	public void setInformation(String information) {
		this.information = information;
	}

}
