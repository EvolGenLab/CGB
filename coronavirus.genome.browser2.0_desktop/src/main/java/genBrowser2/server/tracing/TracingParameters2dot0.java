package genBrowser2.server.tracing;

import java.io.File;

import genBrowser2.server.getsampletree.SampleParameters;

/**
 * Tracing所需要的参数， 这个是给Tracing执行程序用的，另一个ParamBean是用于产生 Json字符串的
 * 
 * @title TracingParameters
 * @createdDate 2023-03-31 14:35
 * @lastModifiedDate 2023-03-31 14:35
 * @author yjn
 * @since 1.7
 * 
 */
public class TracingParameters2dot0 {

	SampleParameters sampleParameters;
	int numberOfRecord2keep;
	/**
	 * <pre>
	 * 0 = "Ignore ambiguities";
	 * 1 = "Ambiguous nucl. as diff. nucl.";
	 * 2 = "Exclude ambiguities";
	 * </pre>
	 */
	int ambiguousNucletideStrategy;

	/**
	 * <pre>
	 * 0 = "Heuristic search";
	 * 1 = "Global search";
	 * </pre>
	 */
	int tracingMode;
	File fastaFile;

	public int getTracingMode() {
		return tracingMode;
	}

	public void setTracingMode(int tracingMode) {
		this.tracingMode = tracingMode;
	}

	public SampleParameters getSampleParameters() {
		return sampleParameters;
	}

	public void setSampleParameters(SampleParameters sampleParameters) {
		this.sampleParameters = sampleParameters;
	}

	public int getNumberOfRecord2keep() {
		return numberOfRecord2keep;
	}

	public void setNumberOfRecord2keep(int numberOfRecord2keep) {
		this.numberOfRecord2keep = numberOfRecord2keep;
	}

	public int getAmbiguousNucletideStrategy() {
		return ambiguousNucletideStrategy;
	}

	public void setAmbiguousNucletideStrategy(int ambiguousNucletideStrategy) {
		this.ambiguousNucletideStrategy = ambiguousNucletideStrategy;
	}

	public File getFastaFile() {
		return fastaFile;
	}

	public void setFastaFile(File fastaFile) {
		this.fastaFile = fastaFile;
	}

}
