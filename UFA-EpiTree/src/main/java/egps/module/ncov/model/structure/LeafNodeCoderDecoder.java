package egps.module.ncov.model.structure;

import java.time.LocalDate;
import java.util.Collections;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 
 * 叶子节点的解码编码器
 * 
 * @title LeafNodeCoderDecoder
 * @createdDate
 * @lastModifiedDate 2022-02-22 09:28
 * @author
 * @since 1.7
 *
 */
public class LeafNodeCoderDecoder<T extends Node4BasicNCov19> extends BaseNCov19NodeCoderDecoder<T> {
	private Logger log = Logger.getLogger(LeafNodeCoderDecoder.class.getName());
	protected static final int INDEX_MUTATION = 1;
	protected static final int INDEX_DATE = 2;
	private static final int INDEX_SEXUAL = 3;
	private static final int INDEX_AGE = 4;
	private static final int INDEX_COUNTRY_CODE = 5;
	private static final int INDEX_PROVINCE = 6;

	private int outgroupIndex = 0;
	private Map<String, Integer> leafNameIndexMap;
	List<AccessionNumberBean> accessionNumberBeans = new LinkedList<>();

	public LeafNodeCoderDecoder(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
		super(clzToCreateNode);
		this.localDatePool = localDatePool;
	}

	/**
	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点 名字是leafName，key用的是accession
	 * 
	 * @param leafNameIndexMap
	 */
	public LeafNodeCoderDecoder(Map<String, Integer> leafNameIndexMap) {
		super(null);
		this.leafNameIndexMap = leafNameIndexMap;
	}

	@Override
	public String codeNode(Node4BasicNCov19 inputNode) {
		Node4BasicNCov19 node = (Node4BasicNCov19) inputNode;

		StringJoiner sb = new StringJoiner(":");
		// ==========第1个名字，mainDataFile中是index表示===============

		String name = node.getName();
		String accessionNumber = node.getAccessionNumber();
		Integer index = null;

		// yjn:因为有些样本没有isolate name，所以要赋值一个，所以在这里先获取一下国家和年份信息
		String countryName="";
		String yearString = "";
		// 没有日期就意味着是个外群
		if (node.getLocalDate() != null) {
			countryName=node.getCountryName();
			yearString = String.valueOf(node.getLocalDate().getYear());
		}

		// yjn:有发现没有isolate name的样本,需要赋值一下name
		if (name == null || name.isEmpty()) {
			StringBuilder nameBuilder = new StringBuilder();
			nameBuilder.append(countryName).append("/");
			nameBuilder.append(accessionNumber).append("/");
			nameBuilder.append(yearString);
			name = nameBuilder.toString();
			//log.log(Level.INFO, "{0} leaf node don not have a name!", new Object[] { accessionNumber });
		}

		// 外群的index赋值不太一样
		if (name.startsWith(NeededResource4SARSCov2.OUTGROUP_PREFIX)) {
			outgroupIndex--;
			index = outgroupIndex;
		} else {
			index = leafNameIndexMap.get(accessionNumber);
		}

		if (index == null) {
			throw new IllegalArgumentException("Can not found: acc:" + accessionNumber + "\tName: " + node.getName());
		}

		AccessionNumberBean accessionNumberBean = new AccessionNumberBean();
		accessionNumberBean.index = index;
		accessionNumberBean.accessionNumber = accessionNumber;
		// 真实的name是给生成accessionFile用的
		accessionNumberBean.isolateName = name;
		accessionNumberBeans.add(accessionNumberBean);

		// mainDataFile的name用的是index
		name = String.valueOf(index);
		sb.add(name);

		// ===============第2个突变=====================
		String mutations = codeStringForMutationInfor(node.getMutations());
		sb.add(mutations);

		// ===============第3个日期=====================
		if (node.getLocalDate() == null) {
			sb.add("");
		} else {
			String date = codeString4date(node.getLocalDate());
			sb.add(date);
		}

		// ================第4个性别=======================
		char sexual = node.getSexual();

		if (sexual == 'F' || sexual == 'M') {
			sb.add(String.valueOf(sexual));
		} else {
			sb.add("");
		}
		// ================第5个年龄==========================
		double age = node.getAge();
		if (age >= 0) {
			sb.add(doubleTransInteger(age));
		} else {
			sb.add("");
		}
		// ==============第6个国家代码======================
		
		int countryCode = node.getCountryCode();

		// 没有日期就意味着是个外群
		if (node.getLocalDate() == null) {
			sb.add("");
		} else {
			sb.add(String.valueOf(countryCode));
		}


		// =================第7个省份=================
		String province = node.getProvince();
		if (province == null) {
			sb.add("");
		} else {
			sb.add(province);
		}

		return sb.toString();
	}

	@Override
	public void parseNode(T node, String str) {

		String[] split = EGPSStringUtil.split(str, COLON, 7);

		// 第一个是name的索引
		node.setName(split[INDEX_NAME]);
		// 第二个是突变
		List<IMutation4Rec> mutations = assignMutation(split[INDEX_MUTATION]);
		node.setMutations(mutations);
		// 第三个是日期
		LocalDate parse = null;
		String dateString = split[INDEX_DATE];
		if (!dateString.isEmpty()) {
			parse = parseString2date(dateString);
		}
		node.setLocalDate(parse);
		// 第四个是性别
		String sexualString = split[INDEX_SEXUAL];
		if (sexualString.isEmpty()) {
			node.setSexual(' ');
		} else {
			node.setSexual(sexualString.charAt(0));
		}
		// 第五个是年龄
		node.setAge(getDouble(split[INDEX_AGE]));
		// 第六个是国家代码
		node.setCountryCode(getInteger(split[INDEX_COUNTRY_CODE]));
		// 第七个是省份代码
		node.setProvince(split[INDEX_PROVINCE]);

	}

	public List<String> getOutputInforStrings(boolean isFormat2) {
		Collections.sort(accessionNumberBeans);
		List<String> list = new LinkedList<>();
		StringBuilder stringBuilder = new StringBuilder();

		if (isFormat2) {
			Iterator<AccessionNumberBean> iterator = accessionNumberBeans.iterator();
			AccessionNumberBean next = iterator.next();
			int prev = next.index;
			stringBuilder.append(next.isolateName).append("\t");
			stringBuilder.append(next.accessionNumber);
			list.add(stringBuilder.toString());

			while (iterator.hasNext()) {
				AccessionNumberBean next2 = iterator.next();
				int curr = next2.index;

				int diff = curr - prev;
				if (diff > 1) {
					for (int i = 1; i < diff; i++) {
						list.add("");
					}
				}
				stringBuilder.setLength(0);
				stringBuilder.append(next2.isolateName).append("\t");
				stringBuilder.append(next2.accessionNumber);
				list.add(stringBuilder.toString());

				prev = curr;
			}
		} else {
			for (AccessionNumberBean bean : accessionNumberBeans) {
				stringBuilder.setLength(0);
				stringBuilder.append(bean.index.toString()).append("\t");
				stringBuilder.append(bean.isolateName).append("\t");
				stringBuilder.append(bean.accessionNumber);
				list.add(stringBuilder.toString());
			}
		}
		return list;
	}

}
