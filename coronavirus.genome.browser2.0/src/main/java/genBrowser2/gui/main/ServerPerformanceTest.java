package genBrowser2.gui.main;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.io.IOUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import genBrowser2.server.HttpConnectionUtils;
import genBrowser2.server.coldchain.ColdChainDetectionParameters2dot0;
import genBrowser2.server.getbatchinfo.BatchInforObtainer;
import genBrowser2.server.getmeta.NodeMetaData;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.tracing.TracingParameters2dot0;

/**
 * 
 * 用于测试各个服务请求的性能
 * 
 * @title ServerPerformanceTest
 * @createdDate 2024-09-09 11:04
 * @lastModifiedDate 2024-09-09 11:04
 * @author yjn
 * @since 1.7
 *
 */
public class ServerPerformanceTest {
	private BatchInforObtainer batchInforObtainer = new BatchInforObtainer();

	public void testSampleTreeConcurrence(int clientsCount) {
		try {
			// 设置请求参数
			String json = NeededResource4CGB2dot0
					.sampleParameters2jsonString(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
			// ===========模仿多客户端请求==========

			ExecutorService executorService = Executors.newFixedThreadPool(clientsCount);
			CountDownLatch latch = new CountDownLatch(clientsCount);
			// 提交任务并执行
			for (int i = 0; i < clientsCount; i++) {
				executorService.submit(() -> {
					long startTime = System.currentTimeMillis(); // 获取开始时间
					// 线程逻辑
					try {
						InputStream testInputStream = HttpConnectionUtils
								.post(NeededResource4CGB2dot0.POST_URL.concat("sample"), json);
						long endTime = System.currentTimeMillis(); // 获取结束时间
						System.out.println("用户运行时间: " + (endTime - startTime) + "ms");
					} catch (IOException e) {
						e.printStackTrace();
					}

					latch.countDown();
					System.out.println(latch.getCount());
				});
			}

			// 关闭线程池
			System.out.println(latch.getCount());
			latch.await();
			executorService.shutdown();

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	/**
	 * 
	 * get global tree的测试
	 * 
	 * @title testSampleTree
	 * @createdDate 2025-06-03 20:21
	 * @lastModifiedDate 2025-06-03 20:21
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param repeat
	 * @return void
	 */
	public void testSampleTree(int repeat) {
		try {
			// 设置请求参数
			String json = NeededResource4CGB2dot0
					.sampleParameters2jsonString(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
			// ===========模仿多客户端请求==========

			// 提交任务并执行
			for (int i = 0; i < repeat; i++) {
				long startTime = System.currentTimeMillis(); // 获取开始时间

				InputStream testInputStream = HttpConnectionUtils
						.post(NeededResource4CGB2dot0.POST_URL.concat("sample"), json);
				long endTime = System.currentTimeMillis(); // 获取结束时间
//				System.out.println("sample请求时间: " + (endTime - startTime) + "ms");
				System.out.println(endTime - startTime);
				// 结果解析
//				startTime = System.currentTimeMillis(); // 获取开始时间
//				SampleResults ret = IOEncapsulator2dot0WithSimplifiedProperity.parsePostDataFromWebServer(
//						testInputStream, NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
//				Objects.requireNonNull(ret, "error while obtain data from Internet.");
//				endTime = System.currentTimeMillis(); // 获取结束时间
//				System.out.println("sample数据解析时间: " + (endTime - startTime) + "ms");

			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public void testSampleTreeWithUserOperation(int repeat) {
		try {
//			String serachListString = "CGB163803;CGB93530.157786;CGB232505.6564147;CGB174951;CGB22519.217367;CGB63446;CGB1192863.1541056;CGB4587093;CGB206049;CGB203939;CGB2747939;CGB600500.601547;CGB3576713;CGB1187895.1188083;CGB6721587;CGB2014997;CGB3578885;CGB3871883;CGB1227492;CGB3409214;CGB5175395.5241052;CGB5411689;CGB5053619;CGB5746903;CGB6516163.6516171;CGB5562574;CGB6345358;CGB5179951;CGB5016133;CGB6639243;CGB6728475;CGB6589156;CGB6786415;CGB6803902;CGB6464882;CGB7081840.7081842;CGB6931637.6944235;CGB6698533;CGB6580286;CGB6897437;CGB7109180;CGB6974680.7033197;CGB6988802.6994558;CGB7072578.7083784;CGB6969194;CGB7099050.7099052;CGB7026310;CGB7065061;CGB7038591;CGB7009008";
			String serachListString = "C3558T;G19894T;A16148T;C25820N;T22306TAGCGGAGACCGG;A1628C;A21416C;TTAAAGCATCTATGCCGACTACTATAGCAAAGAATACTGTTAAGAGTGTCGGTAAATTTTGTCTAGAGGCTTCATTTAATTATTTGAAGTCACCTAATTTTTCTAAACTGATAAATATTACAATTTGGTTTTTACTATTAAGTGTTTGCCTAGGTTCTTTAATCTACTCAACCGCTGCTTTAGGTGTTTTAATGTCTAATTTAGGCATGCCTTC6834-;-28879TAGGGGAACTTC;C16238G;A3139C;T15042C;T12836A;A27655-;T9183C;T12056TGTGAAGAAA;T4713G;C29400T;A20156T;G5578R;-28036GAGTAGGAGCTAGAAAA`C;T24442C;C22341G;TTCAAGAAAACTGGAACACTAAACATA735-;C17304-;AGCCATCAACTCAATATGAGT3090-;G20518-;GCCC25699GCCCN;GCTGTTGCTAAACAT13723-;A29016T;C27463G;G5837A;A25589T;T17690C;TCCTGACGGCGTAAAACACGTCTATCAGT27594-;N28271-;C25317G;ACAGGCAAA10614-;TAGTGCAGTTGGTAACATCTGTTACA8932-;A1673T;T1216G;CTTAGGAATCATCACAACTGTAGCTGCATTTCACCAAGAATGTAGTTTACAGTCATGTACTCAACATCAACCATATGTAGTTGATGACCCGTGTCCTATTCACTTCTATTCTAAATGGTATATTAGAGTAGGAGCTAGAAAATCAGCACCTTTAATTGAATTGTGCGTGGATGAGGCTGGTTCTAAATCACCCATTCAGTACATCGATATCGGTAATTATACAGTTTCCTGTTTACCTTTTACAATTAATTGCCAGAAACCTAAATTGGGTAGTCTTGTAGTGCGTTGTTCGTTCTATGAAGACTTTTTAGAGTATCATGACGTTCGTGTTGTTTTAGATTTG27911-;GC27933-;C8697G;A19445T;T10084A;-29754CTATTA;G11048C;A10021C;A26872C";

			List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

			// 设置请求参数，重复repeat次时
//			SampleParameters sampleParameters = new SampleParameters();
//			List<String> searchCriteria = new ArrayList<>();
//			List<Boolean> isSearchCriteriaFiltered = new ArrayList<>();
//			searchCriteria.add("A23403G");
//			isSearchCriteriaFiltered.add(true);
//			sampleParameters.getUserOperatorRecoder().setSearchCriteria(searchCriteria);
//			sampleParameters.getUserOperatorRecoder().setIsSearchCriteriaFiltered(isSearchCriteriaFiltered);
//			String json = NeededResource4CGB2dot0
//					.sampleParameters2jsonString(sampleParameters);

			// 提交任务并执行
			for (int i = 0; i < repeat; i++) {
				// 每次请求参数不同时
				SampleParameters sampleParameters = new SampleParameters();
				List<String> searchCriteria = new ArrayList<>();
				List<Boolean> isSearchCriteriaFiltered = new ArrayList<>();
				searchCriteria.add(searchList.get(i));
				// 测试纯搜索还是过滤
				isSearchCriteriaFiltered.add(true);
				sampleParameters.getUserOperatorRecoder().setSearchCriteria(searchCriteria);
				sampleParameters.getUserOperatorRecoder().setIsSearchCriteriaFiltered(isSearchCriteriaFiltered);
				String json = NeededResource4CGB2dot0.sampleParameters2jsonString(sampleParameters);

				long startTime = System.currentTimeMillis(); // 获取开始时间

				InputStream testInputStream = HttpConnectionUtils
						.post(NeededResource4CGB2dot0.POST_URL.concat("sample"), json);
				long endTime = System.currentTimeMillis(); // 获取结束时间
//				System.out.println("sample请求时间: " + (endTime - startTime) + "ms");
				System.out.println(endTime - startTime);

			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public void testSampleTreeWithUserOperationReturnDataSize() {
		try {

//			String serachListString = "CGB163803;CGB93530.157786;CGB232505.6564147;CGB174951;CGB22519.217367;CGB63446;CGB1192863.1541056;CGB4587093;CGB206049;CGB203939;CGB2747939;CGB600500.601547;CGB3576713;CGB1187895.1188083;CGB6721587;CGB2014997;CGB3578885;CGB3871883;CGB1227492;CGB3409214;CGB5175395.5241052;CGB5411689;CGB5053619;CGB5746903;CGB6516163.6516171;CGB5562574;CGB6345358;CGB5179951;CGB5016133;CGB6639243;CGB6728475;CGB6589156;CGB6786415;CGB6803902;CGB6464882;CGB7081840.7081842;CGB6931637.6944235;CGB6698533;CGB6580286;CGB6897437;CGB7109180;CGB6974680.7033197;CGB6988802.6994558;CGB7072578.7083784;CGB6969194;CGB7099050.7099052;CGB7026310;CGB7065061;CGB7038591;CGB7009008";
			String serachListString = "String serachListString = \"C3558T;G19894T;A16148T;C25820N;T22306TAGCGGAGACCGG;A1628C;A21416C;TTAAAGCATCTATGCCGACTACTATAGCAAAGAATACTGTTAAGAGTGTCGGTAAATTTTGTCTAGAGGCTTCATTTAATTATTTGAAGTCACCTAATTTTTCTAAACTGATAAATATTACAATTTGGTTTTTACTATTAAGTGTTTGCCTAGGTTCTTTAATCTACTCAACCGCTGCTTTAGGTGTTTTAATGTCTAATTTAGGCATGCCTTC6834-;-28879TAGGGGAACTTC;C16238G;A3139C;T15042C;T12836A;A27655-;T9183C;T12056TGTGAAGAAA;T4713G;C29400T;A20156T;G5578R;-28036GAGTAGGAGCTAGAAAA`C;T24442C;C22341G;TTCAAGAAAACTGGAACACTAAACATA735-;C17304-;AGCCATCAACTCAATATGAGT3090-;G20518-;GCCC25699GCCCN;GCTGTTGCTAAACAT13723-;A29016T;C27463G;G5837A;A25589T;T17690C;TCCTGACGGCGTAAAACACGTCTATCAGT27594-;N28271-;C25317G;ACAGGCAAA10614-;TAGTGCAGTTGGTAACATCTGTTACA8932-;A1673T;T1216G;CTTAGGAATCATCACAACTGTAGCTGCATTTCACCAAGAATGTAGTTTACAGTCATGTACTCAACATCAACCATATGTAGTTGATGACCCGTGTCCTATTCACTTCTATTCTAAATGGTATATTAGAGTAGGAGCTAGAAAATCAGCACCTTTAATTGAATTGTGCGTGGATGAGGCTGGTTCTAAATCACCCATTCAGTACATCGATATCGGTAATTATACAGTTTCCTGTTTACCTTTTACAATTAATTGCCAGAAACCTAAATTGGGTAGTCTTGTAGTGCGTTGTTCGTTCTATGAAGACTTTTTAGAGTATCATGACGTTCGTGTTGTTTTAGATTTG27911-;GC27933-;C8697G;A19445T;T10084A;-29754CTATTA;G11048C;A10021C;A26872C";

			List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

			// 提交任务并执行
			for (String searchString : searchList) {
				// 设置请求参数
				SampleParameters sampleParameters = new SampleParameters();
				List<String> searchCriteria = new ArrayList<>();
				List<Boolean> isSearchCriteriaFiltered = new ArrayList<>();
				searchCriteria.add(searchString);
				isSearchCriteriaFiltered.add(true);
				sampleParameters.getUserOperatorRecoder().setSearchCriteria(searchCriteria);
				sampleParameters.getUserOperatorRecoder().setIsSearchCriteriaFiltered(isSearchCriteriaFiltered);
				String json = NeededResource4CGB2dot0.sampleParameters2jsonString(sampleParameters);

				// 提交任务并执行

				InputStream testInputStream = HttpConnectionUtils
						.post(NeededResource4CGB2dot0.POST_URL.concat("sample"), json);
//				System.out.println("返回数据流大小为：" + getInputStreamSize(testInputStream) + "KB");
				System.out.println(getInputStreamSize(testInputStream));
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public void testSampleTreeReturnDataSize() {
		try {
			// 设置请求参数
			String json = NeededResource4CGB2dot0
					.sampleParameters2jsonString(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
			// ===========模仿多客户端请求==========

			// 提交任务并执行

			InputStream testInputStream = HttpConnectionUtils.post(NeededResource4CGB2dot0.POST_URL.concat("sample"),
					json);
			System.out.println("返回数据流大小为：" + getInputStreamSize(testInputStream) + "KB");

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	/**
	 * 
	 * Identical descendants finder服务的性能测试
	 * 
	 * @title testColdChain
	 * @createdDate 2025-07-18 16:06
	 * @lastModifiedDate 2025-07-18 16:06
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void testColdChain() {

		String serachListString = "CGB310487.4911748;CGB244393.403639;CGB167552.167553;CGB53369.53431;CGB29080.387405;CGB10395.16966;CGB96817.97070;CGB192452.192602;CGB130223.271723;CGB368108.470210;CGB2246153.2246160;CGB492676.523873;CGB276332.279573;CGB1824861.1824897;CGB4091098.4554116;CGB5923805.6012292;CGB3489087.3489275;CGB361681.395705;CGB2302803.2469774;CGB2459621.2459805;CGB6336709.6336763;CGB5164233.5206093;CGB5921397.5972381;CGB5911057.5990272;CGB4925606.4925696;CGB4545730.4555943;CGB5327802.5446236;CGB5174607.5192751;CGB5175846.5270064;CGB5989046.6065900;CGB6638431.6684153;CGB6709380.6715395;CGB6672755.6949618;CGB6816074.6817041;CGB6621901.6625548;CGB6457603.6471174;CGB6528568.6796208;CGB6843028.6893002;CGB6618837.6664432;CGB6932164.6934360;CGB7077159.7077171;CGB7017292.7037785;CGB7039055.7086128;CGB7039612.7078378;CGB7036537.7095483;CGB6968440.6991860;CGB7026426.7039877;CGB7021573.7039237;CGB7114938.7115068;CGB6975354.6975473";

		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());
		// 提交任务并执行
		for (String CGBID : searchList) {
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0 = new ColdChainDetectionParameters2dot0();
			coldChainDetectionParameters2dot0.setCGBIDString(CGBID);
			coldChainDetectionParameters2dot0
					.setSampleParameters(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);

			// 设置请求参数
			String json = NeededResource4CGB2dot0.coldChainDetectionParameters2jsonString(
					coldChainDetectionParameters2dot0.getSampleParameters(),
					coldChainDetectionParameters2dot0.getCGBIDString());

			// ===========模仿多客户端请求==========

			long startTime = System.currentTimeMillis(); // 获取开始时间

			try {
				InputStream testInputStream = HttpConnectionUtils
						.post(NeededResource4CGB2dot0.POST_URL.concat("coldchain"), json);
			} catch (IOException e) {

				e.printStackTrace();
			}
			long endTime = System.currentTimeMillis(); // 获取结束时间
//					System.out.println("sample请求时间: " + (endTime - startTime) + "ms");
			System.out.println(endTime - startTime);
			// 结果解析

		}

	}

	public void testColdChainReturnDataSize() {

		String serachListString = "CGB310487.4911748;CGB244393.403639;CGB167552.167553;CGB53369.53431;CGB29080.387405;CGB10395.16966;CGB96817.97070;CGB192452.192602;CGB130223.271723;CGB368108.470210;CGB2246153.2246160;CGB492676.523873;CGB276332.279573;CGB1824861.1824897;CGB4091098.4554116;CGB5923805.6012292;CGB3489087.3489275;CGB361681.395705;CGB2302803.2469774;CGB2459621.2459805;CGB6336709.6336763;CGB5164233.5206093;CGB5921397.5972381;CGB5911057.5990272;CGB4925606.4925696;CGB4545730.4555943;CGB5327802.5446236;CGB5174607.5192751;CGB5175846.5270064;CGB5989046.6065900;CGB6638431.6684153;CGB6709380.6715395;CGB6672755.6949618;CGB6816074.6817041;CGB6621901.6625548;CGB6457603.6471174;CGB6528568.6796208;CGB6843028.6893002;CGB6618837.6664432;CGB6932164.6934360;CGB7077159.7077171;CGB7017292.7037785;CGB7039055.7086128;CGB7039612.7078378;CGB7036537.7095483;CGB6968440.6991860;CGB7026426.7039877;CGB7021573.7039237;CGB7114938.7115068;CGB6975354.6975473";

		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());
		// 提交任务并执行
		for (String CGBID : searchList) {
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0 = new ColdChainDetectionParameters2dot0();
			coldChainDetectionParameters2dot0.setCGBIDString(CGBID);
			coldChainDetectionParameters2dot0
					.setSampleParameters(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);

			// 设置请求参数
			String json = NeededResource4CGB2dot0.coldChainDetectionParameters2jsonString(
					coldChainDetectionParameters2dot0.getSampleParameters(),
					coldChainDetectionParameters2dot0.getCGBIDString());

			// ===========模仿多客户端请求==========

			try {
				InputStream testInputStream = HttpConnectionUtils
						.post(NeededResource4CGB2dot0.POST_URL.concat("coldchain"), json);
				System.out.println(getInputStreamSize(testInputStream));
			} catch (IOException e) {

				e.printStackTrace();
			}

		}

	}

	/**
	 * 
	 * 注意这个方法计算大小会读取inputStream。后面不能再调用读取了
	 * 
	 * @title getInputStreamSize
	 * @createdDate 2024-09-20 16:08
	 * @lastModifiedDate 2024-09-20 16:08
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param inputStream
	 * @return
	 * @return double
	 */
	public static double getInputStreamSize(InputStream inputStream) {
		long size = 0;
		byte[] buffer = new byte[1024];
		int bytesRead;
		try {
			while ((bytesRead = inputStream.read(buffer)) != -1) {
				size += bytesRead;
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		double kbytes = (double) size / 1024;
		return kbytes;
	}

	public void testGetNodeWholeGenomeMutationFreq(int repeat) {
		String cgbid = "CGB1.3";

		// 提交任务并执行
		for (int i = 0; i < repeat; i++) {
			long startTime = System.currentTimeMillis(); // 获取开始时间
			try {
				List<String> content = batchInforObtainer.getZipFileContentFromWeb(
						NeededResource4CGB2dot0.POST_URL.concat("genomeMutFreq?CGBID="), cgbid);
			} catch (Exception e) {
				e.printStackTrace();
			}
			long endTime = System.currentTimeMillis(); // 获取结束时间
//			System.out.println("genomeMutFreq请求时间: " + (endTime - startTime) + "ms");
			System.out.println(endTime - startTime);
		}
	}

	public void testGetNodeWholeGenomeMutationFreqReturnDataSize() {
		String cgbid = "CGB1.3";

		// 提交任务并执行
		try {
			List<String> ret = null;
			URL url = new URL(NeededResource4CGB2dot0.POST_URL.concat("genomeMutFreq?CGBID=").concat(cgbid));

			URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
			urlconn.connect();
			HttpURLConnection httpconn = (HttpURLConnection) urlconn;
			int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
			if (httpStatus != HttpURLConnection.HTTP_OK) {
				throw new IOException("Please check your Internet.");
			} else {

				InputStream inputStream = urlconn.getInputStream();
				System.out.println("返回数据流大小为：" + getInputStreamSize(inputStream) + "KB");
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public void testGetPangoLineage() {
		String serachListString = "EPI_ISL_2883214;EPI_ISL_567629;ON277239.1;EPI_ISL_533127;EPI_ISL_1257916;EPI_ISL_757373;EPI_ISL_829016;EPI_ISL_417449;EPI_ISL_567082;EPI_ISL_983565;OL484990.1;EPI_ISL_8099865;EPI_ISL_4544900;MZ714399.1;EPI_ISL_6442003;OK171787.1;OV706307.1;EPI_ISL_8913191;EPI_ISL_2435869;OM362067.1;EPI_ISL_13319630;OQ028878.1;EPI_ISL_10709723;EPI_ISL_10933846;EPI_ISL_12380678;EPI_ISL_15907910;OP119947.1;ON143662.1;EPI_ISL_12524059;EPI_ISL_10936051;EPI_ISL_17884545;OY777401.1;EPI_ISL_18067317;EPI_ISL_18753383;EPI_ISL_18613628;EPI_ISL_17980589;EPI_ISL_18291005;OR598241.1;OR708053.1;C_AA033617.1;EPI_ISL_19756727;EPI_ISL_19304948;PQ452274.1;PQ649786.1;C_AA100040.1;PQ772550.1;EPI_ISL_19506334;PV055803.1;EPI_ISL_19283076;EPI_ISL_19515936";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchAcc : searchList) {
			String urlHeader = "https://ngdc.cncb.ac.cn/ncov/api/es/genome/query?q=";
			String string = urlHeader.concat(searchAcc);
			String lineage = "";
			URL url;

			try {
				url = new URL(string);
				long startTime = System.currentTimeMillis(); // 获取开始时间
				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {
					String content = IOUtils.toString(urlconn.getInputStream());
					if (content == null || content.isEmpty()) {
						throw new IOException("Sorry, can not get pango information with query: ".concat(searchAcc));
					}

					// 将JSON字符串解析为JSONObject
					JSONObject jsonObject = JSON.parseObject(content);
					// 获取result对象
					JSONObject result = jsonObject.getJSONObject("result");
					// 获取data数组
					JSONArray data = result.getJSONArray("data");

					// 获取指定的属性词条
					for (int i = 0; i < data.size(); i++) {
						// 获取每个对象
						JSONObject item = data.getJSONObject(i);
						// 直接获取lineage属性
						lineage = item.getString("lineage");
					}

				}
				long endTime = System.currentTimeMillis(); // 获取结束时间
				System.out.println(searchAcc + "\t" + (endTime - startTime));
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
		}
	}
	
	public void testGetPangoLineageReturnDataSize() {
		String serachListString = "EPI_ISL_2883214;EPI_ISL_567629;ON277239.1;EPI_ISL_533127;EPI_ISL_1257916;EPI_ISL_757373;EPI_ISL_829016;EPI_ISL_417449;EPI_ISL_567082;EPI_ISL_983565;OL484990.1;EPI_ISL_8099865;EPI_ISL_4544900;MZ714399.1;EPI_ISL_6442003;OK171787.1;OV706307.1;EPI_ISL_8913191;EPI_ISL_2435869;OM362067.1;EPI_ISL_13319630;OQ028878.1;EPI_ISL_10709723;EPI_ISL_10933846;EPI_ISL_12380678;EPI_ISL_15907910;OP119947.1;ON143662.1;EPI_ISL_12524059;EPI_ISL_10936051;EPI_ISL_17884545;OY777401.1;EPI_ISL_18067317;EPI_ISL_18753383;EPI_ISL_18613628;EPI_ISL_17980589;EPI_ISL_18291005;OR598241.1;OR708053.1;C_AA033617.1;EPI_ISL_19756727;EPI_ISL_19304948;PQ452274.1;PQ649786.1;C_AA100040.1;PQ772550.1;EPI_ISL_19506334;PV055803.1;EPI_ISL_19283076;EPI_ISL_19515936";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchAcc : searchList) {
			String urlHeader = "https://ngdc.cncb.ac.cn/ncov/api/es/genome/query?q=";
			String string = urlHeader.concat(searchAcc);
			String lineage = "";
			URL url;

			try {
				url = new URL(string);
				
				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {
					InputStream inputStream = urlconn.getInputStream();
					System.out.println(getInputStreamSize(inputStream) + "KB");

				}
				
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
		}
	}

	/**
	 * 
	 * 这个服务是获取一个子树的节点的mutation信息，请求时长会和clade size相关
	 * 
	 * @title testGetNodeMutationInformation
	 * @createdDate 2024-09-09 13:30
	 * @lastModifiedDate 2024-09-09 13:30
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param repeat
	 * @return void
	 */
	public void testGetNodeMutationInformation(int repeat) {
		String serachListString = "CGB3601038.3601039;CGB153660.179916;CGB26994.38340;CGB268213.268235;CGB310.619;CGB310117.310446;CGB150627.150628;CGB51728.51741;CGB106086.133199;CGB181393.187984;CGB5928645.5928647;CGB1435106.1435225;CGB1637752.1696986;CGB2052620.2077675;CGB2126930.2128769;CGB1338535.1357022;CGB1438753.1452202;CGB1501444.1789926;CGB3292363.3334523;CGB1252435.1272483;CGB4412153.4418302;CGB4986837.5024953;CGB5351663.5351665;CGB5859868.5861388;CGB5736239.5805452;CGB5061170.5074495;CGB5038353.5073615;CGB4846298.4847625;CGB4862216.4901817;CGB5764481.5780004;CGB6550309.6578573;CGB6455163.6465264;CGB6730633.6733868;CGB6858920.6859017;CGB6703995.6704685;CGB6866487.6866543;CGB6561465.6578112;CGB6546368.6548664;CGB6969677.7036506;CGB6837645.6838238;CGB7044247.7045116;CGB6985776.6993426;CGB7026482.7026530;CGB6964859.6967750;CGB7013407.7055233;CGB7017786.7017873;CGB7049532.7049834;CGB7022227.7039917;CGB6969677.7014280;CGB7047822.7049615";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchString : searchList) {
			long startTime = System.currentTimeMillis(); // 获取开始时间

			try {
				batchInforObtainer.getZipFileContentFromWeb(
						NeededResource4CGB2dot0.POST_URL.concat("nodeMutationInfo?CGBID="), searchString);
			} catch (Exception e) {

				e.printStackTrace();
			}
			long endTime = System.currentTimeMillis(); // 获取结束时间
//			System.out.println("nodeMutationInfo请求时间: " + (endTime - startTime) + "ms");
			System.out.println(searchString + "\t" + (endTime - startTime));
		}
	}

	public void testGetNodeMutationInformationReturnDataSize() {
		String serachListString = "CGB3601038.3601039;CGB153660.179916;CGB26994.38340;CGB268213.268235;CGB310.619;CGB310117.310446;CGB150627.150628;CGB51728.51741;CGB106086.133199;CGB181393.187984;CGB5928645.5928647;CGB1435106.1435225;CGB1637752.1696986;CGB2052620.2077675;CGB2126930.2128769;CGB1338535.1357022;CGB1438753.1452202;CGB1501444.1789926;CGB3292363.3334523;CGB1252435.1272483;CGB4412153.4418302;CGB4986837.5024953;CGB5351663.5351665;CGB5859868.5861388;CGB5736239.5805452;CGB5061170.5074495;CGB5038353.5073615;CGB4846298.4847625;CGB4862216.4901817;CGB5764481.5780004;CGB6550309.6578573;CGB6455163.6465264;CGB6730633.6733868;CGB6858920.6859017;CGB6703995.6704685;CGB6866487.6866543;CGB6561465.6578112;CGB6546368.6548664;CGB6969677.7036506;CGB6837645.6838238;CGB7044247.7045116;CGB6985776.6993426;CGB7026482.7026530;CGB6964859.6967750;CGB7013407.7055233;CGB7017786.7017873;CGB7049532.7049834;CGB7022227.7039917;CGB6969677.7014280;CGB7047822.7049615";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchString : searchList) {

			// 提交任务并执行
			try {

				URL url = new URL(
						NeededResource4CGB2dot0.POST_URL.concat("nodeMutationInfo?CGBID=").concat(searchString));

				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {

					InputStream inputStream = urlconn.getInputStream();
//					System.out.println("返回数据流大小为：" + getInputStreamSize(inputStream) + "KB");
					System.out.println(searchString + "\t" + getInputStreamSize(inputStream));
				}

			} catch (Exception e) {
				e.printStackTrace();
			}
		}

	}

	/**
	 * 
	 * 这个服务是获取一个子树的叶子的meta信息，请求时长会和clade size相关
	 * 
	 * @title getClusterOfNodeInformation
	 * @createdDate 2024-09-09 13:38
	 * @lastModifiedDate 2024-09-09 13:38
	 * @author yjn
	 * @since 1.7
	 * @param repeat
	 * @return void
	 */
	public void getClusterOfNodeInformation(int repeat) {
		String serachListString = "CGB3601038.3601039;CGB153660.179916;CGB26994.38340;CGB268213.268235;CGB310.619;CGB310117.310446;CGB150627.150628;CGB51728.51741;CGB106086.133199;CGB181393.187984;CGB5928645.5928647;CGB1435106.1435225;CGB1637752.1696986;CGB2052620.2077675;CGB2126930.2128769;CGB1338535.1357022;CGB1438753.1452202;CGB1501444.1789926;CGB3292363.3334523;CGB1252435.1272483;CGB4412153.4418302;CGB4986837.5024953;CGB5351663.5351665;CGB5859868.5861388;CGB5736239.5805452;CGB5061170.5074495;CGB5038353.5073615;CGB4846298.4847625;CGB4862216.4901817;CGB5764481.5780004;CGB6550309.6578573;CGB6455163.6465264;CGB6730633.6733868;CGB6858920.6859017;CGB6703995.6704685;CGB6866487.6866543;CGB6561465.6578112;CGB6546368.6548664;CGB6969677.7036506;CGB6837645.6838238;CGB7044247.7045116;CGB6985776.6993426;CGB7026482.7026530;CGB6964859.6967750;CGB7013407.7055233;CGB7017786.7017873;CGB7049532.7049834;CGB7022227.7039917;CGB6969677.7014280;CGB7047822.7049615";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchString : searchList) {

			long startTime = System.currentTimeMillis(); // 获取开始时间

			try {
				batchInforObtainer.getZipFileContentFromWeb(
						NeededResource4CGB2dot0.POST_URL.concat("leafExportInfo?CGBID="), searchString);
			} catch (Exception e) {
				e.printStackTrace();
			}
			long endTime = System.currentTimeMillis(); // 获取结束时间
//			System.out.println("leafExportInfo请求时间: " + (endTime - startTime) + "ms");
			System.out.println(searchString + "\t" + (endTime - startTime));
		}
	}

	public void getClusterOfNodeInformationReturnDataSize() {

		String serachListString = "CGB3601038.3601039;CGB153660.179916;CGB26994.38340;CGB268213.268235;CGB310.619;CGB310117.310446;CGB150627.150628;CGB51728.51741;CGB106086.133199;CGB181393.187984;CGB5928645.5928647;CGB1435106.1435225;CGB1637752.1696986;CGB2052620.2077675;CGB2126930.2128769;CGB1338535.1357022;CGB1438753.1452202;CGB1501444.1789926;CGB3292363.3334523;CGB1252435.1272483;CGB4412153.4418302;CGB4986837.5024953;CGB5351663.5351665;CGB5859868.5861388;CGB5736239.5805452;CGB5061170.5074495;CGB5038353.5073615;CGB4846298.4847625;CGB4862216.4901817;CGB5764481.5780004;CGB6550309.6578573;CGB6455163.6465264;CGB6730633.6733868;CGB6858920.6859017;CGB6703995.6704685;CGB6866487.6866543;CGB6561465.6578112;CGB6546368.6548664;CGB6969677.7036506;CGB6837645.6838238;CGB7044247.7045116;CGB6985776.6993426;CGB7026482.7026530;CGB6964859.6967750;CGB7013407.7055233;CGB7017786.7017873;CGB7049532.7049834;CGB7022227.7039917;CGB6969677.7014280;CGB7047822.7049615";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		// 提交任务并执行
		for (String searchString : searchList) {
			try {

				URL url = new URL(
						NeededResource4CGB2dot0.POST_URL.concat("leafExportInfo?CGBID=").concat(searchString));

				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {

					InputStream inputStream = urlconn.getInputStream();
//					System.out.println("返回数据流大小为：" + getInputStreamSize(inputStream) + "KB");
					System.out.println(searchString + "\t" + getInputStreamSize(inputStream));
				}

			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}

	public void testGetNodeMetaInformation(int repeat) {
		String serachListString = "163803;93530.157786;232505.6564147;174951;22519.217367;63446;1192863.1541056;4587093;206049;203939;2747939;600500.601547;3576713;1187895.1188083;6721587;2014997;3578885;3871883;1227492;3409214;5175395.5241052;5411689;5053619;5746903;6516163.6516171;5562574;6345358;5179951;5016133;6639243;6728475;6589156;6786415;6803902;6464882;7081840.7081842;6931637.6944235;6698533;6580286;6897437;7109180;6974680.7033197;6988802.6994558;7072578.7083784;6969194;7099050.7099052;7026310;7065061;7038591;7009008";

		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

//		String simpleCGBID = "7117696";
		for (int i = 0; i < repeat; i++) {

			String urlHeader = NeededResource4CGB2dot0.POST_URL.concat("nodeinfo?CGBID=");
			long startTime = System.currentTimeMillis(); // 获取开始时间

			try {
				NodeMetaData nodeMetaData = NodeMetaData.getNodeMetaData(urlHeader, searchList.get(i));
//				NodeMetaData nodeMetaData = NodeMetaData.getNodeMetaData(urlHeader, simpleCGBID);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			long endTime = System.currentTimeMillis(); // 获取结束时间
//			System.out.println("leafExportInfo请求时间: " + (endTime - startTime) + "ms");
			System.out.println(endTime - startTime);
		}

	}

	public void testGetNodeMetaInformationReturnDataSize() {
//		String simpleCGBID = "4962663.5073592";
		String serachListString = "163803;93530.157786;232505.6564147;174951;22519.217367;63446;1192863.1541056;4587093;206049;203939;2747939;600500.601547;3576713;1187895.1188083;6721587;2014997;3578885;3871883;1227492;3409214;5175395.5241052;5411689;5053619;5746903;6516163.6516171;5562574;6345358;5179951;5016133;6639243;6728475;6589156;6786415;6803902;6464882;7081840.7081842;6931637.6944235;6698533;6580286;6897437;7109180;6974680.7033197;6988802.6994558;7072578.7083784;6969194;7099050.7099052;7026310;7065061;7038591;7009008";
		List<String> searchList = Stream.of(serachListString.split(";")).collect(Collectors.toList());

		for (String s : searchList) {
			NodeMetaData meta = null;
			// 创建URL
			String urlHeader = NeededResource4CGB2dot0.POST_URL.concat("nodeinfo?CGBID=");
			String string = urlHeader.concat(s);

			URL url;
			try {
				url = new URL(string);
				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {

//					System.out.println("返回数据流大小为：" + getInputStreamSize(urlconn.getInputStream()) + "KB");
					System.out.println(getInputStreamSize(urlconn.getInputStream()));

				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

	}

	public void testTracing() {

		try {
			PrintStream ps = new PrintStream(new FileOutputStream(
					"F:\\yjn\\CGB2.0_visualization_result\\服务性能测试\\2025-07-09-data-version-result\\fasta for tracing test\\tracingGlobalSearch.txt"));

			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}

		File folder = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\服务性能测试\\2025-07-09-data-version-result\\fasta for tracing test\\alignedFAS");
		File[] listOfFiles = folder.listFiles();

		if (listOfFiles != null) {
			for (File file : listOfFiles) {

				if (file.isFile()) {
					TracingParameters2dot0 tracingParameters2dot0 = new TracingParameters2dot0();
					tracingParameters2dot0.setNumberOfRecord2keep(10);
					tracingParameters2dot0.setAmbiguousNucletideStrategy(0);
					tracingParameters2dot0.setTracingMode(1);
					File fastaFile = file;
					tracingParameters2dot0.setFastaFile(fastaFile);
					SampleParameters sampleParameter = NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME;
					tracingParameters2dot0.setSampleParameters(sampleParameter);

					long startTime = System.currentTimeMillis(); // 获取开始时间
					try {
						System.out.print(file.getName() + "\t");
						NeededResource4CGB2dot0.getZippedTracingContentFromUrl(tracingParameters2dot0);
					} catch (Exception e) {
						e.printStackTrace();
					}
					long endTime = System.currentTimeMillis(); // 获取结束时间
//            			System.out.println("tracing请求时间: " + (endTime - startTime) + "ms");

					System.out.println((endTime - startTime));
					// 这里可以添加文件读取逻辑
				}
			}
		}

	}

	public List<LocalDate> divideDateEqually(LocalDate start, LocalDate end, int parts) {
		List<LocalDate> datePoints = new ArrayList<>();
		long totalDays = ChronoUnit.DAYS.between(start, end);
		long intervalDays = totalDays / parts;

		for (int i = 0; i <= parts; i++) {
			datePoints.add(start.plusDays(i * intervalDays));
		}

		// 确保最后一个日期是结束日期（处理整数除法余数）
		if (!datePoints.get(datePoints.size() - 1).equals(end)) {
			datePoints.set(datePoints.size() - 1, end);
		}

		return datePoints;
	}

	/**
	 * 
	 * 根据时间分段均匀的抽样节点(包括内节点和叶子)
	 * 
	 * @title sampleNodeAccordingTime
	 * @createdDate 2025-06-04 10:19
	 * @lastModifiedDate 2025-06-04 10:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void sampleNodeAccordingTime() {

		File mainDataFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\mainDataFile.txt");
		File accFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\accessionNumbers.txt");
		NCov19Data data;
		// 将时间划分成5段；2019-12-01到2025-05-11
		LocalDate start = LocalDate.of(2019, 12, 5);
		LocalDate end = LocalDate.of(2025, 6, 27);

		List<LocalDate> dividedDates = divideDateEqually(start, end, 5);
		Map<Integer, List<Node4BasicNCov19>> partitioned = new HashMap<>();

		List<Node4BasicNCov19> sampledNodes = new ArrayList<>();
		int eachPartSampleSize = 10;
		// 初始化所有分区
		for (int i = 0; i < dividedDates.size() - 1; i++) {
			partitioned.put(i, new ArrayList<>());
		}

		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {

				if (node.getLocalDate() != null) {
					for (int i = 0; i < dividedDates.size() - 1; i++) {
						LocalDate lower = dividedDates.get(i);
						LocalDate upper = dividedDates.get(i + 1);

						// 判断节点属于哪个区间
						if (!node.getLocalDate().isBefore(lower)
								&& (i == dividedDates.size() - 2 ? !node.getLocalDate().isAfter(upper)
										: node.getLocalDate().isBefore(upper))) {
							partitioned.get(i).add(node);
							break;
						}
					}

				}

			});

			for (int i = 0; i < dividedDates.size() - 1; i++) {
				List<Node4BasicNCov19> nodePooList = partitioned.get(i);

				int sampleBound = nodePooList.size();
				Random random = new Random();

				for (int j = 0; j < eachPartSampleSize; j++) {
					int index = random.nextInt(sampleBound);
					Node4BasicNCov19 sampledNode = nodePooList.get(index);
					sampledNodes.add(sampledNode);
					System.out.println(sampledNode.getCGBID());
				}

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 
	 * 根据时间分段均匀的抽样节点(只包括内节点)
	 * 
	 * @title sampleInternalNodeAccordingTime
	 * @createdDate 2025-06-04 10:19
	 * @lastModifiedDate 2025-06-04 10:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void sampleInternalNodeAccordingTime() {

		File mainDataFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\mainDataFile.txt");
		File accFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\accessionNumbers.txt");
		NCov19Data data;
		// 将时间划分成5段；2019-12-01到2025-05-11
		LocalDate start = LocalDate.of(2019, 12, 5);
		LocalDate end = LocalDate.of(2025, 6, 27);

		List<LocalDate> dividedDates = divideDateEqually(start, end, 5);
		Map<Integer, List<Node4BasicNCov19>> partitioned = new HashMap<>();

		List<Node4BasicNCov19> sampledNodes = new ArrayList<>();
		int eachPartSampleSize = 10;
		// 初始化所有分区
		for (int i = 0; i < dividedDates.size() - 1; i++) {
			partitioned.put(i, new ArrayList<>());
		}

		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {

				if (node.getLocalDate() != null && node.getChildCount() > 0) {
					for (int i = 0; i < dividedDates.size() - 1; i++) {
						LocalDate lower = dividedDates.get(i);
						LocalDate upper = dividedDates.get(i + 1);

						// 判断节点属于哪个区间
						if (!node.getLocalDate().isBefore(lower)
								&& (i == dividedDates.size() - 2 ? !node.getLocalDate().isAfter(upper)
										: node.getLocalDate().isBefore(upper))) {
							partitioned.get(i).add(node);
							break;
						}
					}

				}

			});

			for (int i = 0; i < dividedDates.size() - 1; i++) {
				List<Node4BasicNCov19> nodePooList = partitioned.get(i);

				int sampleBound = nodePooList.size();
				Random random = new Random();

				for (int j = 0; j < eachPartSampleSize; j++) {
					int index = random.nextInt(sampleBound);
					Node4BasicNCov19 sampledNode = nodePooList.get(index);
					sampledNodes.add(sampledNode);
					System.out.println(sampledNode.getCGBID());
				}

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 
	 * 根据时间分段均匀的抽样节点(只抽取叶子)，输出accession号 主要供tracing服务性能测试使用
	 * 
	 * @title sampleNodeAccordingTime
	 * @createdDate 2025-06-04 10:19
	 * @lastModifiedDate 2025-06-04 10:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void sampleLeafNodeAccordingTime() {

		File mainDataFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\mainDataFile.txt");
		File accFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\accessionNumbers.txt");
		NCov19Data data;
		// 将时间划分成5段；2019-12-01到2025-05-11
		LocalDate start = LocalDate.of(2019, 12, 5);
		LocalDate end = LocalDate.of(2025, 6, 27);

		List<LocalDate> dividedDates = divideDateEqually(start, end, 5);
		Map<Integer, List<Node4BasicNCov19>> partitioned = new HashMap<>();

		List<Node4BasicNCov19> sampledNodes = new ArrayList<>();
		int eachPartSampleSize = 10;
		// 初始化所有分区
		for (int i = 0; i < dividedDates.size() - 1; i++) {
			partitioned.put(i, new ArrayList<>());
		}

		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {

				if (node.getLocalDate() != null && node.getChildCount() == 0) {
					for (int i = 0; i < dividedDates.size() - 1; i++) {
						LocalDate lower = dividedDates.get(i);
						LocalDate upper = dividedDates.get(i + 1);

						// 判断节点属于哪个区间
						if (!node.getLocalDate().isBefore(lower)
								&& (i == dividedDates.size() - 2 ? !node.getLocalDate().isAfter(upper)
										: node.getLocalDate().isBefore(upper))) {
							partitioned.get(i).add(node);
							break;
						}
					}

				}

			});

			for (int i = 0; i < dividedDates.size() - 1; i++) {
				List<Node4BasicNCov19> nodePooList = partitioned.get(i);

				int sampleBound = nodePooList.size();
				Random random = new Random();

				for (int j = 0; j < eachPartSampleSize; j++) {
					int index = random.nextInt(sampleBound);
					Node4BasicNCov19 sampledNode = nodePooList.get(index);
					sampledNodes.add(sampledNode);
					System.out.println(sampledNode.getAccessionNumber());
				}

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 
	 * 根据时间分段和clade大小均匀的抽样一些内节点
	 * 
	 * @title sampleNodeAccordingTime
	 * @createdDate 2025-06-04 10:19
	 * @lastModifiedDate 2025-06-04 10:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void sampleInternalNodeAccordingTimeAndSize() {

		File mainDataFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\mainDataFile.txt");
		File accFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\accessionNumbers.txt");
		NCov19Data data;
		// 将时间划分成5段；2019-12-01到2025-05-11
		LocalDate start = LocalDate.of(2019, 12, 5);
		LocalDate end = LocalDate.of(2025, 6, 27);

		List<LocalDate> dividedDates = divideDateEqually(start, end, 5);
		Map<Integer, List<Node4BasicNCov19>> partitionedAccordingTime = new HashMap<>();

		List<Node4BasicNCov19> sampledNodes = new ArrayList<>();
		// 初始化所有分区
		for (int i = 0; i < dividedDates.size() - 1; i++) {
			partitionedAccordingTime.put(i, new ArrayList<>());
		}

		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			EvolNodeUtil.initializeSize(root);

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {

				if (node.getLocalDate() != null && node.getChildCount() > 0) {
					for (int i = 0; i < dividedDates.size() - 1; i++) {
						LocalDate lower = dividedDates.get(i);
						LocalDate upper = dividedDates.get(i + 1);

						// 判断节点属于哪个时间区间
						if (!node.getLocalDate().isBefore(lower)
								&& (i == dividedDates.size() - 2 ? !node.getLocalDate().isAfter(upper)
										: node.getLocalDate().isBefore(upper))) {
							partitionedAccordingTime.get(i).add(node);
							break;
						}
					}

				}

			});

			// 对每个时间分区，再根据cladeSize划分成1-100，101-200，...901-1000，共十档。
			for (int i = 0; i < dividedDates.size() - 1; i++) {
				List<Node4BasicNCov19> nodePooList = partitionedAccordingTime.get(i);
				Map<Integer, List<Node4BasicNCov19>> partitionedAccordingCladeSize = new HashMap<>();

				// 初始化10个cladeSize区间
				for (int j = 1; j <= 10; j++) {
					partitionedAccordingCladeSize.put(j - 1, new ArrayList<>());
				}

				// 遍历列表并分配到对应区间
				for (Node4BasicNCov19 n : nodePooList) {
					int cladeSize = n.getSize();
					if (cladeSize >= 1 && cladeSize <= 1000) {
						int index = (cladeSize - 1) / 100; // 计算属于哪个区间 (0-9)
						partitionedAccordingCladeSize.get(index).add(n);
					}
					// 可以添加else处理不在1-1000范围内的数字
				}

				for (int j = 0; j < partitionedAccordingCladeSize.size(); j++) {
					List<Node4BasicNCov19> finalNodePooList = partitionedAccordingCladeSize.get(j);

					int sampleBound = finalNodePooList.size();
					Random random = new Random();
					int index = random.nextInt(sampleBound);
					Node4BasicNCov19 sampledNode = finalNodePooList.get(index);
					sampledNodes.add(sampledNode);
					System.out.println(sampledNode.getCGBID());
				}

			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 
	 * 随机抽出一些树上出现过的突变，用于搜索突变的性能测试
	 * 
	 * @title sampleNodeAccordingTime
	 * @createdDate 2025-06-04 10:19
	 * @lastModifiedDate 2025-06-04 10:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void sampleMutations() {

		File mainDataFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\mainDataFile.txt");
		File accFile = new File(
				"F:\\yjn\\CGB2.0_visualization_result\\data-version\\data.2025-07-09\\accessionNumbers.txt");
		NCov19Data data;

		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			Set<IMutation4Rec> mutationSet = new HashSet<>();

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {

				if (node.getLocalDate() != null) {
					mutationSet.addAll(node.getMutations());
				}

			});

			int sampleSize = 50;
			List<IMutation4Rec> mutationList = new ArrayList<>(mutationSet);
			for (int i = 0; i < sampleSize; i++) {

				int sampleBound = mutationSet.size();
				Random random = new Random();
				int index = random.nextInt(sampleBound);
				System.out.println(mutationList.get(index).getFullInformation());
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void main(String[] args) {
		ServerPerformanceTest test = new ServerPerformanceTest();
		// 模拟多用户的抽样测试
//		int clientsCount = 5;
//		test.testSampleTreeConcurrence(clientsCount);

		// 抽样树测试;sample
//		int repeat = 50;
//		test.testSampleTree(repeat);
//		test.testSampleTreeWithUserOperation(repeat);
//		test.testSampleTreeReturnDataSize();
//		test.testSampleTreeWithUserOperationReturnDataSize();

		// 序列相同样本检测
//		test.testColdChain();
//		test.testColdChainReturnDataSize();

		// 频率计算请求测试;genomeMutFreq?CGBID=
//		int repeat = 50;
//		test.testGetNodeWholeGenomeMutationFreq(repeat);
//		test.testGetNodeWholeGenomeMutationFreqReturnDataSize();

		// clade突变信息获取的请求测试.nodeMutationInfo?CGBID=
//		int repeat = 50;
//		test.testGetNodeMutationInformation(repeat);
//		test.testGetNodeMutationInformationReturnDataSize();

		// 批量获取叶子信息服务测试.leafExportInfo?CGBID=
//		int repeat = 50;
//		test.getClusterOfNodeInformation(repeat);
//		test.getClusterOfNodeInformationReturnDataSize();

		// 获取某个节点meta信息的请求测试nodeinfo?CGBID=
//		int repeat = 50;
//		test.testGetNodeMetaInformation(repeat);
//		test.testGetNodeMetaInformationReturnDataSize();

		// tracing的请求测试
//		int repeat = 5;
//		String fastaFilePath = "C:\\Users\\Evolgen\\Desktop\\tracing_test_data\\EPI_ISL_8581736_withref.fas";
//		test.testTracing();
		
		//获取pango信息的请求测试
//		test.testGetPangoLineage();
		test.testGetPangoLineageReturnDataSize();

		// 生成按照时间分段包括内节点和叶子的测试节点
//		test.sampleNodeAccordingTime();

		// 生成按照时间分段包括的内节点的测试节点
//		test.sampleInternalNodeAccordingTime();

		// 生成按照时间分段只考虑叶子的测试节点
//		test.sampleLeafNodeAccordingTime();

		// 生成按照时间和cladeSize分段的测试节点
//		test.sampleInternalNodeAccordingTimeAndSize();

		// 随机抽取突变
//		test.sampleMutations();

	}
}
