package genBrowser2.server;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import com.alibaba.fastjson.JSON;

import genBrowser2.server.getsampletree.SampleParamBean;

/**
 * 
 * 客户端发送Http请求的工具类
 * 
 * @title HttpClientUtils
 * @createdDate 2022-12-02 11:37
 * @lastModifiedDate 2022-12-02 11:37
 * @author yjn
 * @since 1.7
 *
 */
public class HttpClientUtils {

	public static final String CHARSET_UTF_8 = "utf-8";

	/**
	 * 
	 * 封装HTTP POST方法
	 * 
	 * @title doHttpPostResponseJson
	 * @createdDate 2022-12-02 11:36
	 * @lastModifiedDate 2022-12-02 11:36
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param url
	 * @param data
	 * @param out
	 * @return
	 * @throws ClientProtocolException
	 * @throws IOException
	 * @return String
	 */
	public static String doHttpPostResponseJson(String url, String data, OutputStream out)
			throws ClientProtocolException, IOException {
		CloseableHttpClient httpClient = HttpClients.createDefault();
		HttpPost httpPost = new HttpPost(url);
		// 设置请求和传输超时时间
//		RequestConfig requestConfig = RequestConfig.custom().setSocketTimeout(60000).setConnectTimeout(60000).build();
//		httpPost.setConfig(requestConfig);

		// 设置请求头
		httpPost.setHeader("Content-Type", "application/json");
		// 设置请求参数
		httpPost.setEntity(new StringEntity(data, CHARSET_UTF_8));
		// 执行HttpPost请求,获取HttpResponse实例
		CloseableHttpResponse response = httpClient.execute(httpPost);

		// 从HttpResponse实例中获取状态码,错误信息,以及响应内容
		String httpEntityContent = getHttpEntityContent(response, out);
		httpPost.abort();
		httpClient.close();

		return httpEntityContent;
	}

	/**
	 * 获得响应HTTP实体内容
	 *
	 * @param response
	 * @return
	 * @throws IOException
	 * @throws UnsupportedEncodingException
	 */
	private static String getHttpEntityContent(HttpResponse response, OutputStream out)
			throws IOException, UnsupportedEncodingException {
		if (response.getStatusLine().getStatusCode() == 200) {
			HttpEntity entity = response.getEntity();
			if (entity != null) {
				InputStream in = entity.getContent();

				byte[] buffer = new byte[1000];
				int n;
				while ((n = in.read(buffer)) != -1) { // 读取到缓冲区
					out.write(buffer, 0, n);
				}

				out.close();
				in.close();

				System.out.println(buffer.length);

			}
		} else {
			String tmpstr = EntityUtils.toString(response.getEntity(), CHARSET_UTF_8);
			System.out.println(tmpstr);
		}

		return "";
	}

	public static void main(String[] args) {
		String url = "http://ngdc.cncb.ac.cn/cgbrest/tree/sample";

		int width = 200;
		int height = 200;
		String cgbid = "CGB3266104.3284040";
		boolean iszip = true;
		int xDensity = 1;
		int yDensity = 1;
		List<String> searchCriteria = new ArrayList();
		searchCriteria.add("A23403G+C3037T");
		searchCriteria.add("EPI_ISL_596489");
		searchCriteria.add("CGB123");

		String[] selfSelectedNodes = new String[] { "CGB1.1", "CGB1.2", "CGB1.3" };

		// 使用SampleParamBean对象也是可以的
		SampleParamBean paramBean = new SampleParamBean();
		paramBean.setWidth(width);
		paramBean.setHeight(height);
		paramBean.setCgbid(cgbid);
//		paramBean.setSearchCriteria(searchCriteria);
//		paramBean.setSelfSelectedNodes(selfSelectedNodes);
		String json = JSON.toJSONString(paramBean);

		System.out.println(json);

		try {
			OutputStream out = new FileOutputStream(new File(
					"/Users/yudalang/EveryDayWork/20230205/post/test2.zip"));
			HttpClientUtils.doHttpPostResponseJson(url, json, out);
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
