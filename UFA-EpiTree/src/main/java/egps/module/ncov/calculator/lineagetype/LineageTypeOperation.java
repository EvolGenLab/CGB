package egps.module.ncov.calculator.lineagetype;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 关于谱系分类的一些相关操作的类</br>
 * 包括文件的读入和判断叶子节点的对应谱系类型
 * 
 * @author yjn
 *
 */
public class LineageTypeOperation {
	/**
	 * 存放接口文件读入的所有谱系分类方式
	 */
	List<LineageClassify> lineages = new ArrayList<LineageClassify>();

	/**
	 * 构造函数，也在该函数进行文件读入处理
	 * 
	 * @throws IOException
	 */
	public LineageTypeOperation(List<String> contents) {
		parse(contents);
	}

	private void parse(List<String> contentFromUrl) {
		/** 临时存放每个lineage的文件读入信息 */
		List<String> lineageFileRead = new ArrayList<String>();

		int size = contentFromUrl.size();
		for (int i = 2; i < size; i++) {
			String string = contentFromUrl.get(i);

			if (string.isEmpty()) {
				LineageClassify lineage = new LineageClassify(lineageFileRead);
				lineages.add(lineage);

				lineageFileRead.clear();
			} else {
				lineageFileRead.add(string);
			}
		}
		
		if (lineageFileRead.size() > 0) {
			LineageClassify lineage = new LineageClassify(lineageFileRead);
			lineages.add(lineage);
		}

	}

	/**
	 * 
	 * 获取谱系分类信息，返回一个Lineage的List,存放着接口文件中所有的谱系分类类型. 当前类型包括： S-D614G L/S 和 A/BC
	 * 
	 * @title getLineages
	 * @createdDate 2020-10-28 14:10
	 * @lastModifiedDate 2020-10-28 14:10
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @return List<LineageClassify>
	 */
	public List<LineageClassify> getLineages() {
		return lineages;
	}

	/**
	 * 
	  * 该函数用于判断叶子节点对应的谱系分类类型</br>
	 * 传入叶子节点所带的虽有突变List<Mutation> ,进行谱系分类的分类体系名</br>
	 * 和分类层 最后将返回在该分类体系中该叶子节点对应的类型名称</br>
	 *  
	 * @title judgeLeaveLineage
	 * @createdDate 2020-10-28 14:40
	 * @lastModifiedDate 2020-10-28 14:40
	 * @author yudalang
	 * @since 1.7
	 *   
	 * @param states
	 * @param lineageTypeName
	 * @param layer : 从1 开始
	 * @return Optional<String>
	 */
	public Optional<String> judgeLeaveLineage(List<StateAfterMutation> states, String lineageTypeName, int layer) {
		LineageClassify lineage;// 选择的分类方式
		LineageClassifyLayer lineageLayer;// 选择的该分类方式下的分类层
		String lineagetype = null;// 该谱系分类下的对应类型
		List<IMutation> involveMutations = new ArrayList<>();
		HashMap<String, List<IMutation>> type2NeedMutation = new HashMap<>();
		List<IMutation> value = new ArrayList<>();
		int size = lineages.size();// 所有的分类谱系个数
		for (int i = 0; i < size; i++) {
			if (lineageTypeName.equals(lineages.get(i).getLineageName())) {// 判断哪个谱系是传入需要进行谱系分类的谱系

				lineage = lineages.get(i);
				if (layer <= lineage.getLineageLayers().size()) {
					for (int a = 0; a < layer; a++) {
						involveMutations.clear();
						type2NeedMutation.clear();
						lineageLayer = lineage.getLineageLayers().get(a);// 取出该谱系要按其进行分类的层

						for (int c = 0; c < lineageLayer.getMutations().size(); c++) {
							involveMutations.add(lineageLayer.getMutations().get(c));
						}
//						involveMutations=lineageLayer.getMutations();
						// 必须要重新put，存放在不同地址，不然clear()时会把原理存的lineageLayer.getType2NeedMutation()也清空
						type2NeedMutation.putAll(lineageLayer.getType2NeedMutation());// 获取每种类型所需突变的map

						for (Entry<String, List<IMutation>> entry : type2NeedMutation.entrySet()) {
							String key = entry.getKey();

//							List<Mutation> value = entry.getValue();

							for (int v = 0; v < entry.getValue().size(); v++) {
								value.add(entry.getValue().get(v));
							}
							List<IMutation> intersection = new ArrayList<>();
							for (int j = 0; j < involveMutations.size(); j++) {
								for (int k = 0; k < states.size(); k++) {
									if (states.get(k).getPosition() == involveMutations.get(j).getPosition()
											&& states.get(k).getInsutePlaceState() == involveMutations.get(j)
													.getDerivedState().charAt(0)) {
										intersection.add(involveMutations.get(j));
									}
								}
							}

							if (intersection.equals(value)) {
								lineagetype = new String(key);
							}
							intersection.clear();
							value.clear();

						}

					}
				}
				if (lineage.typeSubdiveType(layer).contains(lineagetype)) {
					lineagetype = null;
				}
			}

		}

		return Optional.ofNullable(lineagetype);

	}

}
