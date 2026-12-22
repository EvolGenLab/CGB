package egps.module.ncov.analysis.pangolin2cgb;

/**
 * 存储一些VOC对应的pango名称
 * 
 * @title VOC
 * @createdDate 2023-07-07 11:01
 * @lastModifiedDate 2023-07-07 11:01
 * @author yjn
 * @since 1.7
 * 
 */
public enum VOC2Pango {

	Alpha("B.1.1.7"), Delta("B.1.617.2"), Omicron("B.1.1.529"),Beta("B.1.351"),Gamma("P.1");

	private String pango;

	VOC2Pango(String pango) {
		this.pango = pango;
	}

	public String getPango() {
		return pango;
	}

}
