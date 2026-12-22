package egps.module.ncov.calculator.lineagetype;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;

import egps.module.evoltree.mutation.IMutation;

/**
 * 谱系分类对象</br>
 * 属性：</br>
 * 谱系名lineageName</br>
 * 每个谱系可能对应多层分类体系List<LineageLayer></br>
 * 
 * @author yjn
 *
 */
public class LineageClassify {
	/** 谱系分类系统的名字*/
	String lineageName;
	/**  谱系下面对应的多层分类体系 */
	List<LineageClassifyLayer> lineageLayers = new ArrayList<LineageClassifyLayer>();
	/** 类型名对应状态 */
	HashMap<String, List<MutationState>> typeName2MutationStateMap = new HashMap<>();

	LineageClassify(List<String> lineageFileRead) {
		String[] array = lineageFileRead.get(0).split(" ");
		lineageName = array[1];
		// System.out.println(lineageName);
		for (int i = 1; i < lineageFileRead.size(); i++) {
			lineageLayers.add(new LineageClassifyLayer(lineageFileRead.get(i)));
			// System.out.println(lineageFileRead.get(i));
		}

	}

	public HashMap<String, List<IMutation>> getType2NeedMutation(int layer) {
		HashMap<String, List<IMutation>> type2NeedMutation = new HashMap<>();// 类型名对应需要发生的突变
		HashMap<String, List<IMutation>> lastType2NeedMutation = new HashMap<>();// 类型名对应需要发生的突变
		for (int i = 0; i < layer; i++) {
			type2NeedMutation.putAll(getLineageLayers().get(i).getType2NeedMutation());
		}
		if (layer > 0) {
			List<String> typeSubdiveType = typeSubdiveType(layer);
			for (Entry<String, List<IMutation>> entry : type2NeedMutation.entrySet()) {
				if (!typeSubdiveType.contains(entry.getKey())) {
					lastType2NeedMutation.put(entry.getKey(), entry.getValue());
				}
			}
		}
		return lastType2NeedMutation;

	}

	public HashMap<String, List<MutationState>> getTypeName2MutationStateMap() {
		for (int i = 0; i < lineageLayers.size(); i++) {
			typeName2MutationStateMap.putAll(lineageLayers.get(i).typeName2MutationStateMap);
		}
		return typeName2MutationStateMap;
	}

	/**
	 * 传入目前分类对应的层数，返回一个被subdive的类型名称的列表</br>
	 * 例：L如果在第二次层被细分成了L1,L2，那么在传入layer为2时,L会被加入列表
	 * 
	 * @param layer
	 * @return
	 */
	public List<String> typeSubdiveType(int layer) {
		List<String> typeSubdiveType = new ArrayList<String>();

		for (int i = 0; i < layer - 1; i++) {
			LineageClassifyLayer lineageClassifyLayer = lineageLayers.get(i);
			for (Entry<String, List<IMutation>> entryLayer1 : lineageClassifyLayer.type2NeedMutation.entrySet()) {
				LineageClassifyLayer lineageClassifyLayer2 = lineageLayers.get(i + 1);
				int count = 0;
				for (Entry<String, List<IMutation>> entryLayer2 : lineageClassifyLayer2.type2NeedMutation.entrySet()) {
					if (entryLayer2.getValue().containsAll(entryLayer1.getValue())) {
						count++;
					}
				}
				if (count == lineageClassifyLayer2.type2NeedMutation.size()) {
					typeSubdiveType.add(entryLayer1.getKey());
				}

			}
		}
		return typeSubdiveType;
	}

	public String getLineageName() {
		return lineageName;
	}

	public List<LineageClassifyLayer> getLineageLayers() {
		return lineageLayers;
	}
}
