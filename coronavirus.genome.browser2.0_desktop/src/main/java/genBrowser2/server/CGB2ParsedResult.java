package genBrowser2.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import genBrowser2.model.minimalism.MinimalismNode;

public class CGB2ParsedResult {

	public MinimalismNode root;

	public byte[] leafRequiredElementInformationArray;

	public LeafRequiredElement[] leafIndex2leafRequiredElementMaps;

	private MinimalismNode[] allNodes;

	public void fastIterateTree(Consumer<MinimalismNode> action) {
		MinimalismNode[] allNodesArray = getAllNodesArray();
		for (MinimalismNode minimalismNode : allNodesArray) {
			action.accept(minimalismNode);
		}
	}

	/**
	 * Fast iterate all nodes in the <b>Global tree</b> to get node of target. <br>
	 * 
	 * Once the target node is obtained, it will directly return value. 
	 * 
	 * @param action
	 * @return empty, if no node meet the command.
	 */
	public Optional<MinimalismNode> fastIterateTree2getNode(Function<MinimalismNode, Boolean> action) {
		MinimalismNode[] allNodesArray = getAllNodesArray();
		for (MinimalismNode minimalismNode : allNodesArray) {
			if (action.apply(minimalismNode)) {
				return Optional.of(minimalismNode);
			}
		}
		
		return Optional.empty();
	}

	private MinimalismNode[] getAllNodesArray() {
		List<MinimalismNode> tempList = new ArrayList<>();
		if (allNodes == null) {
			fastIterateTree(root, node -> {
				tempList.add(node);
			});

			int size = tempList.size();

			allNodes = tempList.toArray(new MinimalismNode[size]);
		}

		return allNodes;
	}

	public void fastIterateTree(MinimalismNode node, Consumer<MinimalismNode> comsumer) {
		comsumer.accept(node);

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				fastIterateTree(children[i], comsumer);
			}
		}
	}

	

}
