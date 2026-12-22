package genBrowser2.server;

/**
 * All index is one base.
 * 
 * @author yudalang
 *
 */
public class LeafRequiredElement {

	public int accessionNumberStart = 0;
	public int accessionNumberLength = 0;

	public int isolateNameStart = 0;
	public int isolateNameLength = 0;

	public int administrativeDivisionStart = 0;
	// 大概有35万/440万的序列没有省份信息
	public int administrativeDivisionLength = 0;
}
