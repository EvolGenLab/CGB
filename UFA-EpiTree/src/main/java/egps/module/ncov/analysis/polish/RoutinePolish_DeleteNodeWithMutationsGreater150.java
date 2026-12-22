package egps.module.ncov.analysis.polish;

import static java.util.logging.Level.SEVERE;

import java.util.LinkedList;
import java.util.List;
import java.util.logging.Logger;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.valuable.CGBNodeUtil;

public class RoutinePolish_DeleteNodeWithMutationsGreater150 implements ITreePolishment {

	private static Logger log = Logger.getGlobal();
	public Node4BasicNCov19 runAnalysis(Node4BasicNCov19 root) {

		List<Node4BasicNCov19> nodes2remove = new LinkedList<>();

		iterate2getNodes(root, nodes2remove);

		for (Node4BasicNCov19 node : nodes2remove) {

			CGBNodeUtil.deleteOneNode(node);
			log.log(SEVERE,"{0} is deleted for carrying too many mutations.",node.getCGBID());
		}

		return root;
	}

	private void iterate2getNodes(Node4BasicNCov19 node, List<Node4BasicNCov19> nodes2remove) {

		boolean shouldContinue = true;

		if (node.getMutations().size() > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
			shouldContinue = false;
			nodes2remove.add(node);
		}

		int childCount = node.getChildCount();
		if (shouldContinue && childCount > 0) {
			for (int i = 0; i < childCount; i++) {
				Node4BasicNCov19 child = EvolNodeUtil.getChildrenAt(node, i);
				iterate2getNodes(child, nodes2remove);
			}
		}
	}

	@Override
	public void polish(Node4BasicNCov19 root) {

		runAnalysis(root);
	}

	public static void main(String[] args) throws Exception {
		NCov19Data data = NeededResource4SARSCov2.getPhylogeneticTree();
		new RoutinePolish_DeleteNodeWithMutationsGreater150().polish(data.getRootNode());
	}

}
