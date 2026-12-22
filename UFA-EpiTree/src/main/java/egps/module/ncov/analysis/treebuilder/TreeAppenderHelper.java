package egps.module.ncov.analysis.treebuilder;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;

public class TreeAppenderHelper {

	private static Logger log = Logger.getLogger(TreeAppenderHelper.class.getName());
	protected static WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	protected static StatesDissector statesDissector = new StatesDissector();

	public static void assignQueryProperties(Node4AppendTree query, VirusStrain virusStrain) {
		// 这个不可能为null因为一开始已经Check过了
		query.setLocalDate(virusStrain.getCollectionDate());
		query.setCountryName(virusStrain.country);
		query.setProvince(virusStrain.region);
		query.setName(virusStrain.isolate);
		query.setCgbIDFirst(virusStrain.index);

		query.setAge(virusStrain.patientAge);
		if (VirusStrainsMetaInfoReader.MALE == virusStrain.patientSex) {
			query.setSexual('M');
		} else if (VirusStrainsMetaInfoReader.FEMALE == virusStrain.patientSex) {
			query.setSexual('F');
		} else {
			query.setSexual(' ');
		}
	}

	public static RecordOfMinMismatchPair screenBestPlaceFromCandidates(
			BestPlaceToAppendHandler bestPlaceToAppendHandler, int[] theDaysNeeded4theNumberOfMuts,
			Node4AppendTree query) {

		List<RecordOfMinMismatchPair>[] topElement2record = bestPlaceToAppendHandler.getTopElement2record();

		LocalDate queryDate = query.getLocalDate();	
		// 对于无突变路径只保留与query时间最近的一组记录
		for(int i = 0; i < topElement2record.length; i++) {
			List<RecordOfMinMismatchPair> oneEchelon = topElement2record[i];
			long minDistance = Long.MAX_VALUE;
			List<RecordOfMinMismatchPair> recordList = new ArrayList<>();
			Iterator<RecordOfMinMismatchPair> iterator = oneEchelon.iterator();
			while (iterator.hasNext()) {
				RecordOfMinMismatchPair record =  iterator.next();
				Node4AppendTree targetNode = record.getTargetNode();
				if(targetNode.getMutations().size() == 0) {
					LocalDate targetDate = targetNode.getLocalDate();
					long dateDiff = ChronoUnit.DAYS.between(targetDate, queryDate);
					long dateDiffAbs = Math.abs(dateDiff);
					
					if(dateDiffAbs < minDistance) {
						recordList.clear();
						recordList.add(record);
						minDistance = dateDiffAbs;
					}else if(dateDiffAbs == minDistance){
						recordList.add(record);
					}
					iterator.remove();
				}								
			}
			oneEchelon.addAll(recordList);
		}
		
		List<RecordOfMinMismatchPair> minRecords = null;
		boolean keepThisTierCandidates = filterTheTierCandidatesWithSearchRanking2345(topElement2record, 0);

		if (keepThisTierCandidates) {
			// 所有的更改都在 传入filterTheTierCandidatesWithSearchRanking234方法的参数中进行
			minRecords = topElement2record[0];
			log.log(Level.FINEST,
					"After first search ranking 2345, the remaining elements are: {0}. Do not need to consider the Second tier candidate, We keep the first tier candidates.",
					minRecords.size());
		} else {
			int behindMismatch = topElement2record[1].get(0).getMinMismatch()
					- topElement2record[0].get(0).getMinMismatch();

			if (log.isLoggable(Level.FINEST)) {
				log.log(Level.FINEST, "The mismatch deviation is : {0} ", behindMismatch);
				log.log(Level.FINEST, "The first C -> Q muts are : {0} ", topElement2record[0].get(0).toString());
			}
			// 注意，现在阈值定为2
			if (behindMismatch > 2) {
				// 否则还是使用第一梯队的结果
				minRecords = topElement2record[0];
			} else {
				boolean keep2 = secondTimeFiltering(topElement2record, 1);
				log.log(Level.FINEST, "The searching result of second tier candidates is : {0} ", keep2);
				if (keep2) {
					minRecords = topElement2record[1];
				} else {
					// 否则还是使用第梯队的结果
					minRecords = topElement2record[0];
				}
			}
		}

		if (minRecords.size() == 1) {
			return minRecords.get(0);
		}

		// 6. 时间最接近：
		minRecords = keep4recordsWithTimeBeMostClose(minRecords, theDaysNeeded4theNumberOfMuts, query.getLocalDate());
		if(minRecords == null) {
			return null;
		}
		log.log(Level.FINEST, "After keep4recordsWithTimeBeMostClose, the remaining elements are: {0} ",
				minRecords.size());

		if (minRecords.size() == 1) {
			return minRecords.get(0);
		}
		// 7. 国家最近 和 省份最近

		String country = query.getCountryName();
		List<RecordOfMinMismatchPair> tempList = minRecords;
		List<RecordOfMinMismatchPair> tempList2 = new LinkedList<>();
		for (RecordOfMinMismatchPair RecordOfMinMismatchPair : tempList) {
			String candidateCountryName = RecordOfMinMismatchPair.getTargetNode().getCountryName();
			if (country.equals(candidateCountryName)) {
				tempList2.add(RecordOfMinMismatchPair);
			}
		}
		int size = tempList2.size();
		log.finest(tempList2.toString());

		if (size == 0) {
			return tempList.get(0);
		} else if (size == 1) {
			return tempList2.get(0);
		} else {
			tempList.clear();
			String region = query.getProvince();
			for (RecordOfMinMismatchPair RecordOfMinMismatchPair : tempList2) {
				if (region.equals(RecordOfMinMismatchPair.getTargetNode().getProvince())) {
					tempList.add(RecordOfMinMismatchPair);
				}
			}

			size = tempList.size();
			log.finest(tempList.toString());

			if (size == 0) {
				return tempList2.get(0);
			} else if (size == 1) {
				return tempList.get(0);
			} else {
				return tempList.get(0);
			}
		}
	}
    /**
     * 将记录列表中所有 targetNode 的 CGBID 用分号拼接
     */
    private static String joinCGBIDs(List<RecordOfMinMismatchPair> records) {
        StringJoiner sj = new StringJoiner(";");
        for (RecordOfMinMismatchPair r : records) {
            sj.add(r.getTargetNode().getCGBID());
        }
        return sj.toString();
    }

    /**
     * 在一次遍历中找到最近日期与最远日期。
     * 通过长度为1的数组返回多个结果（避免创建新类）。
     */
    private static void findClosestAndFarthestDate(
            List<RecordOfMinMismatchPair> records, LocalDate queryDate,
            String[] outClosestCGBIDs, LocalDate[] outClosestDate,
            String[] outFarthestCGBIDs, LocalDate[] outFarthestDate,
            long[] outFarthestDistance) {

        long minDist = Long.MAX_VALUE;
        long maxDist = Long.MIN_VALUE;
        List<String> closestIds = new ArrayList<>();
        List<String> farthestIds = new ArrayList<>();

        for (RecordOfMinMismatchPair r : records) {
            Node4AppendTree node = r.getTargetNode();
            LocalDate nodeDate = node.getLocalDate();
            long diff = ChronoUnit.DAYS.between(nodeDate, queryDate);
            long absDiff = Math.abs(diff);

            if (absDiff < minDist) {
                minDist = absDiff;
                outClosestDate[0] = nodeDate;
                closestIds.clear();
                closestIds.add(node.getCGBID());
            } else if (absDiff == minDist) {
                closestIds.add(node.getCGBID());
            }

            if (absDiff > maxDist) {
                maxDist = absDiff;
                outFarthestDistance[0] = diff;
                outFarthestDate[0] = nodeDate;
                farthestIds.clear();
                farthestIds.add(node.getCGBID());
            } else if (absDiff == maxDist) {
                farthestIds.add(node.getCGBID());
            }
        }

        outClosestCGBIDs[0] = String.join(";", closestIds);
        outFarthestCGBIDs[0] = String.join(";", farthestIds);
    }
    
