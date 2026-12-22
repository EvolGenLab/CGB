package genBrowser2.server.coldchain;

import java.util.ArrayList;
import java.util.List;

import genBrowser2.server.getsampletree.SampleResults;

/**
 * 
 * 存储冷链检测服务的所有结果信息
 * 
 * @title ColdChainDetectionResults
 * @createdDate 2023-05-09 18:57
 * @lastModifiedDate 2023-05-09 18:57
 * @author yjn
 * @since 1.7
 *
 */
public class ColdChainDetectionResults {
	SampleResults sampleResults;
	List<ColdChainRecords> CGBID4ResultsNode = new ArrayList<>();
	String information;

	public SampleResults getSampleResults() {
		return sampleResults;
	}

	public void setSampleResults(SampleResults sampleResults) {
		this.sampleResults = sampleResults;
	}

	public List<ColdChainRecords> getCGBID4ResultsNode() {
		return CGBID4ResultsNode;
	}

	public void setCGBID4ResultsNode(List<ColdChainRecords> cGBID4ResultsNode) {
		CGBID4ResultsNode = cGBID4ResultsNode;
	}

	public String getInformation() {
		return information;
	}

	public void setInformation(String information) {
		this.information = information;
	}

}
