package genBrowser2.server.coldchain;


import genBrowser2.server.getsampletree.SampleParamBean;

/**
 * 这个Bean用于产生 JSON字符串
 *
 */
public class ColdChainParamBean extends SampleParamBean {

	protected String coldChainStartNode;

	public String getColdChainStartNode() {
		return coldChainStartNode;
	}

	public void setColdChainStartNode(String coldChainStartNode) {
		this.coldChainStartNode = coldChainStartNode;
	}

	

}