	/**
	 * 这里是专门为了验证时空信息对于添加序列的影响单拎出来的，所以只需要看时空信息
	 * @param bestPlaceToAppendHandler
	 * @param theDaysNeeded4theNumberOfMuts
	 * @param query
	 * @param whetherObserveMuts 是用来寻找最终target的新生成的突变与其他的candidate的
	 * 新生成的突变不同的情况。为的是在找相同parsimony，但时间不同的例子时，两个candidate的突变
	 * 不同的话，让读者看起来更清晰，例如添加文章fig3B
	 * @return
	 */
    public static String screenBestPlaceFromCandidates4SpatiotemporalImportanceTestor(
            BestPlaceToAppendHandler bestPlaceToAppendHandler, int[] theDaysNeeded4theNumberOfMuts,
            Node4AppendTree query, Boolean whetherObserveMuts) {

        List<RecordOfMinMismatchPair>[] topElement2record = bestPlaceToAppendHandler.getTopElement2record();
        List<RecordOfMinMismatchPair> minRecords = topElement2record[0];		
		
        String queryName = query.getAccessionNumber();
        int minmismatch = minRecords.get(0).getMinMismatch();
        LocalDate queryDate = query.getLocalDate();
        int sameParsimonySize = minRecords.size();
        String sameParsimonyCGBIDs = joinCGBIDs(minRecords);  // <-- 使用提取的方法

        String cloestDateCGBIDs = "N/A";
        LocalDate cloestDate = null;
        String farthestDateCGBIDs = "N/A";
        LocalDate farthestDate = null;
        long farthestDateDistance = Long.MIN_VALUE;

        // 不观察突变且只有一个候选 → 直接返回
        if (whetherObserveMuts == false && minRecords.size() == 1) {
            return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate, cloestDateCGBIDs, cloestDate,
                    farthestDateCGBIDs, farthestDate, farthestDateDistance, sameParsimonySize, 0,
                    0, 0, minRecords.get(0).getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                    "N/A", "N/A", "N/A");
        }

        // ---- 找最近/最远日期 ----  // <-- 用提取的方法替代原来的 40 行循环
        String[] outClosestCGBIDs = {null};
        LocalDate[] outClosestDate = {null};
        String[] outFarthestCGBIDs = {null};
        LocalDate[] outFarthestDate = {null};
        long[] outFarthestDist = {Long.MIN_VALUE};
        findClosestAndFarthestDate(minRecords, queryDate,
                outClosestCGBIDs, outClosestDate,
                outFarthestCGBIDs, outFarthestDate, outFarthestDist);
        cloestDateCGBIDs = outClosestCGBIDs[0];
        cloestDate = outClosestDate[0];
        farthestDateCGBIDs = outFarthestCGBIDs[0];
        farthestDate = outFarthestDate[0];
        farthestDateDistance = outFarthestDist[0];

        /**
         * 这面这两行代码是为了寻找靠地理信息区分最终target的例子。之前只是想统计时间在寻找最终target
         * 的影响，所以就没引入2345等级的过滤
         */
//        // 等级2345的筛选，过滤掉带有back mutation的candidates
//        boolean keepThisTierCandidates = filterTheTierCandidatesWithSearchRanking2345(topElement2record, 0);
//		minRecords = topElement2record[0];
        
        // ---- 按时间接近度筛选 ----
        minRecords = keep4recordsWithTimeBeMostClose(minRecords, theDaysNeeded4theNumberOfMuts, query.getLocalDate());
        if (minRecords == null) return null;
        log.log(Level.FINEST, "After keep4recordsWithTimeBeMostClose, remaining: {0}", minRecords.size());

        int sameTimeSize = minRecords.size();
        String sameTimeCGBIDs = joinCGBIDs(minRecords);  // <-- 使用提取的方法

