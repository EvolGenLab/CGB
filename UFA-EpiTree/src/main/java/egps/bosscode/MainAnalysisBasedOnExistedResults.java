package egps.bosscode;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import egps.common.util.EGPSTimeUtil;
import egps.module.msaoperator.alignment.sequence.Sequence;
import egps.readonlydata.BasicNeedDataObtainer;

public class MainAnalysisBasedOnExistedResults extends MainAnalysis {
	public static boolean isRefining = false; // If it's isRefining, only do one circle of calculation.
	
	public int countCase01 = 0;
	public int countCase02 = 0;
	public int countCase03 = 0;
	public int countCase04 = 0;
	
	@Override
	public void analysis() {
		System.out.println("Wrong calling.... Please use the analysis(Node analysisNode).");
	}
	
	protected void removeBackMut_mergeNeighbors(Node root, File dataInfoFile) {
		String refGenomeSequence = new BasicNeedDataObtainer().getRefGenomeSequence();
		refGenome = new Sequence(referenceGenomeID, refGenomeSequence);
		
		virusStrainsInfo.setFile(dataInfoFile);
		virusStrainsInfo.loadVirusStrainsInfo();
		
		System.out.println("virusStrainsInfo.size = " + virusStrainsInfo.getNumOfStrains());
		
		try {
			earliestConsideredDate = dateFormat.parse(earliestConsideredDateString);
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		presentTime = EGPSTimeUtil.localDate2Date(virusStrainsInfo.getMostRecentCollectionDate());
		maxNumOfConsideredDays = getDiffDays(earliestConsideredDate, presentTime);
		
		ga.setGenealogy(root, true);
		setTree(root);
		
		boolean successful = associateVirusStrainWithLeaf(root_hcov19, virusStrainsInfo);
		if (!successful) {
			throw new IllegalArgumentException("Some seq information cannot be found in the " + dataInfoFile);
		}
		
		setMutSize(root_hcov19);
		
		initialNodeID(root_hcov19);
		String CGB4Root = getID4CGB(root_hcov19);
		System.out.println("Example: CGB4Root = " + CGB4Root);
		
		Date currentDate = Calendar.getInstance().getTime();
		System.out.println("BackMutRemover was started at " + detailedDateFormat.format(currentDate));
		
		System.out.println("Checking back mutations 01");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = " + countCase03 + " countCase04 = " + countCase04);
		System.out.println();
		
		System.out.println("Checking back mutations 02");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = " + countCase03 + " countCase04 = " + countCase04);
		System.out.println();
		
		System.out.println("Checking back mutations 03");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = " + countCase03 + " countCase04 = " + countCase04);
		System.out.println();
		
		System.out.println("Checking back mutations 04");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = " + countCase03 + " countCase04 = " + countCase04);
		System.out.println();
		
		System.out.println("Searching neighboring mutations 01");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();
		
		System.out.println("Searching neighboring mutations 02");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();
		
		System.out.println("Searching neighboring mutations 03");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();
		
		System.out.println("Searching neighboring mutations 04");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();
		
		System.out.println("Searching neighboring mutations 05");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();
		
	}
	
	protected void checkBackMut(Node node) {
		
		if (node != root_hcov19 && node.getParent() != root_hcov19) {
			List<Mutation> listOfMutations = node.getBranch().getUserObject();
			int numOfMuts = listOfMutations.size();
			
			for (int i = numOfMuts - 1; i >= 0; i --) {
				Mutation backMut = listOfMutations.get(i);
				
				int backMutPosition = backMut.getPosition();
				
				Node target = node;
				Mutation targetMut = null;
				
				/**
				 * yudalang注释：针对这个节点带有的每个突变，从当前往root方向走，都看一遍，如果找到相同位置突变的节点
				 * 就处理一下。
				 * 注意它只是找一次这种相同位置的节点。所以需要有多轮。
				 * 那么这里有一个问题： 为什么这里就是circle01 . circle02 . circle03 这样形式。
				 *                  如果想要把所有的这种都找出来，那为什么不
				 *                  直接while到 countCase01等变量不再增加不就好了？
				 */
				boolean handlingNeeded = true;
				while ( (target != root_hcov19) && (target.getParent() != root_hcov19) ) {
					target = target.getParent();
					
					List<Mutation> listOfTargetMutations = target.getBranch().getUserObject();
					if (listOfTargetMutations.size() > 0) {
						boolean found = false;
						for (int j = 0; j < listOfTargetMutations.size(); j ++) {
							targetMut = listOfTargetMutations.get(j);
							if (targetMut.getPosition() == backMutPosition) {
								found = true;
								break;
							}
						}
						
						if (! found) handlingNeeded = false;
						
						break;
					}
				}
				
				if (handlingNeeded && targetMut != null) {
					
					handleBackMut(node, target, backMut, targetMut);
					
				}
			}
		}
		
		for (int i = 0; i < node.getChildCount(); i ++) {
			checkBackMut(node.getChildAt(i));
		}
	}
	
	/**
	 * @title handleBackMut
	 * @createdDate 2021-01-26 10:20
	 * @lastModifiedDate 2021-01-26 10:20
	 * @author yudalang
	 * @since 1.7
	 *   
	 * @param nodeWithBackMut
	 * @param ancestralNodeWithFirstMut
	 * @param backMut : 对应nodeWithBackMut
	 * @param targetMut : 对应ancestralNodeWithFirstMut
	 */
	protected void handleBackMut(Node nodeWithBackMut, Node ancestralNodeWithFirstMut, Mutation backMut, Mutation targetMut) {
		
		if (isBackMuts(targetMut, backMut)) {
			
			Node parent = nodeWithBackMut.getParent();
			
			if (parent == ancestralNodeWithFirstMut && parent.getChildCount() == 2) { // The simplest case
				
				List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
				listOfMutations01.remove(backMut);
				
				List<Mutation> listOfMutations02 = ancestralNodeWithFirstMut.getBranch().getUserObject();
				listOfMutations02.remove(targetMut);
				
				Node sisterNode = parent.getChildAt(0);
				if (sisterNode == nodeWithBackMut) {
					sisterNode = parent.getChildAt(1);
				}
				
				List<Mutation> listOfMutations03 = sisterNode.getBranch().getUserObject();
				listOfMutations03.add(targetMut);
				
				countCase01 ++;
				
				/**
				 *
				 * yudalang注释：
				 * 为什么这里报出一大堆 size 等于 0 ？它至少是1 啊？
				 * 估计是被上一轮处理过，然后这个所有的size属性没有重新个被赋值。
				 * 那么问题来了，这个变量打印出来根本没有什么意义。
				 */
				System.out.println("Case01: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut));
			}
			else {
				detachNodeWithBackMut(nodeWithBackMut);
				
				reconnectNodeWithBackMut(nodeWithBackMut, ancestralNodeWithFirstMut, backMut, targetMut);
				
				countCase02 ++;
				
				System.out.println("Case02: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut));
			}
		}
		else { // ! targetMut.ancestralAllele.equals(backMut.derivedAllele)
			
			if (ancestralNodeWithFirstMut != root_hcov19) {
				
				Node parent = nodeWithBackMut.getParent();
				
				if (targetMut.derivedAllele.length() == backMut.ancestralAllele.length()) {
					
					if (parent == ancestralNodeWithFirstMut && parent.getChildCount() == 2) { // The simplest case
						int mutPos = backMut.getPosition();
						Mutation newMut = new Mutation(mutPos, targetMut.ancestralAllele, backMut.derivedAllele);
						
						List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
						listOfMutations01.remove(backMut);
						listOfMutations01.add(newMut);
						
						List<Mutation> listOfMutations02 = ancestralNodeWithFirstMut.getBranch().getUserObject();
						listOfMutations02.remove(targetMut);
						
						Node sisterNode = parent.getChildAt(0);
						if (sisterNode == nodeWithBackMut) {
							sisterNode = parent.getChildAt(1);
						}
						
						List<Mutation> listOfMutations03 = sisterNode.getBranch().getUserObject();
						listOfMutations03.add(targetMut);
						
						countCase03 ++;
						
						System.out.println("Case03.1: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut));
					}
					else {
						
						Node parentOfAncestralNodeWithFirstMut = ancestralNodeWithFirstMut.getParent();
						
						detachNodeWithBackMut(nodeWithBackMut);
						
						List<Mutation> listOfTargetMutations = ancestralNodeWithFirstMut.getBranch().getUserObject();
						
						if (listOfTargetMutations.size() == 1) { // Have only one mutation
							
							int mutPos = backMut.getPosition();
							
							Mutation newMut = new Mutation(mutPos, targetMut.ancestralAllele, backMut.derivedAllele);
							
							List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
							listOfMutations01.remove(backMut);
							listOfMutations01.add(newMut);
							
							parentOfAncestralNodeWithFirstMut.addChild(nodeWithBackMut);
							
							countCase03 ++;
							System.out.println("Case03: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut) + " ***");
							
						}
						else {
							int mutPos = backMut.getPosition();
							
							Mutation newMut = new Mutation(mutPos, targetMut.ancestralAllele, backMut.derivedAllele);
							
							List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
							listOfMutations01.remove(backMut);
							listOfMutations01.add(newMut);
							
							Node midNode = new DefaultNode();
							if (parentOfAncestralNodeWithFirstMut.getDayIndex() != -1) {
								midNode.setDayIndex( parentOfAncestralNodeWithFirstMut.getDayIndex() - 1);
								midNode.setDate( getDate(parentOfAncestralNodeWithFirstMut.getDayIndex() - 1) );
							}
							
							List<Mutation> listOfNoConsideredMutations = midNode.getBranch().getUserObject();
							
							for (int i = listOfTargetMutations.size() - 1; i >= 0; i --) {
								Mutation mut = listOfTargetMutations.get(i);
								if (mut.getPosition() != targetMut.getPosition()) {
									listOfNoConsideredMutations.add(mut);
								}
							}
							
							listOfTargetMutations.clear();
							listOfTargetMutations.add( targetMut );
							
							parentOfAncestralNodeWithFirstMut.removeChild( ancestralNodeWithFirstMut );
							
							parentOfAncestralNodeWithFirstMut.addChild(midNode);
							
							midNode.addChild(ancestralNodeWithFirstMut);
							midNode.addChild(nodeWithBackMut);
							
							countCase04 ++;
							System.out.println("Case04: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut) + " ***");
						}
					}
				}
				else {
					// Nothing needs to be changed.
				}
			}
		}
		
	}
	
	protected void reconnectNodeWithBackMut(Node nodeWithBackMut, Node ancestralNodeWithFirstMut, Mutation backMut, Mutation targetMut) {
		
		List<Mutation> mutsOfAncestralNode = ancestralNodeWithFirstMut.getBranch().getUserObject();
		
		Node parentOfAncestralNodeWithFirstMut = ancestralNodeWithFirstMut.getParent();
		
		if (mutsOfAncestralNode.size() == 1) {
			
			List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
			listOfMutations01.remove(backMut);
			
			parentOfAncestralNodeWithFirstMut.addChild(nodeWithBackMut);
			
			countCase01 ++;
			System.out.println("Case01.1: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut));
		}
		else {
			Node midNode = new DefaultNode();
			
			if (parentOfAncestralNodeWithFirstMut.getDayIndex() != -1) {
				midNode.setDayIndex( parentOfAncestralNodeWithFirstMut.getDayIndex() - 1);
				midNode.setDate( getDate(parentOfAncestralNodeWithFirstMut.getDayIndex() - 1) );
			}
			
			List<Mutation> mutsOfMidNode = midNode.getBranch().getUserObject();
			
			mutsOfMidNode.addAll(mutsOfAncestralNode);
			mutsOfMidNode.remove( targetMut );
			
			mutsOfAncestralNode.clear();
			mutsOfAncestralNode.add(targetMut);
			
			List<Mutation> listOfMutations01 = nodeWithBackMut.getBranch().getUserObject();
			listOfMutations01.remove(backMut);
			
			parentOfAncestralNodeWithFirstMut.removeChild(ancestralNodeWithFirstMut);
			parentOfAncestralNodeWithFirstMut.addChild(midNode);
			
			midNode.addChild(ancestralNodeWithFirstMut);
			midNode.addChild(nodeWithBackMut);
			
			countCase01 ++;
			System.out.println("Case01.2: " + targetMut + " " + backMut + " targetNode " + getID4CGB(ancestralNodeWithFirstMut) + " size " + ancestralNodeWithFirstMut.getSize() + " nodeWithBackMut " + getID4CGB(nodeWithBackMut));
		}
	}
	
	protected void detachNodeWithBackMut(Node nodeWithBackMut) {
		Node parent = nodeWithBackMut.getParent();
		
		if (parent.getChildCount() == 2) {
			Node sisterNode = parent.getChildAt(0);
			if (sisterNode == nodeWithBackMut) {
				sisterNode = parent.getChildAt(1);
			}
			
			parent.removeAllChild();
			
			List<Mutation> listOfParentMutations =     parent.getBranch().getUserObject();
			List<Mutation> listOfSisterMutations = sisterNode.getBranch().getUserObject();
			
			listOfParentMutations.addAll(listOfSisterMutations);
			listOfSisterMutations.clear();
			
			int sisterChildCount = sisterNode.getChildCount();
			for (int i = 0; i < sisterChildCount; i ++) {
				Node grandChild = sisterNode.getChildAt(i);
				parent.addChild(grandChild);
			}
			
			if (sisterChildCount == 0) { // it's a leaf
				parent.setName( sisterNode.getName() );
				parent.setNameID( sisterNode.getNameID() );
			}
			
			sisterNode.removeAllChild();
		}
		else { // parent.getChildCount() >= 3
			
			parent.removeChild(nodeWithBackMut);
			
		}
	}
	
	/**
	 * <pre>      
	 *                                             ---node 
	 *                                 ------parent|
	 *                                 |           ---
	 *                                 |
	 *                 ----grandParent
	 *                 |               | 
	 *                 |               |
	 * grandGrandParent|               ------neighbour
	 *                 |
	 *                 |
	 *                 ----neighbour(第二层if中的neighbour)
	 * 
	 * 
	 * 
	 *  进行了3层的searchNeighbors，对应3个if(),这里示意图只画了两层
	 * 寻找带有mut的neighbour,如果3层都没找到，那么targetNode = null
	 * 
	 * </pre>
	 * @title searchNeighbors
	 * @createdDate 2021-01-26 10:42
	 * @lastModifiedDate 2021-01-26 10:42
	 * @author lhp
	 * @annotate yjn
	 * @since 1.7
	 *   
	 * @param node
	 * @param mut
	 * @return Node
	 */
	protected Node searchNeighbors(Node node, Mutation mut) {
		
		Node parent = node.getParent();
		List<Mutation> listOfParentMutations = parent.getBranch().getUserObject();
		int numOfParentMuts = listOfParentMutations.size();
		
		Node targetNode = null;
		
		if (numOfParentMuts == 0) {
			Node grandParent = parent.getParent();
			
			for (int i = grandParent.getChildCount() - 1; i >= 0; i --) {
				
				//这里的neighbour是parent的neighbour
				Node neighbor = grandParent.getChildAt(i);
				List<Mutation> listOfNeighborMutations = neighbor.getBranch().getUserObject();
				
				int numOfNeighborMuts = listOfNeighborMutations.size();
				
				//寻找neighbour是否带有mut的，有的话found==true,targetNode=neighbor
				boolean found = false;
				for (int j = 0; j < numOfNeighborMuts; j ++) {
					Mutation candidateMut = listOfNeighborMutations.get(j);
					
					if (candidateMut.getPosition() == mut.getPosition() && candidateMut.ancestralAllele.equals(mut.ancestralAllele) && candidateMut.derivedAllele.equals(mut.derivedAllele)) {
						System.out.println("Parent level: " + mut + " " + getID4CGB(node) + " node.size " + node.getSize() + " target " + getID4CGB(neighbor) + " target.size " + neighbor.getSize() + " NumOfMuts on targetNode " + numOfNeighborMuts);
						
						targetNode = neighbor;
						
						found = true;
						break;
					}
				}
				
				if (found) break;
			}
			
			//如果parent的neighbour里没有找到带mut的，targetNode仍然是null，进入下面的步骤，进入第二层
			if (targetNode == null) { // and numOfParentMuts == 0
				List<Mutation> listOfGrandParentMutations = grandParent.getBranch().getUserObject();
				int numOfGrandParentMuts = listOfGrandParentMutations.size();
				
				Node grandGrandParent = grandParent.getParent();
				
				if (numOfGrandParentMuts == 0 && grandGrandParent != root_hcov19 && grandGrandParent != root) {
					
					for (int i = grandGrandParent.getChildCount() - 1; i >= 0; i --) {
						//这里的neighbour是grandParent的neighbour
						Node neighbor = grandGrandParent.getChildAt(i);
						List<Mutation> listOfNeighborMutations = neighbor.getBranch().getUserObject();
						
						int numOfNeighborMuts = listOfNeighborMutations.size();
						
						boolean found = false;
						for (int j = 0; j < numOfNeighborMuts; j ++) {
							Mutation candidateMut = listOfNeighborMutations.get(j);
							
							if (candidateMut.getPosition() == mut.getPosition() && candidateMut.ancestralAllele.equals(mut.ancestralAllele) && candidateMut.derivedAllele.equals(mut.derivedAllele)) {
								System.out.println("GrandParent level: " + mut + " " + getID4CGB(node) + " node.size " + node.getSize() + " target " + getID4CGB(neighbor) + " target.size " + neighbor.getSize() + " NumOfMuts on targetNode " + numOfNeighborMuts);
								
								targetNode = neighbor;
								
								found = true;
								break;
							}
						}
						
						if (found) break;
					}
					
					//如果grandParent的neighbour里没有找到带mut的，targetNode仍然是null，进入下面的步骤，进入第三层
					if (targetNode == null) { // and numOfParentMuts == 0
						List<Mutation> listOfGrandGrandParentMutations = grandGrandParent.getBranch().getUserObject();
						int numOfGrandGrandParentMuts = listOfGrandGrandParentMutations.size();
						
						Node grand3Parent = grandGrandParent.getParent();
						
						if (numOfGrandGrandParentMuts == 0 && grand3Parent != root_hcov19 && grand3Parent != root) {
							
							for (int i = grand3Parent.getChildCount() - 1; i >= 0; i --) {
								//这里的neighbor是grandGrandParent的neighbour
								Node neighbor = grand3Parent.getChildAt(i);
								List<Mutation> listOfNeighborMutations = neighbor.getBranch().getUserObject();
								
								int numOfNeighborMuts = listOfNeighborMutations.size();
								
								boolean found = false;
								for (int j = 0; j < numOfNeighborMuts; j ++) {
									Mutation candidateMut = listOfNeighborMutations.get(j);
									
									if (candidateMut.getPosition() == mut.getPosition() && candidateMut.ancestralAllele.equals(mut.ancestralAllele) && candidateMut.derivedAllele.equals(mut.derivedAllele)) {
										System.out.println("Grand3Parent level3: " + mut + " " + getID4CGB(node) + " node.size " + node.getSize() + " target " + getID4CGB(neighbor) + " target.size " + neighbor.getSize() + " NumOfMuts on targetNode " + numOfNeighborMuts);
										
										targetNode = neighbor;
										
										found = true;
										break;
									}
								}
								
								if (found) break;
							}
						}
					}
				}
			}
		}
		
		return targetNode;
	}
	
	/**
	 * 
	 * 主要针对临近的neighbor带有相同突变时进行突变的merge，简单来说有点像提取共有突变到parent枝上，通过移动节点或者增加中间节点
	 *  
	 * @title mergeNeighbors
	 * @createdDate 2021-02-20 15:14
	 * @lastModifiedDate 2021-02-20 15:14
	 * @author 
	 * @since 1.7
	 *   
	 * @param node
	 * @return void
	 */
	protected void mergeNeighbors(Node node) {
		Node parentOfNode = node.getParent();
		
		if (node != root_hcov19 && parentOfNode != root_hcov19) {
			List<Mutation> listOfMutations = node.getBranch().getUserObject();
			int numOfMuts = listOfMutations.size();
			
			for (int i = numOfMuts - 1; i >= 0; i --) {
				Mutation mut = listOfMutations.get(i);
				
				//寻找目标节点，为关键步骤
				Node targetNode = searchNeighbors(node, mut);
				
				//如果找到了targetNode,则进行下面的mergeNeighbor()的主要操作
				if (targetNode != null) {
					
					List<Mutation> listOfTargetMutations = targetNode.getBranch().getUserObject();
					int numOfTargetMuts = listOfTargetMutations.size();
					
					//numOfSharedMuts为targetNode和node之间共有突变的数量
					int numOfSharedMuts = getNumOfSharedMuts(listOfTargetMutations, listOfMutations);
					
					//当目标节点带有的所有突变均为和node的共有突变时
					if (numOfTargetMuts == numOfSharedMuts) { // The target may be the ancestor of the moving node.
						
						removeSharedMuts(listOfTargetMutations, listOfMutations);
						
						deleteOneNode( node );
						
						if (targetNode.getDate().before( node.getDate() ) && targetNode.getChildCount() > 0) {
							//目标节点时间早于node,那么直接将node添加为目标节点的子节点即可
							// The target node is not a leaf
							
							targetNode.addChild( node );
						}
						else {
							//目标节点时间不早于node，增加一个中间节点，带有这些共有的突变，targetNode和node都作为中间节点的子节点
							Node grandParent = targetNode.getParent();
							
							Node midNode = new DefaultNode();
							
							if (grandParent.getDayIndex() != -1) {
								midNode.setDayIndex( grandParent.getDayIndex() - 1);
								midNode.setDate( getDate( grandParent.getDayIndex() - 1 ) );
							}
							
							List<Mutation> listOfSharedMuts = new ArrayList<Mutation>( listOfTargetMutations );
							midNode.getBranch().setUserObject(listOfSharedMuts);
							
							listOfTargetMutations.clear();
							
							grandParent.removeChild( targetNode );
							grandParent.addChild( midNode );
							
							midNode.addChild( targetNode );
							midNode.addChild( node       );
						}
					}
					else { // numOfTargetMuts > numOfSharedMuts
						//这种情况也增加一个中间节点
						
						deleteOneNode( node );
						
						Node grandParent = targetNode.getParent();
						
						Node midNode = new DefaultNode();
						
						if (grandParent.getDayIndex() != -1) {
							midNode.setDayIndex( grandParent.getDayIndex() - 1);
							midNode.setDate( getDate( grandParent.getDayIndex() - 1 ) );
						}
						else {
							midNode.setDayIndex( grandParent.getDayIndex() );
							midNode.setDate( grandParent.getDate() );
						}
						
						List<Mutation> listOfMidNodeMuts = new ArrayList<Mutation>( numOfSharedMuts );
						midNode.getBranch().setUserObject(listOfMidNodeMuts);
						
						for (int j = numOfTargetMuts - 1; j >= 0; j --) {
							
							Mutation targetMut = listOfTargetMutations.get(j);
							
							for (int k = 0; k < listOfMutations.size(); k ++) {
								Mutation movedMut = listOfMutations.get(k);
								
								if (targetMut.getPosition() == movedMut.getPosition() && targetMut.ancestralAllele.equals(movedMut.ancestralAllele) && targetMut.derivedAllele.equals(movedMut.derivedAllele)) {
									
									listOfMidNodeMuts.add(targetMut);
									
									listOfTargetMutations.remove(j);
									listOfMutations.remove(k);
									
									break;
								}
							}
						}
						
						grandParent.removeChild( targetNode );
						grandParent.addChild( midNode );
						
						midNode.addChild( targetNode );
						midNode.addChild( node       );
					}
					
					break;
				}
			}
		}
		
		for (int i = 0; i < node.getChildCount(); i ++) {
			mergeNeighbors(node.getChildAt(i));
		}
		
	}
	
	protected void removeSharedMuts(List<Mutation> listOfTargetMutations, List<Mutation> listOfMovedMutations) {
		int numOfTargetMuts = listOfTargetMutations.size();
		
		for (int i = 0; i < numOfTargetMuts; i ++) {
			Mutation targetMut = listOfTargetMutations.get(i);
			
			for (int j = 0; j < listOfMovedMutations.size(); j ++) {
				Mutation movedMut = listOfMovedMutations.get(j);
				
				if (targetMut.getPosition() == movedMut.getPosition() && targetMut.ancestralAllele.equals(movedMut.ancestralAllele) && targetMut.derivedAllele.equals(movedMut.derivedAllele)) {
					listOfMovedMutations.remove(j);
					
					break;
				}
			}
		}
	}
	
	protected int getNumOfSharedMuts(List<Mutation> listOfTargetMutations, List<Mutation> listOfMovedMutations) {
		
		int numOfTargetMuts = listOfTargetMutations.size();
		int numOfMovedMuts = listOfMovedMutations.size();
		
		int numOfSharedMuts = 0;
		for (int i = 0; i < numOfTargetMuts; i ++) {
			Mutation targetMut = listOfTargetMutations.get(i);
			
			for (int j = 0; j < numOfMovedMuts; j ++) {
				Mutation movedMut = listOfMovedMutations.get(j);
				
				if (targetMut.getPosition() == movedMut.getPosition() && targetMut.ancestralAllele.equals(movedMut.ancestralAllele) && targetMut.derivedAllele.equals(movedMut.derivedAllele)) {
					numOfSharedMuts ++;
					break;
				}
			}
		}
		
		return numOfSharedMuts;
	}
	
	protected void setMutSize(Node node) {
		List<Mutation> listOfMuts = node.getBranch().getUserObject();
		
		int nodeSize = node.getSize();
		
		int numOfMuts = listOfMuts.size();
		for (int i = 0; i < numOfMuts; i ++) {
			Mutation mut = listOfMuts.get(i);
			mut.setMutSize(nodeSize);
		}
		
		for (int i = 0; i < node.getChildCount(); i ++) {
			setMutSize(node.getChildAt(i));
		}
	}

	public void analysis(Node root, File dataInfoFile) {
		
		String[] localBlackListOfViralStrains = { 
				"EPI_ISL_447904", 
				"EPI_ISL_626568", 
				"EPI_ISL_626567", 
				"EPI_ISL_750369",
				
				"EPI_ISL_516531",
				"EPI_ISL_427456",
				"EPI_ISL_427450",
				"EPI_ISL_427449",
				"EPI_ISL_427448",
				"EPI_ISL_427445",
				"EPI_ISL_427444",
				"EPI_ISL_427437",
				"EPI_ISL_427433",
				"EPI_ISL_427432",
				"EPI_ISL_427430",
				"EPI_ISL_516539",
				"EPI_ISL_427428",
				"EPI_ISL_425170"
		};
		
		blackListOfViralStrains = localBlackListOfViralStrains;
		
		Date currentDate = Calendar.getInstance().getTime();
		System.out.println("MainAnalysisBasedOnExistedResults was started at " + detailedDateFormat.format(currentDate));

		long startTime = Calendar.getInstance().getTimeInMillis();
		
		virusStrainsInfo.setFile(dataInfoFile);
		virusStrainsInfo.loadVirusStrainsInfo();
		
		System.out.println("virusStrainsInfo.size = " + virusStrainsInfo.getNumOfStrains());
		
		ga.setGenealogy(root, true);
		setTree(root);
		
		presentTime = EGPSTimeUtil.localDate2Date(virusStrainsInfo.getMostRecentCollectionDate());
		maxNumOfConsideredDays = getDiffDays(earliestConsideredDate, presentTime);
		
		boolean successful = associateVirusStrainWithLeaf(root_hcov19, virusStrainsInfo);
		if (!successful) {
			throw new IllegalArgumentException("Some seq information cannot be found in the " + dataInfoFile);
		}
		
		initialNodeID(root_hcov19);
		String CGB4Root = getID4CGB(root_hcov19);
		System.out.println("Example: CGB4Root = " + CGB4Root);
		
		/////////////////////////////////////////////////////////
		// This is optional
		removeBackMut_mergeNeighbors(root, dataInfoFile);
		/////////////////////////////////////////////////////////
		
		bufferedMaxLogLs_newExposure = new double[maxNumOfConsideredDays];

		bufferedEstBranchLengthOfNode_newExposure = new int[maxNumOfConsideredDays];

		bufferedLogEq3Values_newExposure = new double[maxNumOfConsideredDays];

		marginalProbabilities = new double[maxNumOfConsideredDays];

		bufferedMaxLogLs_temp = new double[maxNumOfConsideredDays];
		for (int i = 0; i < maxNumOfConsideredDays; i++)
			bufferedMaxLogLs_temp[i] = lowestBoundOfLogL;

		zeroBranchLength_temp = new int[maxNumOfConsideredDays];
		zeroProbabilities_temp = new double[maxNumOfConsideredDays];
		for (int i = 0; i < maxNumOfConsideredDays; i++) {
			zeroProbabilities_temp[i] = 0;
			zeroBranchLength_temp[i] = 0;
		}

		classOfSummation_newExposure = new ClassOfAverageAndSummation(maxNumOfConsideredDays);
		
		hCoV19_GeneFactory = new HCoV19_GeneFactory();
		
		clusterBrothersWithSameMuts(root_hcov19);
		
		List<Node> leaves = ga.getLeavesOfDescendants(root_hcov19);
		
		for (int i = 0; i < blackListOfViralStrains.length; i++) {
			String strainToBeRemoved = blackListOfViralStrains[i];
			if (removeStrain(strainToBeRemoved, leaves)) {
				System.out.println("Note: " + strainToBeRemoved + " was removed from the tree....");
			}
		}
		
		try {
			setMutSize(root_hcov19);
			
			preMarkRecFlag();

			releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, root_hcov19);

			System.out.println("releaseUncessaryRecFlags was finished");
			
			printMutations();

			countBranchSpecificFreqOfRecFlags();
			
			// In the current version, I recorded all mutations, including indels, and with or without flags.
			recordNumOfMuts(root_hcov19);

			summaryMutations(root_hcov19);

			ga.setGenealogy(root, true); // Since the tree has been changed, it rebuilds the size of nodes

			double mutRatePerDayPerGenome = estimateMutRate(root_hcov19);
			
			System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

			calculateLikelihood = new CalculateLikelihood();
			calculateLikelihood.setParameters(maxNumOfConsideredDays, mutRatePerDayPerGenome);

			long presentTime = Calendar.getInstance().getTimeInMillis();
			long cost = presentTime - startTime;
			int takenMin = (int) (cost / 60000);
			System.out.println("The partial analysis took " + takenMin + " mins.");

			tabulatedLogL_GivenBranchLength = new TabulatedLogL_GivenBranchLength(maxNumOfConsideredDays, mutRatePerDayPerGenome, calculateLikelihood);

			clearTabulatedMaxLogLs(root_hcov19);

			ga.setGenealogy(root, true);

			currentDate = Calendar.getInstance().getTime();
			System.out.println("initialTabulatedMaxLogLs_MultiSplit() " + " " + detailedDateFormat.format(currentDate));

			initialTabulatedMaxLogLs_MultiSplit(root_hcov19);

			currentDate = Calendar.getInstance().getTime();
			
			if (isRefining) {
				
				presetEstimatedDate_MultiSplit(root_hcov19);
				bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
				summaryMajorSplits();
				
			}
			else {
				
				/////////////////////////////////////////////////////
				System.out.println("circle-01 " + detailedDateFormat.format(currentDate));

				presetEstimatedDate_MultiSplit(root_hcov19);
				bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
				summaryMajorSplits();

				System.out.println("circle-01 was finished");

				/////////////////////////////////////////////////////
				currentDate = Calendar.getInstance().getTime();
				System.out.println("circle-02 " + detailedDateFormat.format(currentDate));

				presetEstimatedDate_MultiSplit(root_hcov19);
				bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
				summaryMajorSplits();

				System.out.println("circle-02 was finished");

				/////////////////////////////////////////////////////
				currentDate = Calendar.getInstance().getTime();
				System.out.println("circle-03 " + detailedDateFormat.format(currentDate));

				presetEstimatedDate_MultiSplit(root_hcov19);
				bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
				summaryMajorSplits();

				System.out.println("circle-03 was finished");

				/////////////////////////////////////////////////////
				presetEstimatedDate_MultiSplit(root_hcov19);
				bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
				summaryMajorSplits();

				System.out.println("circle-04 was finished");
			}
			
			ga.setGenealogy(root, true);

			clearTabulatedMaxLogLs(root_hcov19);

			initialTabulatedMaxLogLs(root_hcov19);

			setEstimatedDate(root_hcov19, mutRatePerDayPerGenome);

			mergeZeroBranchInDays(root_hcov19);

			swapNode(root_hcov19);

			double logL_tree = calculateLogL4Tree(root_hcov19, mutRatePerDayPerGenome);

			int numOfMuts_final = getNumOfMutsInTheTree(root_hcov19);
			double treeLength = getTreeLengthInDays(root_hcov19);

			double avgMutRate01 = numOfMuts_final / treeLength;
			System.out.println("numOfMuts " + numOfMuts_final + " treeLength " + treeLength + " " + avgMutRate01 + " per day per genome");

			double mutRatePerSitePerYear_temp = convertMutRatePerSitePerYear(avgMutRate01);
			System.out.println("mutRatePerSitePerYear_temp = " + mutRatePerSitePerYear_temp);

			System.out.println("logL_tree " + logL_tree);
			System.out.println();

			calculateMutRate4Genes(root_hcov19, hCoV19_GeneFactory);

			List<Node> nodes_hcov19 = getAllNodes(root_hcov19);
			
			double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);
			System.out.println("Recorded: mutRatePerSitePerYear = " + mutRatePerSitePerYear + " mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

			CreateStandardDataFiles createStandardDataFiles = new CreateStandardDataFiles();
			createStandardDataFiles.setRoot(root, root_hcov19, nodes_hcov19);
			createStandardDataFiles.setHCoV19_GeneFactory(hCoV19_GeneFactory);
			createStandardDataFiles.setAnalyzedRegion(startPosOfConsideredRegionInRefGenome, endPosOfConsideredRegionInRefGenome);
			createStandardDataFiles.setGenomeWideMutRate(mutRatePerSitePerYear);

			createStandardDataFiles.create();

			hCoV19_GeneFactory.print();

			presentTime = Calendar.getInstance().getTimeInMillis();
			cost = presentTime - startTime;
			takenMin = (int) (cost / 60000);
			System.out.println("The analysis took " + takenMin + " mins.");
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new IllegalArgumentException(e.getMessage());
		}
		
	}
	
	protected boolean removeStrain(String viralStrain, List<Node> leaves) {
		boolean found = false;

		Node targetLeaf = getLeaf(leaves, viralStrain);
		if (targetLeaf != null) {
			deleteOneNode(targetLeaf);
			found = true;
		}

		return found;
	}

}
