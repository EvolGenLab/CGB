package genBrowser2.server.getsampletree;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.commons.lang3.tuple.Pair;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.sample.CombinedUserOperationsStructureUsedInProgram;
import genBrowser2.sample.FilterConditionLeafSpecificKeeper;
import genBrowser2.server.ByteInformationDecoder;
import genBrowser2.server.IOEncapsulator2dot0WithSimplifiedProperity;
import genBrowser2.server.ReturnInformationHeaderEm;
import genBrowser2.server.coldchain.ColdChainDetectionResults;
import genBrowser2.server.coldchain.ColdChainRecords;
import genBrowser2.server.tracing.TracingResults;
import genBrowser2.server.tracing.TracingStatesBean;

public class SampleCalculateHelper {

	private ReturnStates returnStates = new ReturnStates();

	public SampleCalculateHelper() {

	}

	/**
	 * 
	 * 把UserOperatorRecoder转化成供后端抽样程序使用的CombinedUserOperationsStructureUsedInProgram
	 * 
	 * @title assembleFullOperations
	 * @since 1.7
	 * 
	 * @param userOperatorRecoder
	 * @param userOperationsInProgram
	 * @return void
	 */
	public void assembleFullOperations(UserOperatorRecoder userOperatorRecoder,
			CombinedUserOperationsStructureUsedInProgram userOperationsInProgram) {

		/**
		 * 用户搜索 注意这个搜索如果有过滤操作需要在过滤之后才能进行。
		 */
		List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();
		List<String> searchCriteria = userOperatorRecoder.getSearchCriteria();
		int size = isSearchCriteriaFiltered.size();
		if (size != searchCriteria.size()) {
			throw new IllegalArgumentException("The size is not equal, please check the input data.");
		}

		/**
		 * 合并不过滤的搜索字符串
		 */

		mergeSearchCriterions(isSearchCriteriaFiltered, searchCriteria);

		{
			size = isSearchCriteriaFiltered.size();
			for (int i = 0; i < size; i++) {
				Boolean boolean1 = isSearchCriteriaFiltered.get(i);
				String string = searchCriteria.get(i);

				userOperationsInProgram.searchCriterionList.add(Pair.of(string, boolean1));
			}
		}

		{
			/**
			 * 用户折叠
			 */
			List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();
			if (collapsedNodes != null && collapsedNodes.size() > 0) {
				for (String string : collapsedNodes) {
					CGBID build = CGBID.build(string);
					userOperationsInProgram.userCollapsedInternalNodes.add(build);
				}
				userOperationsInProgram.hasCollapsedOperations = true;
			}
		}

		{
			/**
			 * 用户选中
			 */
			String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();
			if (selfSelectedNodes != null && selfSelectedNodes.length > 0) {
				for (String string : selfSelectedNodes) {
					CGBID build = CGBID.build(string);
					userOperationsInProgram.userSelfSelectedNodes.add(build);
				}
				userOperationsInProgram.hasUserSelfSelectedOperations = true;
			}
		}

//		{
//			// There is no descendant selected nodes properties anymore.
//			String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
//			if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
//				for (String string : descendantSelectedNodes) {
//					CGBID build = CGBID.build(string);
//					userOperationsInProgram.userDescendentsSelectedNodes.add(build);
//				}
//				userOperationsInProgram.hasUserDescendentsSelectedOperations = true;
//			}
//		}

		{
			/**
			 * 用户过滤
			 */
			boolean hasUserFilterOperations = userOperatorRecoder.hasUserLeafSpecificFilterOperations();

			if (hasUserFilterOperations) {
				userOperationsInProgram.hasUserLeafSpecificFilterOperations = true;

				FilterConditionLeafSpecificKeeper leafSpecificKeepCondition = userOperationsInProgram.leafSpecificKeepCondition;
				if (userOperatorRecoder.hasDoneAgefilter()) {
					leafSpecificKeepCondition.setAgeFilter(userOperatorRecoder.getAgeStart(),
							userOperatorRecoder.getAgeEnd());
				}
				if (userOperatorRecoder.hasDoneCountryfilter()) {
					leafSpecificKeepCondition.setContryFilter(userOperatorRecoder.getCountryCodeList());
				}

				if (userOperatorRecoder.hasDoneSexFilter()) {
					leafSpecificKeepCondition.setSexFilter(userOperatorRecoder.getSexSelectlString());
				}

				if (userOperatorRecoder.hasDoneDatefilter()) {
					leafSpecificKeepCondition.setDateFilter(userOperatorRecoder.getDateStart(),
							userOperatorRecoder.getDateEnd());
				}
			}

		}
	}

