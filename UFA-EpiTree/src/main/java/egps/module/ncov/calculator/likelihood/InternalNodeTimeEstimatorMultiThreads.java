package egps.module.ncov.calculator.likelihood;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.logging.Level;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.EvolTreeOperator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.structure.Node4BasicNCov19;

/**
 * 这里写一个注释：这个是时间推断的主要的类。
 * 
 * @author yudalang
 *
 */
public class InternalNodeTimeEstimatorMultiThreads extends InternalNodeTimeEstimator {

	// 在树上的位置是依次从上往下，根据20260101版本重新定的
	/**
	 * <pre>
	 * CGBID size 
	 * CGB166.178 231,073 
	 * CGB35319.392354 107,271 
	 * CGB580055.1655009	165,706 
	 * CGB732793.1336679 120,129 
	 * CGB736525.812864 229,535 
	 * CGB531065.594730	542,918 
	 * CGB591827.884127 725,570 
	 * CGB33495.66679 717,442 
	 * CGB2437061.3169559	741,911 
	 * CGB4416518.5239798 893,406 
	 * CGB3300497.4511994 71,956
	 * CGB3432690.3460156 14,445 
	 * CGB3264309.3353961 19,156 
	 * CGB3353975.3354064 25,219
	 * CGB3092442.3405921 80,390 
	 * CGB3241739.3252055 222,478 
	 * CGB4098934.4232877	259,515 
	 * CGB3303389.3329378 273,974 
	 * CGB3264692.3298543 621,159 
	 * The number of remaining nodes 442,002
	 * </pre>
	 */
	private Set<String> internalNodes2concurrence = new HashSet<>(Arrays.asList("CGB166.178", "CGB35319.392354",
			"CGB580055.1655009", "CGB732793.1336679", "CGB736525.812864", "CGB531065.594730", "CGB591827.884127",
			"CGB33495.66679", "CGB2437061.3169559", "CGB4416518.5239798", "CGB3300497.4511994", "CGB3432690.3460156",
			"CGB3264309.3353961", "CGB3353975.3354064", "CGB3092442.3405921", "CGB3241739.3252055",
			"CGB4098934.4232877", "CGB3303389.3329378", "CGB3264692.3298543"));

	protected InternalNodeTimeEstimatorMultiThreads(LocalDate earliestDate) {
		super(earliestDate);
	}

