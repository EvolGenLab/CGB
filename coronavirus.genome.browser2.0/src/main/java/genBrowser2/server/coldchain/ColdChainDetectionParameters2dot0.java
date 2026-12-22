package genBrowser2.server.coldchain;

import genBrowser2.server.getsampletree.SampleParameters;


/**
 * 
 * ColdChainDetection所需要的参数， 这个是给ColdChainDetection执行程序用的，另一个ParamBean是用于产生
 * Json字符串的
 * 
 * @title ColdChainDetectionParameters2dot0
 * @createdDate 2023-05-09 19:01
 * @lastModifiedDate 2023-05-09 19:01
 * @author yjn
 * @since 1.7
 *
 */
public class ColdChainDetectionParameters2dot0 {

	SampleParameters sampleParameters;
	String CGBIDString;

	public SampleParameters getSampleParameters() {
		return sampleParameters;
	}

	public void setSampleParameters(SampleParameters sampleParameters) {
		this.sampleParameters = sampleParameters;
	}

	public String getCGBIDString() {
		return CGBIDString;
	}

	public void setCGBIDString(String cGBIDString) {
		CGBIDString = cGBIDString;
	}

}