	/**
	 * <pre>
	 * situation 1:
	 * Change the format of :
	 * searchA	false
	 * searchB	true
	 * 
	 * to the format of 
	 * searchA;searchB	true
	 * 
	 * situation 2:
	 * Change the format of :
	 * searchA false 
	 * searchB false 
	 * 
	 * to the format of 
	 * searchA;searchB true
	 * 
	 * </pre>
	 * 
	 * Note: the situation2 will only appear in the last of search records.
	 * 
	 * @param isSearchCriteriaFiltered
	 * @param searchCriteria
	 */
	protected void mergeSearchCriterions(List<Boolean> isSearchCriteriaFiltered, List<String> searchCriteria) {
		if (isSearchCriteriaFiltered.size() < 2) {
			return;
		}

		ListIterator<Boolean> listIteratorOfFilter = isSearchCriteriaFiltered.listIterator();
		ListIterator<String> listIteratorOfCriteria = searchCriteria.listIterator();
		// Be caution to the ListIterator API, especially the remove and set method.
		String prevString = listIteratorOfCriteria.next();
		Boolean prevFilterd = listIteratorOfFilter.next();

		while (listIteratorOfFilter.hasNext()) {
			Boolean current = listIteratorOfFilter.next();
			String currentString = listIteratorOfCriteria.next();
			if (!prevFilterd) {
				// if (!current) {
				String concatString = prevString.concat(";").concat(currentString);

				// Need two previous operations, because the first operation is
				// still return the same value
				listIteratorOfFilter.previous();
				listIteratorOfFilter.previous();
				listIteratorOfFilter.remove();
				// Do not need a next operation
				listIteratorOfFilter.next();

				listIteratorOfCriteria.remove();
				listIteratorOfCriteria.previous();
				listIteratorOfCriteria.set(concatString);
				listIteratorOfCriteria.next();
				currentString = concatString;
				// }
			}

			prevString = currentString;
			prevFilterd = current;
		}
	}

	/**
	 * 
	 * 像客户端返回树抽样服务的结果文件
	 * 
	 * @title exportContent2client
	 * @createdDate 2023-03-31 11:22
	 * @lastModifiedDate 2023-03-31 11:22
	 * @since 1.7
	 * 
	 * @param sarsCov2Data
	 * @param ret
	 * @param outputStream
	 * @param isBranchTypeIsTime
	 * @throws Exception
	 * @return void
	 */
	public void exportContent2client(NCov19Data<GraphicsNode> sarsCov2Data, SampleResults ret,
			OutputStream outputStream, boolean isBranchTypeIsTime) throws Exception {
		ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream);

		addSampleResults2Zip(zipOutputStream, sarsCov2Data, ret, isBranchTypeIsTime);