	/**
	 * 多线程计算推断时间，计算置信区间
	 */
	@Override
	public Node4Likelihood calculateLikelihood(Node4Likelihood root) {
		prepareData4computation(root, Optional.empty());

		//internalNodes2concurrence列表中的clade使用多线程并行计算
		List<Node4Likelihood> clades4concurrence = filterInternalNodes();
		Set<String> clades4concurrenceWithCGBID = new HashSet<>();
		for(Node4Likelihood node : clades4concurrence) {
			clades4concurrenceWithCGBID.add(node.getCGBID());
		}
		
		log.log(Level.FINEST , "Total size is {0}" , root.getSize());
		log.log(Level.INFO, "We dispatch tasks to {0} threads with nodes {1} ", new Object[] {clades4concurrence.size(),  clades4concurrenceWithCGBID.toString()});
		for (Node4Likelihood node4Likelihood : clades4concurrence) {
			log.log(Level.FINEST , "Node {0} , and size is {1}" , new Object[] { node4Likelihood.getCGBID() , node4Likelihood.getSize() });
		}
		
		// 当其中一个线程报错，整个程序停止运行
		Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
			throwable.printStackTrace();
			System.exit(1); // 停止程序
		});
		// ================= core function here===========================
		// *********后续遍历，初始化似然值**********
		int numOfThread = clades4concurrence.size();
		// 根据clade的size进行排序
		Collections.sort(clades4concurrence, new NodeSizeComparator());
		final CountDownLatch latch = new CountDownLatch(numOfThread);
		ExecutorService executor = Executors.newCachedThreadPool();
		
		//对几个互不相干的clade，使用多线程进行后序遍历，初始化似然值。从而达到加速的目的。
		for (Node4Likelihood node : clades4concurrence) {
			Runnable thread = () -> {
				
				initialTabulatedMaxLogLikelihood(node);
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
			if (clades4concurrenceWithCGBID.contains(node.getCGBID())) {
				return true;
			}else {
				return node.getChildCount() == 0;
			}
		};
		//将剩余没有初始化的似然值的节点进行似然值初始化。过程中已经初始化过的internalNodes2concurrence列表中的节点会跳过。
		initialTabulatedMaxLogLikelihood(sarsCov2MRCA);
		
		log.finest("Main thread accomplished initialTabulatedMaxLogLikelihood");
		// ***************前序遍历，推断时间*************
		Function<Node4BasicNCov19, Boolean> backupFunction = shouldOneNodeTrackBack;
		
		//重写这个Function
		shouldOneNodeTrackBack = node ->{
			if (clades4concurrenceWithCGBID.contains(node.getCGBID())) {
				return false;
			}else {
				return node.getChildCount() > 0;
			}
		};
		
		//先把除了internalNodes2concurrence里的clade之外的节点推断好时间，包括树的根部
		setEstimatedDate(sarsCov2MRCA, Optional.empty());
		
		
		log.finest("Main thread accomplished setEstimatedDate");
		final CountDownLatch latch2 = new CountDownLatch(numOfThread);
		shouldOneNodeTrackBack = backupFunction;
		//多线程推断internalNodes2concurrence
		for (Node4Likelihood node : clades4concurrence) {
			Runnable thread = () -> {
				trackBack(node);
				latch2.countDown();
				log.finest("One thread accomplished setEstimatedDate");
			};
			executor.execute(thread);
		}
		executor.shutdown();
		try {
			latch2.await();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		// =================core function here===========================
		return root;
	}

	/**
	 * 多线程计算推断时间，不计算置信区间
	 */
	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4Likelihood root) {
		prepareData4computation(root, Optional.empty());

//		// 获取当前JVM的运行时对象
//        Runtime runtime = Runtime.getRuntime();
//        // 执行代码之前的内存使用情况
//        long beforeMemory = runtime.totalMemory() - runtime.freeMemory();
//        System.out.println("内存使用情况 (MB) - Before: " + beforeMemory / (1024 * 1024));
		
		//internalNodes2concurrence列表中的clade使用多线程并行计算
		List<Node4Likelihood> clades4concurrence = filterInternalNodes();
		Set<String> clades4concurrenceWithCGBID = new HashSet<>();
		for(Node4Likelihood node : clades4concurrence) {
			clades4concurrenceWithCGBID.add(node.getCGBID());
		}
		
		log.log(Level.FINEST , "Total size is {0}" , root.getSize());
		log.log(Level.INFO, "We dispatch tasks to {0} threads with nodes {1} ", new Object[] {clades4concurrence.size(),  clades4concurrenceWithCGBID.toString()});
		for (Node4Likelihood node4Likelihood : clades4concurrence) {
			log.log(Level.FINEST , "Node {0} , and size is {1}" , new Object[] { node4Likelihood.getCGBID() , node4Likelihood.getSize() });
		}
		
		// 当其中一个线程报错，整个程序停止运行
		Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
			throwable.printStackTrace();
			System.exit(1); // 停止程序
		});
		// ================= core function here===========================
		// *********后续遍历，初始化似然值**********
		int numOfThread = clades4concurrence.size();
		// 根据clade的size进行排序
		Collections.sort(clades4concurrence, new NodeSizeComparator());
		final CountDownLatch latch = new CountDownLatch(numOfThread);
		ExecutorService executor = Executors.newCachedThreadPool();
		
		//对几个互不相干的clade，使用多线程进行后序遍历，初始化似然值。从而达到加速的目的。
		for (Node4Likelihood node : clades4concurrence) {
			Runnable thread = () -> {
				
				onlyInitialTabulatedMaxLogLikelihood(node);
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
			if (clades4concurrenceWithCGBID.contains(node.getCGBID())) {
				return true;
			}else {
				return node.getChildCount() == 0;
			}
		};
		//将剩余没有初始化的似然值的节点进行似然值初始化。过程中已经初始化过的internalNodes2concurrence列表中的节点会跳过。
		onlyInitialTabulatedMaxLogLikelihood(sarsCov2MRCA);

		
//		long afterMemory = runtime.totalMemory() - runtime.freeMemory();
//        System.out.println("内存使用情况 (MB) - After: " + afterMemory / (1024 * 1024));
		
		log.finest("Main thread accomplished initialTabulatedMaxLogLikelihood");
		// ***************前序遍历，推断时间*************
		Function<Node4BasicNCov19, Boolean> backupFunction = shouldOneNodeTrackBack;
		
		//重写这个Function
		shouldOneNodeTrackBack = node ->{
			if (clades4concurrenceWithCGBID.contains(node.getCGBID())) {
				return false;
			}else {
				return node.getChildCount() > 0;
			}
		};
		
		//先把除了internalNodes2concurrence里的clade之外的节点推断好时间，包括树的根部
		onlySetEstimatedDate(sarsCov2MRCA, Optional.empty());
		
		
		log.finest("Main thread accomplished setEstimatedDate");
		final CountDownLatch latch2 = new CountDownLatch(numOfThread);
		shouldOneNodeTrackBack = backupFunction;
		//多线程推断internalNodes2concurrence
		for (Node4Likelihood node : clades4concurrence) {
			Runnable thread = () -> {
				trackBackToAssignDate(node);
				latch2.countDown();
				log.finest("One thread accomplished setEstimatedDate");
			};
			executor.execute(thread);
		}
		executor.shutdown();
		try {
			latch2.await();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		// =================core function here===========================
		return root;
	}
	
	/**
	 * 在推断置信区间之前，有可能因为polish的原因，导致之前预先设定的加速的内节点不存在，或者两个内节点
	 * 在同一个lineage下，所以需要进行一下筛选
	 * @return
	 */
	private List<Node4Likelihood> filterInternalNodes() {
		
		//先保证用于多线程加速的节点都在树上
		List<Node4Likelihood> internalNodesInCGB = new ArrayList<>();
		List<String> internalNodesCGBID = new ArrayList<>();
		EvolNodeUtil.recursiveIterateTreeIF(sarsCov2MRCA, node ->{
			if (internalNodes2concurrence.contains(node.getCGBID())) {
				internalNodesInCGB.add(node);
				internalNodesCGBID.add(node.getCGBID());
			}
		});
		if(internalNodes2concurrence.size() != internalNodesInCGB.size()) {
			System.out.println("Some internal nodes are missing! Please set some new internal nodes for infering time!");
			StringBuilder sBuilder = new StringBuilder();
			sBuilder.append("Missing inernal nodes are ");
			for(String cgbid : internalNodes2concurrence) {
				if (!internalNodesCGBID.contains(cgbid)) {
					sBuilder.append(cgbid).append(" ");
				}
			}
			System.out.println(sBuilder.toString());
		}		
		
		//查看这些多线程加速的内节点是否在同一个谱系下，如果在的话只保留一个，防止线程之间冲突
		List<Node4Likelihood> node2Remove = new ArrayList<>();
		for(Node4Likelihood node1 : internalNodesInCGB) {
			for(Node4Likelihood node2 : internalNodesInCGB) {
				if(!node1.equals(node2)) {
					Node4Likelihood mrca=EvolTreeOperator.getMostRecentCommonAncestor(node1, node2);
					if(mrca.equals(node1)) {
						node2Remove.add(node2);
					}else if(mrca.equals(node2)){
						node2Remove.add(node1);
					}
				}
			}
		}
		
		Iterator<Node4Likelihood> iterator = internalNodesInCGB.iterator();
		while (iterator.hasNext()) {			
			Node4Likelihood node = iterator.next();
			if(node2Remove.contains(node)) {
				iterator.remove();
			}
		}
		
		if(node2Remove.size() > 0) {
			System.out.println("Some internal nodes are in a lineage! Please set some new internal nodes for infering time!");
		}
		
		return internalNodesInCGB;
	}
	
	private class NodeSizeComparator implements Comparator<Node4Likelihood> {
	    @Override
	    public int compare(Node4Likelihood node1, Node4Likelihood node2) {
	        return Integer.compare(node2.getSize(), node1.getSize());
	    }
	}
	
}
