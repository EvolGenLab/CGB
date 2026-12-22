package egps.module.ncov.analysis.polish;

import java.text.ParseException;

import egps.module.ncov.model.structure.Node4BasicNCov19;

public interface ITreePolishment {

	/**
	 * 注意：需要输入的是 MRCA of interest node, 不包括外群。
	 * @param root
	 * @throws ParseException 
	 */
	void polish(Node4BasicNCov19 root) throws ParseException;
}