        // ---- 单候选处理 ----
        if (minRecords.size() == 1) {
            if (whetherObserveMuts == true) {
                RecordOfMinMismatchPair sole = minRecords.get(0);
                List<IMutation4Rec> soleMuts = sole.getMutations();
                boolean isAllDifferent = true;
                for (RecordOfMinMismatchPair r : topElement2record[0]) {
                    if (sole == r) continue;
                    HashSet<IMutation4Rec> merged = new HashSet<>(soleMuts);
                    merged.addAll(r.getMutations());
                    if (merged.size() == soleMuts.size()) { isAllDifferent = false; break; }
                }
                if (isAllDifferent) {
                    return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                            cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                            sameParsimonySize, sameTimeSize, 0, 0,
                            sole.getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                            sameTimeCGBIDs, "N/A", "N/A");
                }
            } else {
                return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                        cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                        sameParsimonySize, sameTimeSize, 0, 0,
                        minRecords.get(0).getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                        sameTimeCGBIDs, "N/A", "N/A");
            }
        }

        if (whetherObserveMuts == true) return null;

        // ---- 按国家筛选 ----
        String country = query.getCountryName();
        List<RecordOfMinMismatchPair> countryMatched = new LinkedList<>();
        for (RecordOfMinMismatchPair r : minRecords) {
            if (country.equals(r.getTargetNode().getCountryName())) {
                countryMatched.add(r);
            }
        }
        int sameCountrySize = countryMatched.size();
        log.finest(countryMatched.toString());

        if (sameCountrySize == 0) {
            return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                    cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                    sameParsimonySize, sameTimeSize, sameCountrySize, 0,
                    minRecords.get(0).getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                    sameTimeCGBIDs, "N/A", "N/A");
        }
        if (sameCountrySize == 1) {
            String cgbid = countryMatched.get(0).getTargetNode().getCGBID();
            return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                    cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                    sameParsimonySize, sameTimeSize, sameCountrySize, 0,
                    cgbid, sameParsimonyCGBIDs,
                    sameTimeCGBIDs, cgbid, "N/A");
        }

        String sameCountryCGBIDs = joinCGBIDs(countryMatched);  // <-- 使用提取的方法

        // ---- 按省份筛选 ----
        String region = query.getProvince();
        List<RecordOfMinMismatchPair> regionMatched = new LinkedList<>();
        for (RecordOfMinMismatchPair r : countryMatched) {
            if (region.equals(r.getTargetNode().getProvince())) {
                regionMatched.add(r);
            }
        }
        int sameRegionSize = regionMatched.size();
        log.finest(regionMatched.toString());

        if (sameRegionSize == 0) {
            return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                    cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                    sameParsimonySize, sameTimeSize, sameCountrySize, sameRegionSize,
                    countryMatched.get(0).getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                    sameTimeCGBIDs, sameCountryCGBIDs, "N/A");
        }
        return getSummaryOfTheScreeningProcess(queryName, minmismatch, queryDate,
                cloestDateCGBIDs, cloestDate, farthestDateCGBIDs, farthestDate, farthestDateDistance,
                sameParsimonySize, sameTimeSize, sameCountrySize, sameRegionSize,
                regionMatched.get(0).getTargetNode().getCGBID(), sameParsimonyCGBIDs,
                sameTimeCGBIDs, sameCountryCGBIDs, joinCGBIDs(regionMatched));
    }
    
    /** 将一个梯队的所有记录拼成 "CGBID1,突变1;CGBID2,突变2;..." */
    private static String joinTierInfo(List<RecordOfMinMismatchPair> tier) {
        StringJoiner sj = new StringJoiner(";");
        for (RecordOfMinMismatchPair r : tier) {
            sj.add(r.getTargetNode().getCGBID() + "," + r.getMutations());
        }
        return sj.toString();
    }

    /** 构建两梯队摘要行 */
    private static String buildTwoTierLine(Node4AppendTree query,
            List<RecordOfMinMismatchPair> tier1, List<RecordOfMinMismatchPair> tier2) {
        return new StringJoiner("\t")
                .add(query.getAccessionNumber())
                .add(joinTierInfo(tier1))
                .add(joinTierInfo(tier2))
                .toString();
    }

	/**
	 * 这里是专门为了找反parsimony的例子单拎出来的，所以只看最佳添加位置在第二梯队的例子
	 * @param bestPlaceToAppendHandler
	 * @param theDaysNeeded4theNumberOfMuts
	 * @param query
	 * @return
	 */
    public static String screenBestPlaceFromCandidates4AntiParsimonyTestor(
            BestPlaceToAppendHandler bestPlaceToAppendHandler, int[] theDaysNeeded4theNumberOfMuts,
            Node4AppendTree query) {

        List<RecordOfMinMismatchPair>[] topElement2record = bestPlaceToAppendHandler.getTopElement2record();
        LocalDate queryDate = query.getLocalDate();

        // 对于无突变路径只保留与query时间最近的一组记录
        for (int i = 0; i < topElement2record.length; i++) {
            List<RecordOfMinMismatchPair> oneEchelon = topElement2record[i];
            long minDistance = Long.MAX_VALUE;
            List<RecordOfMinMismatchPair> recordList = new ArrayList<>();
            Iterator<RecordOfMinMismatchPair> iterator = oneEchelon.iterator();
            while (iterator.hasNext()) {
                RecordOfMinMismatchPair record = iterator.next();
                Node4AppendTree targetNode = record.getTargetNode();
                if (targetNode.getMutations().size() == 0) {
                    LocalDate targetDate = targetNode.getLocalDate();
                    long dateDiffAbs = Math.abs(ChronoUnit.DAYS.between(targetDate, queryDate));
                    if (dateDiffAbs < minDistance) {
                        recordList.clear();
                        recordList.add(record);
                        minDistance = dateDiffAbs;
                    } else if (dateDiffAbs == minDistance) {
                        recordList.add(record);
                    }
                    iterator.remove();
                }
            }
            oneEchelon.addAll(recordList);
        }

        // ---- 决定使用第几梯队 ----
        List<RecordOfMinMismatchPair> minRecords;
        boolean keep2 = false;

        boolean keepThisTier = filterTheTierCandidatesWithSearchRanking2345(topElement2record, 0);
        if (keepThisTier) {
            minRecords = topElement2record[0];
            log.log(Level.FINEST, "After ranking 2345, keep first tier: {0}", minRecords.size());
        } else {
            int behindMismatch = topElement2record[1].get(0).getMinMismatch()
                    - topElement2record[0].get(0).getMinMismatch();
            log.log(Level.FINEST, "Mismatch deviation: {0}", behindMismatch);
            if (behindMismatch > 2) {
                minRecords = topElement2record[0];
            } else {
                keep2 = secondTimeFiltering(topElement2record, 1);
                log.log(Level.FINEST, "Second tier result: {0}", keep2);
                minRecords = keep2 ? topElement2record[1] : topElement2record[0];
            }
        }

        if (!keep2) return null;

        // ---- 构建摘要 ----  //
        if (minRecords.size() == 1) {
        	if(minRecords.get(0).getMinMismatch() < 9) {
        		return buildTwoTierLine(query, topElement2record[0], topElement2record[1]);
        	}   	
        }

        minRecords = keep4recordsWithTimeBeMostClose(minRecords, theDaysNeeded4theNumberOfMuts, queryDate);
        if (minRecords == null) return null;
        log.log(Level.FINEST, "After time filter, remaining: {0}", minRecords.size());

        // 无论 minRecords.size()==1 还是 >1，都统一返回两梯队摘要
        if(minRecords.get(0).getMinMismatch() < 9) {
        	return buildTwoTierLine(query, topElement2record[0], topElement2record[1]);
        }
        
        return null;
    }
    
    
	private static String getSummaryOfTheScreeningProcess(String queryname, int minmismatch, LocalDate queryDate,
			String cloestDateCGBIDs, LocalDate cloestDate, String farthestDateCGBIDs, LocalDate farthestDate,
			long farthestDateDistance, int sameParsimonySize, int sameTimeSize, int sameCountrySize, int sameReigonSize,
			String finalTargetNodeCGBID, String sameParsimonyCGBIDs, String sameTimeCGBIDs, String sameCountryCGBIDs,
			String sameReigonCGBIDs) {

		String cloestDateString = "N/A";
		if (cloestDate != null) {
			cloestDateString = cloestDate.toString();
		}

		String farthestDateString = "N/A";
		if (farthestDate != null) {
			farthestDateString = farthestDate.toString();
		}

		String farthestDateDistanceString = Long.toString(farthestDateDistance);
		if (farthestDateDistance == Long.MIN_VALUE) {
			farthestDateDistanceString = "N/A";
		}

		StringJoiner sJoiner = new StringJoiner("\t");
		sJoiner.add(queryname).add(Integer.toString(minmismatch)).add(queryDate.toString()).add(cloestDateCGBIDs)
				.add(cloestDateString).add(farthestDateCGBIDs).add(farthestDateString).add(farthestDateDistanceString)
				.add(Integer.toString(sameParsimonySize)).add(Integer.toString(sameTimeSize))
				.add(Integer.toString(sameCountrySize)).add(Integer.toString(sameReigonSize)).add(finalTargetNodeCGBID)
				.add(sameParsimonyCGBIDs).add(sameTimeCGBIDs).add(sameCountryCGBIDs).add(sameReigonCGBIDs);

		/**
         * 这面这5行代码是为了寻找靠地理信息区分最终target的实际例子，正常是只需要这一行代码
         * return sJoiner.toString();
         */
//		if(sameCountrySize == 1 || sameReigonSize == 1) {
//			return sJoiner.toString();
//		}else {
//			return null;
//		}
		
		return sJoiner.toString();
	}
	
	/**
	 * 如果返回true那么就找到了最佳添加位置, false 的话还要搜索下一个梯队
	 * 
	 * @param minRecords
	 * @return should NOT search for the second tier candidates
	 */
	private static boolean filterTheTierCandidatesWithSearchRanking2345(List<RecordOfMinMismatchPair>[] minRecordsArray,
			int index) {
		List<RecordOfMinMismatchPair> minRecords = minRecordsArray[index];
		if (minRecords.size() == 1) {
			return true;
		}

		// 添加到树上生成的突变最少（查询等级2）
		List<RecordOfMinMismatchPair> keptRecords = keep4recordsWithMinMutationsStrictly(minRecords);
		if (keptRecords.size() == 1) {
			minRecordsArray[index] = keptRecords;
			return true;
		}
		
		// 多重击中突变数量最少 （查询等级3）
		keptRecords = keep4recordsWithMinBackMutations(keptRecords);
		if (keptRecords.size() == 1) {
			minRecordsArray[index] = keptRecords;
			return true;
		}

		// 保留累计突变最少的记录（查询等级4）
		keptRecords = keep4recordsWithMiniunmCumulativeMuts(keptRecords);
		if (keptRecords.size() == 1) {
			minRecordsArray[index] = keptRecords;
			return true;
		}

		// C->Q的INDEL的数量最少（查询等级5）
		List<RecordWithC2QIndels> minimumC2QIndel = keep4recordsWithMiniunmC2QIndel(keptRecords);
		RecordWithC2QIndels recordWithC2QIndels = minimumC2QIndel.get(0);

		if (recordWithC2QIndels.getNumOfC2qIndels() == 0) {
			minRecordsArray[index] = keptRecords;
			return true;
		} else {
			if (recordWithC2QIndels.indelMultipleHitCount == 0) {
				minRecordsArray[index] = keptRecords;
				return true;
			} else {
				return false;
			}
		}
	}

	/**
	 * 一般情况下是在第二梯队中搜索是否有符合要求的
	 * 
	 * @param minRecords
	 * @return should NOT search for the second tier candidates
	 *         如果返回的是true那么就使用第二次的结果，如果是false就不使用第二梯队结果，还是用第一梯队结果。
	 */
	private static boolean secondTimeFiltering(List<RecordOfMinMismatchPair>[] minRecordsArray, int index) {

		List<RecordOfMinMismatchPair> minRecords = minRecordsArray[index];

		// 不用去管有几个样本，都要走到最后一步
//		if (minRecords.size() == 1) {
//			return true;
//		}

		List<RecordOfMinMismatchPair> keptRecords = keep4recordsWithMinMutationsStrictly(minRecords);
		
		// 不用去管有几个样本，都要走到最后一步
		// 多重击中突变数量最少 （查询等级2）
		keptRecords = keep4recordsWithMinBackMutations(minRecords);
//		if (keptRecords.size() == 1) {
//			minRecordsArray[index] = keptRecords;
//			return true;
//		}

		// 不用去管有几个样本，都要走到最后一步
		// 保留累计突变最少的记录（查询等级3）
		keptRecords = keep4recordsWithMiniunmCumulativeMuts(keptRecords);
//		if (keptRecords.size() == 1) {
//			minRecordsArray[index] = keptRecords;
//			return true;
//		}

		// C->Q的INDEL的数量最少
		List<RecordWithC2QIndels> minimumC2QIndel = keep4recordsWithMiniunmC2QIndel(keptRecords);
		RecordWithC2QIndels recordWithC2QIndels = minimumC2QIndel.get(0);

		if (recordWithC2QIndels.getNumOfC2qIndels() == 0) {
			minRecordsArray[index] = keptRecords;
			return true;
		} else {
			if (recordWithC2QIndels.indelMultipleHitCount == 0) {
				minRecordsArray[index] = keptRecords;
				return true;
			} else {
				return false;
			}
		}
	}

	private static List<RecordWithC2QIndels> keep4recordsWithMiniunmC2QIndel(List<RecordOfMinMismatchPair> minRecords) {
		List<RecordWithC2QIndels> minimumC2QIndel = new ArrayList<>();

		int minNumOfC2QIndel = Integer.MAX_VALUE;
		for (RecordOfMinMismatchPair entry : minRecords) {
			List<IMutation4Rec> mutations = null;
			if (entry.isGetMinMismatchBySplit()) {
				mutations = entry.getSplitMutationPartB();
			} else {
				mutations = entry.getMutations();
			}

			List<IMutation4Rec> indels = MutationOperator.getINDELMutations(mutations);
			int size = indels.size();
			if (size < minNumOfC2QIndel) {
				minNumOfC2QIndel = size;

				minimumC2QIndel.clear();
				RecordWithC2QIndels recordWithC2QIndels = new RecordWithC2QIndels();
				recordWithC2QIndels.c2qIndels = indels;
				recordWithC2QIndels.record = entry;
				minimumC2QIndel.add(recordWithC2QIndels);
			} else if (size == minNumOfC2QIndel) {
				RecordWithC2QIndels recordWithC2QIndels = new RecordWithC2QIndels();
				recordWithC2QIndels.c2qIndels = indels;
				recordWithC2QIndels.record = entry;
				minimumC2QIndel.add(recordWithC2QIndels);
			}
		}

		if (log.isLoggable(Level.FINEST)) {
			log.log(Level.FINEST, "keep4recordsWithMiniunmC2QIndel before {0} after {1} , min number of INDEL is {2}.",
					new Object[] { minRecords.size(), minimumC2QIndel.size(), minNumOfC2QIndel });
		}
		/**
		 * <pre>
		 * yudalang: 理论上还有一种可能
		 * C2QIndel数量最少的entry，它正好 indelMultipleHitCount = true，而数量多的反而indelMultipleHitCount=false
		 * 这里没有考虑，还是优先选择C2QIndel数量最少的entry
		 * </pre>
		 */
		minRecords.clear();
		for (RecordWithC2QIndels recordWithC2QIndels : minimumC2QIndel) {
			// 把multiple hit 数量算好
			recordWithC2QIndels.indelMultipleHitCount = getC2QIndelMultipleHit(recordWithC2QIndels);
			minRecords.add(recordWithC2QIndels.record);
		}

		return minimumC2QIndel;
	}

	protected static List<RecordOfMinMismatchPair> keep4recordsWithMiniunmCumulativeMuts(
			List<RecordOfMinMismatchPair> minRecords) {

		if (minRecords.size() < 2) {
			log.finest("Only one element no need to run keep.");
			return minRecords;
		}
		List<RecordOfMinMismatchPair> tempList = new ArrayList<>();

		int minNumOfCumulatedMuts = Integer.MAX_VALUE;
		for (RecordOfMinMismatchPair entry : minRecords) {
			Node4AppendTree targetNode = entry.getTargetNode();
			int size = getCumulativeMutations(targetNode, entry);
			if (size < minNumOfCumulatedMuts) {
				tempList.clear();
				tempList.add(entry);
				minNumOfCumulatedMuts = size;
			} else if (size == minNumOfCumulatedMuts) {
				tempList.add(entry);
			}
		}

		if (log.isLoggable(Level.FINEST)) {
			log.log(Level.FINEST,
					"keep4recordsWithMiniunmCumulativeMuts before: {0} after {1}, min number of cumulated mutations is {2}.",
					new Object[] { minRecords.size(), tempList.size(), minNumOfCumulatedMuts });
		}

		return tempList;
	}

	private static List<RecordOfMinMismatchPair> keep4recordsWithTimeBeMostClose(
			List<RecordOfMinMismatchPair> minRecords, int[] theDaysNeeded4theNumberOfMuts, LocalDate queryDate) {

		for (RecordOfMinMismatchPair entry : minRecords) {
			Node4AppendTree targetNode = entry.getTargetNode();
			LocalDate localDateOfCandidate = targetNode.getLocalDate();
			int mismatchToAdjIfBySplit = entry.mismatchToAdjIfBySplit;

			if (!entry.isGetMinMismatchBySplit()) {
				/**
				 * 注意：此时splitMutationPartB是记录的是P->Q的突变
				 */
				if (entry.getMinMismatch() == 0) {
					mismatchToAdjIfBySplit = 0;
				} else {
					if (targetNode.getChildCount() == 0) {
						mismatchToAdjIfBySplit = entry.getSplitMutationPartB().size()
								- targetNode.getMutations().size();
					} else {
						if (queryDate.isAfter(targetNode.getLocalDate())) {
							mismatchToAdjIfBySplit = entry.getMinMismatch();
						} else {
							mismatchToAdjIfBySplit = entry.getSplitMutationPartB().size()
									- targetNode.getMutations().size();
						}
					}
				}
			}

			int daysAdjusted = 0;
			LocalDate adjustQueryDateLocal = null;
			if (mismatchToAdjIfBySplit < 0) {
				if(-mismatchToAdjIfBySplit > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
					//如果mismatchToAdjIfBySplit的绝对值小于MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH，就会导致超出数组的index
					//log.log(Level.INFO,"This query may have many mutations! Please check it!");
					//System.out.println("This query may have many mutations! Please check it!");
					return null;
				}
				daysAdjusted = theDaysNeeded4theNumberOfMuts[-mismatchToAdjIfBySplit];
				adjustQueryDateLocal = queryDate.plusDays(daysAdjusted);
			} else {
				if(mismatchToAdjIfBySplit > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
					//如果mismatchToAdjIfBySplit的绝对值小于MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH，就会导致超出数组的index
					//log.log(Level.INFO,"This query may have many mutations! Please check it!");
					return null;
				}
				daysAdjusted = theDaysNeeded4theNumberOfMuts[mismatchToAdjIfBySplit];
				adjustQueryDateLocal = queryDate.minusDays(daysAdjusted);
			}

			entry.dateDiffCandidateMinusAdjustQuery = ChronoUnit.DAYS.between(adjustQueryDateLocal,
					localDateOfCandidate);
		}

		List<RecordOfMinMismatchPair> tempList = new ArrayList<>();
		long minDistance = Long.MAX_VALUE;
		for (RecordOfMinMismatchPair record : minRecords) {
			long dateDiff = Math.abs(record.dateDiffCandidateMinusAdjustQuery);
			if (dateDiff < minDistance) {
				tempList.clear();
				tempList.add(record);

				minDistance = dateDiff;
			} else if (dateDiff == minDistance) {
				tempList.add(record);
			}
		}

		if (log.isLoggable(Level.FINEST)) {
			log.log(Level.FINEST, "After keep4recordsWithTimeBeMostClose, Num of record is {0} , minDistance is {1}",
					new Object[] { tempList.size(), minDistance });
		}

		return tempList;
	}

	/**
	 * 
	 * 查询等级的2-4. 2.多重击中突变数量最少。 3.累积突变的数量最少。 4.矫正后时间最接近。
	 * 
	 * @title sortCandidatesAccording2LineageMutAndCollectionDate
	 * @since 1.7
	 * 
	 * @param minRecords
	 * @param theDaysNeeded4theNumberOfMuts
	 * @param queryDate
	 * @return
	 * @return
	 * @return List<RecordOfMinMismatchPair>
	 */
