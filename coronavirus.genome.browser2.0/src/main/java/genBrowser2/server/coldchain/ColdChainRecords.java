package genBrowser2.server.coldchain;

import java.util.List;

/**
 * 保存冷链检测时的输入节点ID和对应路径的记录
 * 
 * @title ColdChainRecords
 * @createdDate 2023-05-10 14:08
 * @lastModifiedDate 2023-05-10 14:08
 * @author yjn
 * @since 1.7
 * 
 */
public class ColdChainRecords {

	String CGBID;

	List<String> noMutatePathList;

	
	public String getCGBID() {
		return CGBID;
	}

	public void setCGBID(String CGBID) {
		this.CGBID = CGBID;
	}

	public List<String> getNoMutatePathList() {
		return noMutatePathList;
	}

	public void setNoMutatePathList(List<String> noMutatePathList) {
		this.noMutatePathList = noMutatePathList;
	}

}