		zipOutputStream.close();
	}

	/**
	 * 
	 * 将抽样服务的返回文件添加到zip流中
	 * 
	 * @title addSampleResults2Zip
	 * @createdDate 2023-03-31 11:21
	 * @lastModifiedDate 2023-03-31 11:21
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param zipOutputStream
	 * @param sarsCov2Data
	 * @param ret
	 * @param isBranchTypeIsTime
	 * @throws Exception
	 * @return void
	 */
	private void addSampleResults2Zip(ZipOutputStream zipOutputStream, NCov19Data<GraphicsNode> sarsCov2Data,
			SampleResults ret, boolean isBranchTypeIsTime) throws Exception {
		{
			ZipEntry zipEntry = new ZipEntry("mainDataFile.txt");
			zipOutputStream.putNextEntry(zipEntry);
			IOEncapsulator2dot0WithSimplifiedProperity.exportRootNode2standardVersionIn(ret,
					sarsCov2Data.getMutationRateString(), zipOutputStream, isBranchTypeIsTime);
			zipOutputStream.closeEntry();
		}
		{
			ZipEntry zipEntry = new ZipEntry("returnedState.json");
			zipOutputStream.putNextEntry(zipEntry);

			ReturnStates returnStates = convertSampleResultsToReturnStates(ret);
			String jsonString = JSONObject.toJSONString(returnStates);

			zipOutputStream.write(jsonString.getBytes(StandardCharsets.US_ASCII));

			zipOutputStream.closeEntry();
		}
	}

	private ReturnStates convertSampleResultsToReturnStates(SampleResults ret) {
		returnStates.setAgeMax(ret.ageMax);
		returnStates.setAgeMin(ret.ageMin);
		returnStates.setDateMin(ret.dateMin);
		returnStates.setDateMax(ret.dateMax);

		List<String> searchedNodes = ret.getSearchedNodes();
		returnStates.getSearchedNodes().clear();
		if (searchedNodes == null || searchedNodes.isEmpty()) {

		} else {
			returnStates.setSearchedNodes(searchedNodes);
		}
		returnStates.setInformation(ReturnInformationHeaderEm.SUCCESS.getInforHeader());

		return returnStates;
	}

	/**
	 * 
	 * 以outputStream的形式向客户端返回Tracing服务的结果
	 * 
	 * @title exportTracingResults2client
	 * @createdDate 2023-04-01 11:15
	 * @lastModifiedDate 2023-04-01 11:15
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sarsCov2Data
	 * @param isBranchTypeIsTime
	 * @param outputStream
	 * @param tracingResults
	 * @throws Exception
	 * @return void
	 */
	public void exportTracingResults2client(NCov19Data<GraphicsNode> sarsCov2Data, boolean isBranchTypeIsTime,
			OutputStream outputStream, TracingResults tracingResults) throws Exception {
		ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream);

		// 向zip流中添加树抽样服务的结果文件
		addSampleResults2Zip(zipOutputStream, sarsCov2Data, tracingResults.getSampleResults(), isBranchTypeIsTime);

		// 向zip流中添加tracing的结果文件
		{
			ZipEntry zipEntry = new ZipEntry("tracing.json");
			zipOutputStream.putNextEntry(zipEntry);
			List<SimpleTracingResultRecord> simpleTracingResultRecords = new ArrayList<>();

			// 注意：直接从tracingResults.getSimpleTracingResultRecords()得到的示例有可能是
			// SimpleTracingResultRecord 的子类
			for (SimpleTracingResultRecord simpleTracingResultRecord : tracingResults.getSimpleTracingResultRecords()) {
				SimpleTracingResultRecord ele = new SimpleTracingResultRecord();
				ele.setDifferences(simpleTracingResultRecord.getDifferences());
				ele.setMismatch(simpleTracingResultRecord.getMismatch());
				ele.setQuery(simpleTracingResultRecord.getQuery());
				ele.setSimilarity(simpleTracingResultRecord.getSimilarity());
				ele.setTarget(simpleTracingResultRecord.getTarget());
				simpleTracingResultRecords.add(ele);
			}
			String jsonString = JSON.toJSONString(simpleTracingResultRecords);

			zipOutputStream.write(jsonString.getBytes(StandardCharsets.US_ASCII));
			zipOutputStream.closeEntry();
		}

		// 向zip流中添加tracing的信息提示文件
		{
			ZipEntry zipEntry = new ZipEntry("tracingState.json");
			zipOutputStream.putNextEntry(zipEntry);

			TracingStatesBean tracingStatesBean = new TracingStatesBean();
			String information = tracingResults.getInformation();

			Objects.requireNonNull(information, "Sorry internal error, please contact developers.");

			tracingStatesBean.setInformation(information);
			String jsonString = JSONObject.toJSONString(tracingStatesBean);

			zipOutputStream.write(jsonString.getBytes(StandardCharsets.US_ASCII));
			zipOutputStream.closeEntry();
		}

		zipOutputStream.close();
	}

	/**
	 * 
	 * 以outputStream的形式向客户端返回冷链检测服务的结果
	 * 
	 * @title exportColdChainDetectionResults2client
	 * @createdDate 2023-05-09 20:57
	 * @lastModifiedDate 2023-05-09 20:57
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sarsCov2Data
	 * @param isBranchTypeIsTime
	 * @param outputStream
	 * @param tracingResults
	 * @throws Exception
	 * @return void
	 */
	public void exportColdChainDetectionResults2client(NCov19Data<GraphicsNode> sarsCov2Data,
			boolean isBranchTypeIsTime, OutputStream outputStream, ColdChainDetectionResults coldChainDetectionResults)
			throws Exception {
		ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream);

		// 向zip流中添加树抽样服务的结果文件
		addSampleResults2Zip(zipOutputStream, sarsCov2Data, coldChainDetectionResults.getSampleResults(),
				isBranchTypeIsTime);

		// 向zip流中添加coldChain的结果文件
		{
			ZipEntry zipEntry = new ZipEntry("coldChain.json");
			zipOutputStream.putNextEntry(zipEntry);

			List<ColdChainRecords> CGBID4ResultsNode = coldChainDetectionResults.getCGBID4ResultsNode();
			String jsonString = JSON.toJSONString(CGBID4ResultsNode);
			zipOutputStream.write(jsonString.getBytes(StandardCharsets.US_ASCII));

			zipOutputStream.closeEntry();
		}

		// 向zip流中添加信息提示文件
		{
			ZipEntry zipEntry = new ZipEntry("information.json");
			zipOutputStream.putNextEntry(zipEntry);

			TracingStatesBean tracingStatesBean = new TracingStatesBean();
			String information = coldChainDetectionResults.getInformation();

			Objects.requireNonNull(information, "Sorry internal error, please contact developers.");

			tracingStatesBean.setInformation(information);
			String jsonString = JSONObject.toJSONString(tracingStatesBean);

			zipOutputStream.write(jsonString.getBytes(StandardCharsets.US_ASCII));
			zipOutputStream.closeEntry();
		}

		zipOutputStream.close();
	}

	public List<String> exportLeafInformationsWithZipFormat(List<MinimalismNode> leafNodes,
			ByteInformationDecoder byteInformationDecoder) {

		List<String> ret = new ArrayList<>();

		final String comma = "\t";
		StringBuilder sBuilder = new StringBuilder();

		String[] LEAF_ELEMENT_NAMES = { "Leaf name", "Accession number", "CGB ID", "Mutation", "Collect date", "Age",
				"Sexul", "Country", "Province", "All mutations from root" };
		// yudalang: 去掉了BranchLength应该没有什么用，但是获取很麻烦
		for (String ele : LEAF_ELEMENT_NAMES) {
			sBuilder.append(ele).append(comma);
		}
		ret.add(sBuilder.toString());

		for (MinimalismNode leaf : leafNodes) {

			sBuilder.setLength(0);

			sBuilder.append(byteInformationDecoder.getLeafIsolateName(leaf)).append(comma);
			sBuilder.append(byteInformationDecoder.getLeafAccessionNumberString(leaf)).append(comma);
			sBuilder.append(leaf.cgbid.toString()).append(comma);

			if (leaf.getMutations() != null) {
				sBuilder.append(leaf.getMutations());
			}
			sBuilder.append(comma);

			DateTimeFormatter humanReadableDataFormat = SarsCov2ViewerController.HUMAN_READABLE_FORMAT;
			LocalDate date = byteInformationDecoder.getDateFromNodeInformation(leaf);
			if (date == null) {
				continue;
			}
			String format2 = humanReadableDataFormat.format(date);
			sBuilder.append(format2).append(comma);

			double age = byteInformationDecoder.getLeafAge(leaf);
			sBuilder.append(age == -1 ? "" : age).append(comma);
			char leafSexual = byteInformationDecoder.getLeafSexual(leaf);
			sBuilder.append(leafSexual).append(comma);

			String leafCountryString = byteInformationDecoder
					.getLeafCountryString(byteInformationDecoder.getLeafCountryCode(leaf));
			sBuilder.append(leafCountryString).append(comma);
			sBuilder.append(byteInformationDecoder.getLeafProvinceString(leaf)).append(comma);

			List<IMutation> allMutationsFromRoot = leaf.getNecleotideCumulatedMuts();

			sBuilder.append(MutationOperator.mutationList2FullString(allMutationsFromRoot));

			ret.add(sBuilder.toString());
		}

		return ret;

	}

	public List<String> exportNodeMutationInformation(MinimalismNode value) {

		List<String> ret = new ArrayList<>();
		StringBuilder sBuilder = new StringBuilder();
		OperationUtil.fastIterateTree(value, node -> {
			sBuilder.setLength(0);
			sBuilder.append(node.cgbid.toString()).append('\t');

			List<IMutation4Rec> nuclMuts = node.getMutations();
			sBuilder.append(MutationOperator.mutationList2FullString(nuclMuts));

			ret.add(sBuilder.toString());
		});

		return ret;
	}

}
