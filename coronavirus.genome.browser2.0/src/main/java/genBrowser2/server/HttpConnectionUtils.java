package genBrowser2.server;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.http.HttpEntity;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.entity.mime.content.StringBody;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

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
public class HttpConnectionUtils {

	public static final String CHARSET_UTF_8 = "utf-8";

	/**
	 * 
	 * 封装HttpConnection的post方法
	 * 
	 * @title post
	 * @createdDate 2022-12-11 17:03
	 * @lastModifiedDate 2022-12-11 17:03
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param urlString
	 * @param param
	 * @param out
	 * @return void
	 * @throws IOException
	 */
	public static void post(String urlString, String param, OutputStream out) throws IOException {
		InputStream in = post(urlString, param);
		writeContent2outputStream(out, in);
	}

	public static InputStream post(String urlString, String param) throws IOException {
		URL url = new URL(urlString);
		HttpURLConnection httpconn;
		httpconn = (HttpURLConnection) url.openConnection();
		httpconn.setRequestMethod("POST");

		// 设置传递参数类型
		httpconn.setRequestProperty("Content-Type", "application/json");

		httpconn.setRequestProperty("connection", "Keep-Alive");
		httpconn.setRequestProperty("Accept-Charset", CHARSET_UTF_8);

		// 输入 输出 都打开
		httpconn.setDoOutput(true);
		httpconn.setDoInput(true);

		// 开始连接
		httpconn.connect();
		// 设置请求参数
		OutputStream parameterStream = httpconn.getOutputStream();
		parameterStream.write(param.getBytes(StandardCharsets.US_ASCII));
		// parameterStream.flush();
		parameterStream.close();

		int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
		if (httpStatus != HttpURLConnection.HTTP_OK) {
			throw new IOException("Please check your Internet or check your parameters.");
		} else {
			InputStream in = httpconn.getInputStream();
			return in;
		}

	}

	/**
	 * 这个貌似是可以不引入第三方库的方式来发送 multipart表单，但是我不想鼓捣了 直接用唐老师给我的这个用第三方库的方式来发送。
	 * 
	 * @param url_to_upload_on
	 * @param file_name_with_ext
	 * @param byteArray
	 * @return
	 * @throws IOException
	 */
	public static CloseableHttpResponse postToUrlWithMultipart(String url, String json, File file) throws IOException {

		CloseableHttpClient httpclient = HttpClients.createDefault();
		HttpPost httpPost = new HttpPost(url);
		MultipartEntityBuilder create = MultipartEntityBuilder.create();
		HttpEntity httpEntity = create
				.addPart("paramBean", new StringBody(json, ContentType.APPLICATION_JSON))
		.addBinaryBody("fastaFile", file, ContentType.APPLICATION_OCTET_STREAM, file.getName()).build();

		ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) httpEntity.getContentLength());
		httpEntity.writeTo(byteArrayOutputStream);

		httpPost.setHeader("Content-Type", httpEntity.getContentType().getValue());
		// httpPost.setHeader("Content-Type","application/x-www-form-urlencoded");

		httpPost.setEntity(httpEntity);

		CloseableHttpResponse response2 = httpclient.execute(httpPost);
		StatusLine statusLine = response2.getStatusLine();
		int statusCode = statusLine.getStatusCode();
		if (statusCode != HttpURLConnection.HTTP_OK) {
			throw new IOException("Please check your Internet or check your parameters.");
		}
		return response2;
	}

	protected static void writeContent2outputStream(OutputStream out, InputStream in) throws IOException {
		byte[] buffer = new byte[1000];
		int n;
		while ((n = in.read(buffer)) != -1) { // 读取到缓冲区
			out.write(buffer, 0, n);
		}

		out.close();
		in.close();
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
//			OutputStream out = new FileOutputStream(new File(
//					"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/CGB2dot0_resources/post/CgbRestTest/test.zip"));

			OutputStream out = new FileOutputStream(
					new File("/Users/yudalang/EveryDayWork/20230205/post/useJDKhttp.zip"));

			HttpConnectionUtils.post(url, json, out);
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
