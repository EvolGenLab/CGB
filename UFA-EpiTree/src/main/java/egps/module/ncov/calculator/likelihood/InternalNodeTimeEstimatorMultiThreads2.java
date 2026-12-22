package egps.module.ncov.calculator.likelihood;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

import egps.module.evoltree.EvolNodeUtil;

/**
 * 这个是在推断时间时将一些大的子clade作为根进行时间推断，但是还有问题，没有使用
* @author zjw
* @date 2023年9月1日
*类说明
 */
public class InternalNodeTimeEstimatorMultiThreads2 extends InternalNodeTimeEstimator {

	private Set<String> internalNodes2concurrence = new HashSet<>(Arrays.asList("CGB35.121","CGB2437061.3053091","CGB33495.66679","CGB166.178"));

	protected InternalNodeTimeEstimatorMultiThreads2(LocalDate earliestDate) {
		super(earliestDate);
	}


	@Override
	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4Likelihood root) {
		prepareData4computation(root, Optional.empty());

		//internalNodes2concurrence列表中的clade使用多线程并行计算
		List<Node4Likelihood> clades4concurrence = new ArrayList<>();
		EvolNodeUtil.recursiveIterateTreeIF(sarsCov2MRCA, node ->{
			if (internalNodes2concurrence.contains(node.getCGBID())) {
				clades4concurrence.add(node);
			}
		});
		
		log.log(Level.FINEST , "Total size is {0}" , root.getSize());
		log.log(Level.INFO, "We dispatch tasks to {0} threads with nodes {1} ", new Object[] {clades4concurrence.size(),  internalNodes2concurrence.toString()});
		for (Node4Likelihood node4Likelihood : clades4concurrence) {
			log.log(Level.FINEST , "Node {0} , and size is {1}" , new Object[] { node4Likelihood.getCGBID() , node4Likelihood.getSize() });
		}
		
		// ================= core function here===========================
		// *********后续遍历，初始化似然值**********
		int numOfThread = clades4concurrence.size();
		final CountDownLatch latch = new CountDownLatch(numOfThread);
		ExecutorService executor = Executors.newCachedThreadPool();
		
		//对几个互不相干的clade，使用多线程进行后序遍历，初始化似然值。从而达到加速的目的。
		for (Node4Likelihood node : clades4concurrence) {
			Runnable thread = () -> {
				int maxNumOfConsideredDaysInOneClade = (int) ChronoUnit.DAYS.between(node.getLocalDate(), mostRecentCollectionDate);
				onlyInitialTabulatedMaxLogLikelihood(node,maxNumOfConsideredDaysInOneClade+120);
				onlySetEstimatedDate(node,Optional.empty());
				latch.countDown();
				
				log.finest("One thread accomplished initialTabulatedMaxLogLikelihood");
			};
			executor.execute(thread);
		}
		
		//等待多线程的每个线程运行完毕
		try {
			latch.await();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		
		//修改shouldOneNodeNotInitializeTabulatedMaxLogLikelihood这个function,如果节点在internalNodes2concurrence列表中，就返回true
		shouldOneNodeNotInitializeTabulatedMaxLogLikelihood = node -> {
			if (internalNodes2concurrence.contains(node.getCGBID())) {
				return true;
			}else {
				return node.getChildCount() == 0;
			}
		};

		
		for (Node4Likelihood node : clades4concurrence) {
			RefreshDayIndex((Node4Likelihood)node.getParent());						
		}
		
		//将剩余没有初始化的似然值的节点进行似然值初始化。过程中已经初始化过的internalNodes2concurrence列表中的节点会跳过。
		onlyInitialTabulatedMaxLogLikelihood(sarsCov2MRCA,maxNumOfConsideredDays);	

		//Function<Node4BasicNCov19, Boolean> backupFunction = shouldOneNodeTrackBack;
		shouldOneNodeTrackBack = node ->{
			if (internalNodes2concurrence.contains(node.getCGBID())) {
				return false;
			}else {
				return node.getChildCount() > 0;
			}
		};
		//先把除了internalNodes2concurrence里的clade之外的节点推断好时间，包括树的根部
		onlySetEstimatedDate2(sarsCov2MRCA, Optional.empty());

		return root;
	}
	
	
	protected void RefreshDayIndex(Node4Likelihood node) {
		
		int childCount = node.getChildCount();
		if (childCount > 0) {
			int eariestDayIndex = 0;
			for (int i = 0; i < childCount; i++) {
				Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, i);

				int currentDayIndex = 0;
				if (child.getChildCount() == 0 ||
						shouldOneNodeNotInitializeTabulatedMaxLogLikelihood.apply(child)) {
					currentDayIndex = child.getDayIndex();
				} else {
					currentDayIndex = (int) child.getDoubleVariable();
				}
				if (currentDayIndex > eariestDayIndex) {
					eariestDayIndex = currentDayIndex;
				}
			}
			node.setDoubleVariable(eariestDayIndex + MIN_BRANCH_LENGTH_INDAYS);

	}
		
		if(node.equals(sarsCov2MRCA)) {
			return;
		}
		RefreshDayIndex((Node4Likelihood)node.getParent());

	}
}
