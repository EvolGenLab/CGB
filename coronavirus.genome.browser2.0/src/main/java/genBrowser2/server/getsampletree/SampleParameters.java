package genBrowser2.server.getsampletree;

import java.util.List;

import egps.module.ncov.enums.BranchLengthType;

public class SampleParameters implements Cloneable{

	public int y_axix_one_pix_per_node = 50;
	public int x_axix_one_pix_per_node = 50;
	public boolean isZipCompress_elseIsXz = true;
	public String CGBID = "CGB1.3";
	public int height = 800;
	public int width = 800;

	public UserOperatorRecoder userOperatorRecoder = new UserOperatorRecoder();

	public UserOperatorRecoder getUserOperatorRecoder() {
		return userOperatorRecoder;
	}

	public void setUserOperatorRecoder(UserOperatorRecoder userOperatorRecoder) {
		this.userOperatorRecoder = userOperatorRecoder;
	}

	/**
	 * 该方法仅仅供后端使用，不可以单独使用
	 * @return
	 */
	public boolean hasFilterOrCollapseOperations() {
		if (userOperatorRecoder == null) {
			return false;
		}

		List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();
		if (collapsedNodes != null && collapsedNodes.size() > 0) {
			return true;
		}

		if (userOperatorRecoder.hasUserFilterOperations()) {
			return true;
		}

		return false;
	}

	/**
	 * 是否含有标记型的用户记录，不是仅含有标记型的用户记录 <br>
	 * 
	 * 该方法仅仅供后端使用，不可以单独使用
	 * 
	 * @return
	 */
	public boolean hasUserMarkRecords() {
		if (userOperatorRecoder == null) {
			return false;
		}

		// 首先需要在搜索记录上和选中记录上至少有一个

		List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();

		if (isSearchCriteriaFiltered != null && !isSearchCriteriaFiltered.isEmpty()) {
			return true;
		}

		String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();

		if (selfSelectedNodes != null && selfSelectedNodes.length > 0) {
			return true;
		}
		String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();

		if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
			return true;
		}
		return false;
	}
	
	@Override
	public SampleParameters clone() throws CloneNotSupportedException {
		SampleParameters ret = new SampleParameters();

		ret.CGBID = this.CGBID;
		ret.height = this.height;
		ret.width = this.width;
		ret.isZipCompress_elseIsXz = this.isZipCompress_elseIsXz;
		ret.x_axix_one_pix_per_node = this.x_axix_one_pix_per_node;
		ret.y_axix_one_pix_per_node = this.y_axix_one_pix_per_node;
		ret.userOperatorRecoder = this.userOperatorRecoder.clone();
		return ret;
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("\nSampleParameters:\n [y_axix_one_pix_per_node=");
		builder.append(y_axix_one_pix_per_node);
		builder.append(", x_axix_one_pix_per_node=");
		builder.append(x_axix_one_pix_per_node);
		builder.append(", isZipCompress_elseIsXz=");
		builder.append(isZipCompress_elseIsXz);
		builder.append(", CGBID=");
		builder.append(CGBID);
		builder.append(", height=");
		builder.append(height);
		builder.append(", width=");
		builder.append(width);
		builder.append(", userOperatorRecoder=");
		builder.append(userOperatorRecoder);
		builder.append("]");
		return builder.toString();
	}
	
	public BranchLengthType getBranchLengthType() {
		int branchLegthType = userOperatorRecoder.getBranchLegthType();
		
		BranchLengthType ret = null;
		
		switch (branchLegthType) {
		case 0:
			ret = BranchLengthType.REAL_TIME;
			break;
		case 1:
			ret = BranchLengthType.MUTATION_COUNT;
			break;
		default:
			ret = BranchLengthType.DIVERGENCE;
			break;
		}
		
		return ret;
	}
}