//	public static List<RecordOfMinMismatchPair> sortCandidatesAccording2LineageMutAndCollectionDate(
//			List<RecordOfMinMismatchPair> minRecords, int[] theDaysNeeded4theNumberOfMuts, LocalDate queryDate) {
//
//
//		// 减去了突变演化的时间，时间最接近 （查询等级4）
//		int minMismatch = minRecords.get(0).getMinMismatch();
//		int daysAdjustInAdvance = theDaysNeeded4theNumberOfMuts[minMismatch];
//		LocalDate adjustQueryDate = queryDate.minusDays(daysAdjustInAdvance);
//
//		log.log(Level.FINEST, "Adjust days is {0} , adjust date is {1} , query date is {2}",
//				new Object[] { daysAdjustInAdvance, adjustQueryDate.toString(), queryDate.toString() });
//
//		for (RecordOfMinMismatchPair entry : minRecords) {
//			LocalDate localDateOfCandidate = entry.getTargetNode().getLocalDate();
//
//			if (entry.isGetMinMismatchBySplit()) {
//				int mismatchToAdjIfBySplit = entry.mismatchToAdjIfBySplit;
//				int daysAdjusted = 0;
//				LocalDate adjustQueryDateLocal = null;
//				if (mismatchToAdjIfBySplit < 0) {
//					daysAdjusted = theDaysNeeded4theNumberOfMuts[-mismatchToAdjIfBySplit];
//					adjustQueryDateLocal = queryDate.plusDays(daysAdjusted);
//				} else {
//					daysAdjusted = theDaysNeeded4theNumberOfMuts[mismatchToAdjIfBySplit];
//					adjustQueryDateLocal = queryDate.minusDays(daysAdjusted);
//				}
//				entry.dateDiffCandidateMinusAdjustQuery = ChronoUnit.DAYS.between(adjustQueryDateLocal,
//						localDateOfCandidate);
//
//				log.log(Level.FINEST, "Get minMismatch by split, the mismatchToAdjIfBySplit is {0} .",
//						mismatchToAdjIfBySplit);
//				log.log(Level.FINEST, "daysAdjusted is {0} , adjustQueryDateLocal is {1}",
//						new Object[] { daysAdjusted, adjustQueryDateLocal });
//
//			} else {
//				entry.dateDiffCandidateMinusAdjustQuery = ChronoUnit.DAYS.between(adjustQueryDate,
//						localDateOfCandidate);
//			}
//
//			log.log(Level.FINEST, " candidate {0} , entry.dateDiffCandidateMinusAdjustQuery is {1} .",
//					new Object[] { entry.getTargetNode().getCGBID(), entry.dateDiffCandidateMinusAdjustQuery });
//		}
//
//		long minDistance = Long.MAX_VALUE;
//		for (RecordOfMinMismatchPair record : minRecords) {
//			long dateDiff = Math.abs(record.dateDiffCandidateMinusAdjustQuery);
//			if (dateDiff < minDistance) {
//				tempList.clear();
//				tempList.add(record);
//
//				minDistance = dateDiff;
//			} else if (dateDiff == minDistance) {
//				tempList.add(record);
//			}
//		}
//
//		log.log(Level.CONFIG, "Num of record is {0} , minDistance is {1}",
//				new Object[] { tempList.size(), minDistance });
//		return tempList;
//	}

	private static List<RecordOfMinMismatchPair> keep4recordsWithMinMutationsStrictly(
			List<RecordOfMinMismatchPair> minRecords) {
		List<RecordOfMinMismatchPair> ret = new ArrayList<>();
		
		int minNumOfMutations = Integer.MAX_VALUE;
		for (RecordOfMinMismatchPair entry : minRecords) {
			List<IMutation4Rec> mutations = null;
			if (entry.isGetMinMismatchBySplit()) {
				mutations = entry.getSplitMutationPartB();
			} else {
				mutations = entry.getMutations();
			}
			int size = mutations.size();
			if(size < minNumOfMutations) {
				ret.clear();
				ret.add(entry);
				minNumOfMutations = size;
			}else if (size == minNumOfMutations) {
				ret.add(entry);
			}
		}
		
		if (log.isLoggable(Level.FINEST)) {
			log.log(Level.FINEST, "After run the keep4recordsWithMinMutationsStrictly: before is {0}, after is {1}",
					new Object[] { minRecords.size(), ret.size() });
		}
		
		return ret;
	}
	
	private static List<RecordOfMinMismatchPair> keep4recordsWithMinBackMutations(
			List<RecordOfMinMismatchPair> minRecords) {

		if (minRecords.size() < 2) {
			log.finest("Only one element no need to run keep.");
			return minRecords;
		}
		List<RecordOfMinMismatchPair> ret = new ArrayList<>();

		int minNumOfBackMutations = Integer.MAX_VALUE;
		for (RecordOfMinMismatchPair entry : minRecords) {
			int size = getNumberOfBackMutations(entry);
			if (size < minNumOfBackMutations) {
				ret.clear();
				ret.add(entry);
				minNumOfBackMutations = size;
			} else if (size == minNumOfBackMutations) {
				ret.add(entry);
			}
		}

		if (log.isLoggable(Level.FINEST)) {
			log.log(Level.FINEST, "After run the keep4recordsWithMinBackMutations: before is {0}, after is {1}",
					new Object[] { minRecords.size(), ret.size() });
		}

		return ret;
	}


	protected static int getNumberOfBackMutations(RecordOfMinMismatchPair entry) {
		HashSet<Integer> positionSet = new HashSet<>();
		int allPositionCount = 0;

		if (entry.isGetMinMismatchBySplit()) {
			Node4AppendTree parent = (Node4AppendTree) entry.getTargetNode().getParent();
			List<IMutation4Rec> cumulatedMutationsOfParent = parent.getCumulatedMutationsWithProtection(false);
			for (IMutation4Rec iMutation4Rec : cumulatedMutationsOfParent) {
				positionSet.add(iMutation4Rec.getPosition());
				allPositionCount++;
			}

			for (IMutation4Rec iMutation4Rec : entry.getSplitMutationPartA()) {
				positionSet.add(iMutation4Rec.getPosition());
				allPositionCount++;
			}

			for (IMutation4Rec iMutation4Rec : entry.getSplitMutationPartB()) {
				positionSet.add(iMutation4Rec.getPosition());
				allPositionCount++;
			}

		} else {
			List<IMutation4Rec> cumulatedMutations = entry.getTargetNode().getCumulatedMutationsWithProtection(false);
			List<IMutation4Rec> mutations = entry.getMutations();

			for (IMutation4Rec iMutation4Rec : cumulatedMutations) {
				positionSet.add(iMutation4Rec.getPosition());
				allPositionCount++;
			}

			for (IMutation4Rec iMutation4Rec : mutations) {
				positionSet.add(iMutation4Rec.getPosition());
				allPositionCount++;
			}
		}

		return allPositionCount - positionSet.size();
	}

	private static int getC2QIndelMultipleHit(RecordWithC2QIndels recordWithC2QIndels) {
		int ret = 0;

		for (IMutation4Rec rec : recordWithC2QIndels.c2qIndels) {
			int position = rec.getPosition();
			RecordOfMinMismatchPair record = recordWithC2QIndels.record;

			outerLoop: if (record.isGetMinMismatchBySplit()) {
				Node4AppendTree parent = (Node4AppendTree) record.getTargetNode().getParent();
				List<IMutation4Rec> cumulatedMutationsOfParent = parent.getCumulatedMutationsWithProtection(false);
				for (IMutation4Rec iMutation4Rec : cumulatedMutationsOfParent) {
					if (iMutation4Rec.getPosition() == position) {
						ret++;
						break outerLoop;
					}
				}

			} else {
				List<IMutation4Rec> cumulatedMutations = record.getTargetNode()
						.getCumulatedMutationsWithProtection(false);
				for (IMutation4Rec iMutation4Rec : cumulatedMutations) {
					if (iMutation4Rec.getPosition() == position) {
						ret++;
						break outerLoop;
					}
				}
			}
		}

		return ret;
	}

	public static int getCumulativeMutations(Node4AppendTree targetNode, RecordOfMinMismatchPair entry) {
		if (entry.isGetMinMismatchBySplit()) {
			Node4AppendTree parent = (Node4AppendTree) targetNode.getParent();
			int ret = parent.getCumulatedMutationsWithProtection(false).size();
			ret += entry.getSplitMutationPartA().size();

			return ret;
		} else {
			return targetNode.getCumulatedMutationsWithProtection(false).size();
		}

	}

	/**
	 * For example: a = {1,2,3}; b = {1,2,4} Then, it will return {1,2} and {3}
	 * iterate the elements of a to get intersection and complement.
	 * 
	 * @param a
	 * @param b
	 * @return
	 */
	public static Pair<List<IMutation4Rec>, List<IMutation4Rec>> getIntersectionAndComplement(List<IMutation4Rec> a,
			List<IMutation4Rec> b) {
		List<IMutation4Rec> intersection = new ArrayList<>();
		List<IMutation4Rec> complement = new ArrayList<>();

		for (IMutation4Rec ele : a) {
			if (b.contains(ele)) {
				intersection.add(ele);
			} else {
				complement.add(ele);
			}
		}
		return Pair.of(intersection, complement);
	}

	/**
	 * 
	 * @MethodName: getIntersectionAndComplementWithAmbiguousBaseMuts
	 * @Description: P->Q的突变为{C25452T,C28253T,A6948C,C21005T}，T的突变为{C25452T,C28253T,A6948N,T11083-,C21005N}。
	 * 此时因为模糊碱基的包含关系，在我们取交集时想要得到的列表为{C25452T,C28253T,A6948N,C21005N}，然后query的特有突变
	 * 应该为{N6948C,N21005T}。以下代码就是实现了这个功能。
	 * @author zjw
	 * @param a
	 * @param b
	 * @return Pair<List<IMutation4Rec>,List<IMutation4Rec>>
	 * @date 2025-08-27 07:31:41
	 */
	public static Pair<List<IMutation4Rec>, List<IMutation4Rec>> getIntersectionAndComplementWithAmbiguousBaseMuts(
			List<IMutation4Rec> a, List<IMutation4Rec> b) {

		if (MutationOperator.containsAmbiguousBaseMut(a) || MutationOperator.containsAmbiguousBaseMut(b)) {
			List<IMutation4Rec> intersection = new ArrayList<>();
			List<IMutation4Rec> complement = new ArrayList<>();

			for (IMutation4Rec aEle : a) {
				if (b.contains(aEle)) {
					intersection.add(aEle);
				} else {

					boolean isTrueContain = false;
					for (IMutation4Rec bEle : b) {
						String aEleAncestralState = aEle.getAncestralState();
						String aEleDerivedState = aEle.getDerivedState();
						String bEleAncestralState = bEle.getAncestralState();
						String bEleDerivedState = bEle.getDerivedState();

						if (QuickDistUtil.judgeTwoAllelesIdentities(aEleAncestralState, bEleAncestralState)
								&& QuickDistUtil.judgeTwoAllelesIdentities(aEleDerivedState, bEleDerivedState)
								&& aEle.getPosition() == bEle.getPosition()) {
							intersection.add(bEle);
							complement.add(new Mutation0302(bEle.getPosition(), bEleDerivedState, aEleDerivedState));
							isTrueContain = true;
						}
					}

					if (!isTrueContain) {
						complement.add(aEle);
					}
				}
			}
			return Pair.of(intersection, complement);
		} else {
			return getIntersectionAndComplement(a, b);
		}

	}
	
	/**
	 * 
	 * 注意使用之前一定要对这个输入的Node赋予 Mutation的突变。
	 * 
	 * @title assignValues
	 * @createdDate 2020-12-26 20:31
	 * @lastModifiedDate 2020-12-26 20:31
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param node
	 * @param date
	 * @return void
	 */
	public static void assignValues(Node4AppendTree node, LocalDate queryDate) {
		assignNodeWithStates(node);

		int childCount = node.getChildCount();
		if (childCount == 0) {
			return;
		}

		// Date, country, region for internal node
		Node4BasicNCov19 firstChild = (Node4BasicNCov19) node.getChildAt(0);
		String countryName = firstChild.getCountryName();
		String regionName = firstChild.getProvince();

		// 需要增加CGBID的赋值过程
		int firstMinChildID = Integer.MAX_VALUE;
		int secondMinChildID = Integer.MAX_VALUE;
		for (int i = 0; i < childCount; i++) {
			Node4AppendTree child = (Node4AppendTree) node.getChildAt(i);
			int childID = child.getCgbIDFirst();

			if (childID < firstMinChildID) {
				secondMinChildID = firstMinChildID;
				firstMinChildID = childID;
			} else if (childID < secondMinChildID) {
				secondMinChildID = childID;
			}
		}
		node.setCgbIDFirst(firstMinChildID);
		node.setCgbIDLast(secondMinChildID);

		//
		if (countryName != null) {
			for (int i = 1; i < childCount; i++) {
				Node4BasicNCov19 child = (Node4BasicNCov19) node.getChildAt(i);
				boolean equals = countryName.equals(child.getCountryName());
				if (!equals) {
					countryName = null;
					break;
				}
			}
		}

		if (regionName != null) {
			for (int i = 1; i < childCount; i++) {
				Node4BasicNCov19 child = (Node4BasicNCov19) node.getChildAt(i);
				boolean equals = regionName.equals(child.getProvince());
				if (!equals) {
					regionName = null;
					break;
				}
			}
		}

		if (countryName != null) {
			node.setCountryName(countryName);
		}

		if (regionName != null) {
			node.setProvince(regionName);
		}
	}

	/**
	 * 
	 * 注意：这个方法的调用要保证父节点有累积突变属性，否则会报空指针。
	 * 
	 * @title assignCumulatedMutations
	 * @createdDate 2025-04-22 10:46
	 * @since 1.7
	 * 
	 * @param node
	 * @param parent
	 * @return void
	 */
	protected static void assignCumulatedMutations(Node4AppendTree node, Node4AppendTree parent) {
		List<IMutation4Rec> cumulatedIMutation4Recs = new ArrayList<>(parent.getCumulatedMutations());

		List<IMutation4Rec> mutations = node.getMutations();
		cumulatedIMutation4Recs.addAll(mutations);
		node.setCumulatedMutations(cumulatedIMutation4Recs);
	}

	/**
	 * 
	 * 注意：这个方法的调用要保证父节点有累积突变属性，否则会报空指针。
	 * 
	 * @title assignNodeWithStatesAndMuts
	 * @createdDate 2025-04-22 10:47
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	public static void assignNodeWithStates(Node4AppendTree node) {
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);

		if (!optional.isPresent()) {
			throw new InputMismatchException("Sorry the node is the root node.");
		}
		Node4AppendTree parent = optional.get();
		List<StateAfterMutation> deepCloneListOfStateAfterMutation = MutationOperator
				.deepCloneListOfStateAfterMutation(parent.getListOfStateAfterMutations());

		try {
			for (IMutation4Rec mm : node.getMutations()) {
				wholeGenomeRecover.processOneMutation(mm, deepCloneListOfStateAfterMutation);
			}
		} catch (ParseException e) {
			// 理论上是不可能有异常出现的，出现了之后需要再抛出
			log.severe("Error cumulated mutations are:");
			log.severe(MutationOperator.mutation4RecList2FullString(node.getCumulatedMutationsWithProtection(false)));
			throw new IllegalArgumentException(e);
		}
		node.setListOfStateAfterMutations(deepCloneListOfStateAfterMutation);
	}

	/**
	 * 
	 * 注意：这个方法的调用要保证父节点有累积突变属性，否则会报空指针。
	 * 
	 * @title assignNodeWithStatesAndMuts
	 * @createdDate 2025-04-22 10:47
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	public static void assignNodeWithStatesAndMuts(Node4AppendTree node) {
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);

		if (!optional.isPresent()) {
			throw new InputMismatchException("Sorry the node is the root node.");
		}
		Node4AppendTree parent = optional.get();
		assignCumulatedMutations(node, parent);


		List<StateAfterMutation> deepCloneListOfStateAfterMutation = MutationOperator
				.deepCloneListOfStateAfterMutation(parent.getListOfStateAfterMutations());

		try {
			for (IMutation4Rec mm : node.getMutations()) {
				wholeGenomeRecover.processOneMutation(mm, deepCloneListOfStateAfterMutation);
			}
		} catch (ParseException e) {
			// 理论上是不可能有异常出现的，出现了之后需要再抛出
			log.severe("Error cumulated mutations are:");
			log.severe(MutationOperator.mutation4RecList2FullString(node.getCumulatedMutations()));
			throw new IllegalArgumentException(e);
		}
		node.setListOfStateAfterMutations(deepCloneListOfStateAfterMutation);
	}

	public static void assignNodeWithNewMutations(Node4AppendTree node) {
		List<IMutation4Rec> muts = node.getMutations();
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);		
		List<StateAfterMutation> fromStates;
		List<IMutation4Rec> newMuts = null;
		if(optional.isPresent()) {
			fromStates = optional.get().getListOfStateAfterMutations();
		}else {
			fromStates = wholeGenomeRecover.getRootStatesAfterMutations();
		}
		
		try {
			List<StateAfterMutation> toStates = MutationOperator.deepCloneListOfStateAfterMutation(fromStates);
			for (IMutation4Rec mm : muts) {
				wholeGenomeRecover.processOneMutation(mm, toStates);
			}
			newMuts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(fromStates, toStates,
					wholeGenomeRecover.getRefGenomeSequence());
		} catch (ParseException e) {
			e.printStackTrace();
		}
		node.setMutations(newMuts);
	}
	
//	/**
//	 * <pre>
//	 *旧版本代码
//	 * 判定是否需要提取一个无突变的内节点.
//	 * 返回值为是否后面还需要进行parent时间的check，如果这里退过了就返回false,没推过返回true.
//	 * 这个返回值其实就是TreeAppenderDefaultImp里面的shouldCheckTheNodeParentIsReseaonableLocal参数。
//	 * </pre>
//	 * 
//	 * @title generateNoMutInternalNode
//	 * @createdDate 2023-10-31 18:56
//	 * @lastModifiedDate 2023-10-31 18:56
//	 * @author ydl,yjn
//	 * @since 1.7
//	 * 
//	 * @param nodeOfInterest
//	 * @param queryNode
//	 * @return void
//	 */
//	public static boolean generateNoMutInternalNode(Node4AppendTree nodeOfInterest, Node4AppendTree queryNode,
//			int mutsOfNodeOfInterest2querySize, InternalNodeTimeEstimator internalNodeTimeEstimator) {
//		long adjustedBranchOfNodeOfInterest = ChronoUnit.DAYS.between(nodeOfInterest.getLocalDate(),
//				queryNode.getLocalDate());
//		int daysAdjustInAdvance = TreeBuilderParameter
//				.getTheDaysNeeded4theNumberOfMuts()[mutsOfNodeOfInterest2querySize];
//		int adjustBranchLengthInterest2query = (int) (adjustedBranchOfNodeOfInterest - daysAdjustInAdvance);
//
//		log.log(Level.FINEST, "Adjust branch length(Extra branch) of interest node to query: {0}",
//				adjustBranchLengthInterest2query);
//
//		double largestExtraBranch = calculateTheExtralBranchLength4eachNodes(nodeOfInterest);
//
//		List<Node4AppendTree> nodesThatExtraBranchNoLessThanCriteron = new ArrayList<>();
//		Node4AppendTree[] children = EvolNodeUtil.getChildrenArray(nodeOfInterest);
//		int childCount = nodeOfInterest.getChildCount();
//		for (Node4AppendTree node : children) {
//			if (node.getLength() >= TreeBuilderParameter.NEIGHBOR_CRITERION_DAYS) {
//				nodesThatExtraBranchNoLessThanCriteron.add(node);
//			}
//		}
//
//		if (nodesThatExtraBranchNoLessThanCriteron.size() == childCount) {
//			nodeOfInterest.addChild(queryNode);
//			assignValues(queryNode, queryNode.getLocalDate());
//			log.log(INFO,
//					"The node {0}'s all children needs to adjust the branch, so, we only add query. The ending check should re-infer time.",
//					nodeOfInterest.getCGBID());
//			return true;
//		}
//
//		if (largestExtraBranch > TreeBuilderParameter.NEIGHBOR_CRITERION_DAYS
//				&& adjustBranchLengthInterest2query > TreeBuilderParameter.NEIGHBOR_CRITERION_DAYS) {
//			// 这种情况进入下一步
//			log.finest(
//					"The largestExtraBranch and adjustBranchLengthInterest2query BOTH greater than  NEIGHBOR_CRITERION_DAYS");
//		} else {
//			log.finest(
//					"The largestExtraBranch or adjustBranchLengthInterest2query not greater than  NEIGHBOR_CRITERION_DAYS");
//			nodeOfInterest.addChild(queryNode);
//			assignValues(queryNode, queryNode.getLocalDate());
//
//			return true;
//		}
//
//		Node4AppendTree newParent = new Node4AppendTree();
//		// yudalnag:提醒注释，这个新的节点不需要突变，原始new出来的时候就是没有突变的
//		// newParent.setMutations(new ArrayList<>());
//		for (Node4AppendTree node : nodesThatExtraBranchNoLessThanCriteron) {
//			nodeOfInterest.removeChild(node);
//			newParent.addChild(node);
//		}
//		nodeOfInterest.addChild(newParent);
//		// 不要忘记新加入的
//		newParent.addChild(queryNode);
//
//		// 局部时间推断
//		internalNodeTimeEstimator.inferLocalDate4node(newParent);
//
//		// 新增加的判定,如果枝长被推断为1，那么就拆掉。相当于没有生成新的节点
//		long dateOfP2NewNode = ChronoUnit.DAYS.between(nodeOfInterest.getLocalDate(), newParent.getLocalDate());
//		if (dateOfP2NewNode <= 1) {
//			log.info(
//					"Ooh the branch with mutations empty is 1 days, we need to direct append the query to the nodeOfInterest.");
//			nodeOfInterest.removeChild(newParent);
//			Node4AppendTree[] childrenArray = EvolNodeUtil.getChildrenArray(newParent);
//			newParent.removeAllChild();
//			for (Node4AppendTree node : childrenArray) {
//				nodeOfInterest.addChild(node);
//			}
//			return false;
//		}
//		// 需要检查有无sibling的内节点是没有突变的，如果有那么就要将那个节点撤掉。
//		children = EvolNodeUtil.getChildrenArray(nodeOfInterest);
//		Node4AppendTree node2descard = null;
//		for (Node4AppendTree node : children) {
//			if (node == newParent) {
//				continue;
//			}
//			if (node.getMutations().isEmpty() && node.getChildCount() > 0
//					&& node.getLength() < TreeBuilderParameter.NEIGHBOR_CRITERION_DAYS) {
//				if (node2descard != null) {
//					// 不可能有两次出现这种情况，否则就是一个错误
//					String msg = "More than two nodes have to descard, the programe has error.";
//					log.log(Level.SEVERE, msg);
//					// 不要抛出错误，让它继续追加
//					System.err.println(msg);
//				}
//				node2descard = node;
//			}
//		}
//
//		if (node2descard == null) {
//			log.finest("No node to descard, so we direct assign values and return.");
//			assignValues(newParent, queryNode.getLocalDate());
//			return false;
//		}
//
//		if (newParent.getLocalDate().isAfter(node2descard.getLocalDate())) {
//			log.info("Has node to descard, children of newParent appending to old existed node.");
//			// 新生成的节点晚于老的已经存在的sibling
//			// 这个时候不需要 assignValue操作
//			Node4AppendTree[] childrenArray = EvolNodeUtil.getChildrenArray(newParent);
//			nodeOfInterest.removeChild(newParent);
//			newParent.removeAllChild();
//			for (Node4AppendTree node : childrenArray) {
//				node2descard.addChild(node);
//			}
//		} else {
//			// 反之，老的sibling 需要撤销，children接到新生成的节点。
//			// 注意这个时候仍旧要 进行 assignValues操作
//			log.info("Has node to descard, children of old existed node appending to new parent .");
//
//			Node4AppendTree[] childrenArray = EvolNodeUtil.getChildrenArray(node2descard);
//			nodeOfInterest.removeChild(node2descard);
//			node2descard.removeAllChild();
//			for (Node4AppendTree node : childrenArray) {
//				newParent.addChild(node);
//			}
//
//			assignValues(newParent, queryNode.getLocalDate());
//		}
//
//		// 处理一叉树
//		// 因为可能会出现一个节点后面有且只有两个无突变枝，经过上一步处理会生成一叉树
//		if (nodeOfInterest.getChildCount() == 1) {
//			Node4AppendTree pOfInterestedNode = EvolNodeUtil.getParent(nodeOfInterest).get();
//			pOfInterestedNode.removeChild(nodeOfInterest);
//			Node4AppendTree childOfInterestedNode = (Node4AppendTree) nodeOfInterest.getChildAt(0);
//			nodeOfInterest.removeChild(childOfInterestedNode);
//			childOfInterestedNode.getMutations().addAll(nodeOfInterest.getMutations());
//			pOfInterestedNode.addChild(childOfInterestedNode);
//		}
//
//		return false;
//	}

	/**
	 * 
	 * 当一个节点下有超过1个的无突变内节点时，进行将子节点拆解下来消除多个无突变节点的操作。
	 * 
	 * @title processNoMutInternalChild
	 * @createdDate 2023-11-16 13:44
	 * @lastModifiedDate 2023-11-16 13:44
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	public static boolean processNoMutInternalChild(Node4BasicNCov19 node) {
		List<Node4BasicNCov19> noMutChildren = checkNoMutInternalChild(node);
		// 有不止一个无突变的内节点
		if (noMutChildren.size() > 1) {
			for (Node4BasicNCov19 c : noMutChildren) {
				Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(c);
				node.removeChild(c);
				c.removeAllChild();
				for (Node4BasicNCov19 cc : childrenArray) {
					node.addChild(cc);
				}
			}

			return true;
		}
		return false;
	}

	/**
	 * 
	 * 获取一个节点的子节点中的无突变的内节点的列表。
	 * 
	 * @title checkNoMutInternalChild
	 * @createdDate 2023-11-16 13:43
	 * @lastModifiedDate 2023-11-16 13:43
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return List<Node4BasicNCov19>
	 */
	public static List<Node4BasicNCov19> checkNoMutInternalChild(Node4BasicNCov19 node) {
		Node4BasicNCov19[] children = EvolNodeUtil.getChildrenArray(node);
		List<Node4BasicNCov19> noMutChildren = new ArrayList<Node4BasicNCov19>();
		for (Node4BasicNCov19 c : children) {
			if (c.getMutations().size() == 0 && c.getChildCount() != 0) {
				// 无突变的内节点
				noMutChildren.add(c);
			}
		}

		return noMutChildren;
	}

	/**
	 * <pre>
	 * 判定是否需要提取一个无突变的内节点。
	 * 这个方法主要用于决定局部的拓扑结构，包括append过程有新节点加入后，
	 * 或者进行无突变节点拓扑结构校正。
	 * 
	 * 注意：1. 调用前要保证TreeBuilderParameter被初始化
	 * 2. 该方法默认树上本身是没有无突变内节点sibling的。
	 * 
	 * 返回值为是否后面还需要进行parent时间的check，如果这里退过了就返回false,没推过返回true.
	 * 这个返回值其实就是TreeAppenderDefaultImp里面的shouldCheckTheNodeParentIsReseaonableLocal参数。
	 * </pre>
	 * 
	 * @title generateNoMutInternalNode
	 * @createdDate 2023-10-31 18:56
	 * @lastModifiedDate 2023-10-31 18:56
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param nodeOfInterest
	 * @param queryNode
	 * @return boolean
	 */
	public static boolean generateNoMutInternalNode(Node4BasicNCov19 nodeOfInterest) {
		int commonBranchLength = 0;
		boolean hasNoMutInternalNodeLessThanCommonBranch = true;

		while (hasNoMutInternalNodeLessThanCommonBranch) {
			// 确定最佳拓扑结构对应的提取枝长
			commonBranchLength = determineLocalTopology(nodeOfInterest);

			// 根据提取枝长调整拓扑结构。等于0的时候不用做任何操作。
			if (commonBranchLength == 0) {
				return true;
			}

			// 需要生成无突变的内枝
			// 计算nodeOfInterest的所有子节点根据突变数目矫正后的额外枝长存储在节点的 length属性里面,后面就可以直接用了
			calculateTheExtralBranchLength4eachChildren(nodeOfInterest);

			Node4BasicNCov19[] children = EvolNodeUtil.getChildrenArray(nodeOfInterest);
			int countChildWithMut = 0;
			for (Node4BasicNCov19 c : children) {

				if (c.getMutations().size() == 0 && c.getChildCount() != 0 && c.getLength() <= commonBranchLength) {
					// 如果存在无突变的内枝小于提取枝长，就拆下来所有子节点重新算
					Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(c);
					nodeOfInterest.removeChild(c);
					c.removeAllChild();
					for (Node4BasicNCov19 cc : childrenArray) {
						nodeOfInterest.addChild(cc);
					}

				} else {
					countChildWithMut++;

				}
			}

			// 没有无突变的内枝小于commonBranchLess了，不再需要循环计算了。
			if (countChildWithMut == children.length) {
				hasNoMutInternalNodeLessThanCommonBranch = false;
			}
		}

		// 需要生成无突变的内枝
		Node4AppendTree noMutMidNode = new Node4AppendTree();
		List<IMutation4Rec> muts4MidNode = new ArrayList<>();
		noMutMidNode.setMutations(muts4MidNode);
		Node4BasicNCov19[] children = EvolNodeUtil.getChildrenArray(nodeOfInterest);

		// 重新计算nodeOfInterest的当前所有子节点根据突变数目矫正后的额外枝长，存储在节点的 length属性里面,后面就可以直接用了
		calculateTheExtralBranchLength4eachChildren(nodeOfInterest);
		for (Node4BasicNCov19 c : children) {
			int childLength =(int) ChronoUnit.DAYS.between(nodeOfInterest.getLocalDate(), c.getLocalDate());
			//if (c.getLength() > commonBranchLength) {
			if (childLength > commonBranchLength) {
				// 将需要提取的节点添加到midNode后面
				nodeOfInterest.removeChild(c);
				noMutMidNode.addChild(c);
			}

		}

		if (nodeOfInterest.getChildCount() == 0) {
			// 所有子节点都提取到noMutMidNode后面了，就不用生成noMutMidNode了
			Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(noMutMidNode);
			noMutMidNode.removeAllChild();
			for (Node4BasicNCov19 n : childrenArray) {
				nodeOfInterest.addChild(n);
			}
			nodeOfInterest.setLocalDate(nodeOfInterest.getLocalDate().plusDays(commonBranchLength));
//			String msg = "All nodes extracted.";
//			log.log(Level.SEVERE, msg);
			return false;
		} else {
			// 将新生成的无突变中间节点接到nodeOfInterest后面，并给新生成的中间节点赋值时间
			nodeOfInterest.addChild(noMutMidNode);
			assignNodeWithStates(noMutMidNode);
			LocalDate noMutMidNodeDate = nodeOfInterest.getLocalDate().plusDays(commonBranchLength);
			noMutMidNode.setLocalDate(noMutMidNodeDate);

		}

		// ==============一些检验==================
		/*
		 * 检查是否还有sibling的内节点是没有突变的，如果有那么就要将那个节点撤掉然后再计算。 理论上前面通过while不断拆解计算，应该不会出现这个情况。
		 */

		// 抛出提示，暂不处理，方便后续debug。debug完用RoutinePolish_MergeParallelNoMutPath处理就行
		List<Node4BasicNCov19> noMutChildren = checkNoMutInternalChild(nodeOfInterest);
		if (noMutChildren.size() > 1) {
			String msg = "Still has two no mut internal nodes , the programe has error.";
			System.err.println(msg);
		}

		return false;

	}

	/**
	 * <pre>
	 * 通过枚举计算一个内节点下左右子节点的不同拓扑结构对应的似然值，确定局部的最佳拓扑结构。
	 * 返回值为提取一个枝长为多少的无突变内枝。
	 * </pre>
	 * 
	 * @title determineLocalTopology
	 * @createdDate 2023-11-10 10:54
	 * @lastModifiedDate 2023-11-10 10:54
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return int
	 */
	public static int determineLocalTopology(Node4BasicNCov19 node) {

		LocalDate nodeDate = node.getLocalDate();

		// 计算node的子节点的externalLength的长度
		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		int maxLength = 0;
		for (Node4BasicNCov19 child : children) {
			int childBranchLength =(int) ChronoUnit.DAYS.between(node.getLocalDate(), child.getLocalDate());
			if (childBranchLength > maxLength) {
				maxLength = childBranchLength;
			}
		}

		double[] logliOfMut0 = TreeBuilderParameter.getInternalNodeTimeEstimator()
				.getLogLiklihoodAccordingToObsNumberOfMuts(0);

		// 取[0,maxLength-1]，算每个构型的似然
		double maxValue = Integer.MIN_VALUE;
		int bestJudgeDays = 0;
		for (int i = 0; i < maxLength; i++) {
			double likeli = 0;
			if (i != 0) {
				likeli += logliOfMut0[i];
			}
			int countExtract = 0;
			for (Node4BasicNCov19 child : children) {
				LocalDate childDate = child.getLocalDate();
				int childBranchLength = (int) (ChronoUnit.DAYS.between(nodeDate, childDate));
				int obsMuts = child.getMutations().size();
				double[] childLikeLi = TreeBuilderParameter.getInternalNodeTimeEstimator()
						.getLogLiklihoodAccordingToObsNumberOfMuts(obsMuts);

				int t = childBranchLength;
				// 子节点的矫正时长大于i(提取枝长)时，该叶子可提取
				if (childBranchLength > i) {
					t = childBranchLength - i;
					countExtract++;
				}

				double childLikeli = childLikeLi[t];
				likeli += childLikeli;
			}

			if (countExtract == 1) {
				// 只能提取出一个子节点，会生成一叉树。从这个提取长度开始到更大提取长度的拓扑结构都不用考虑了。
				break;
			}
			// 取最大的
			if (likeli > maxValue) {
				maxValue = likeli;
				bestJudgeDays = i;
			}
		}

//		==============一些测试时的输出=============
//		List<Integer> childMutSize = new ArrayList<Integer>();
//		List<Integer> childBranchLength = new ArrayList<Integer>();
//		for (Node4BasicNCov19 child : children) {
//			LocalDate localDate = child.getLocalDate();
//
//			int t = (int) (ChronoUnit.DAYS.between(nodeDate, localDate));
//			childBranchLength.add(t);
//			childMutSize.add(child.getMutations().size());
//		}
//
//		System.out.println(node.getCGBID() + "\t" + bestJudgeDays + "\t" + maxValue + "\t" + "\t" + childMutSize + "\t"
//				+ childBranchLength);
//		=============================
		return bestJudgeDays;
	}

	/**
	 * <pre>
	 * 返回节点根据突变数量的矫正时间。需要传入节点和节点的parent。
	 * 这里还需要传入parent一个是因为没有parent的节点没有时间枝长无法计算。
	 * 另一个是有时候需要对子子节点批量计算，可以避免在这个方法内重复getParent。
	 * </pre>
	 * 
	 * @title calculateExtralBranchLength
	 * @createdDate 2023-11-10 13:57
	 * @lastModifiedDate 2023-11-10 13:57
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param child
	 * @param node
	 * @return
	 * @return double
	 */
	private static double calculateExtralBranchLength(Node4BasicNCov19 child, Node4BasicNCov19 node) {

		long nodeLengthInDate = ChronoUnit.DAYS.between(node.getLocalDate(), child.getLocalDate());
		double adjustedBranchLen = 0;

		int mutationSize = child.getMutations().size();
		if (mutationSize == 0) {
			adjustedBranchLen = nodeLengthInDate;
		} else {
			int daysAdjustInAdvance2 = TreeBuilderParameter.getTheDaysNeeded4theNumberOfMuts()[mutationSize];
			adjustedBranchLen = nodeLengthInDate - daysAdjustInAdvance2;
		}

		if (adjustedBranchLen < 0) {
			adjustedBranchLen = 0;
		}

		return adjustedBranchLen;
	}

	/**
	 * <pre>
	 * 计算nodeOfInterest的所有子节点根据突变数目矫正后的额外枝长。并存储在节点的 length属性里面。
	 * 同时返回子节点额外枝长的最大值。
	 * </pre>
	 * 
	 * @title calculateTheExtralBranchLength4eachChildren
	 * @createdDate 2023-11-10 14:00
	 * @lastModifiedDate 2023-11-10 14:00
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param nodeOfInterest
	 * @return
	 * @return double
	 */
	private static double calculateTheExtralBranchLength4eachChildren(Node4BasicNCov19 nodeOfInterest) {
		// Start: 赋值额外枝长 =================================
		double largestBranch = -100000;
		Node4BasicNCov19[] children = EvolNodeUtil.getChildrenArray(nodeOfInterest);
		for (Node4BasicNCov19 c : children) {
			double adjustedBranchLen = calculateExtralBranchLength(c, nodeOfInterest);
			c.setLength(adjustedBranchLen);

			if (adjustedBranchLen > largestBranch) {
				largestBranch = adjustedBranchLen;
			}
		}
		// End: 赋值额外枝长 =================================
		return largestBranch;
	}
}
