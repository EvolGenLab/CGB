package genBrowser2.server.getbatchinfo;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

public class BatchInforObtainer {

	/**
	 * 服务端返回的结果是 zip压缩的一个文件,将其解压之后返回字符串列表。
	 * 
	 * 注意，这里只会读取第一个文件
	 */
	public List<String> getZipFileContentFromWeb(String urlHeader, String cgbID) throws Exception{
		
		List<String> ret = null;
		URL url = new URL(urlHeader.concat(cgbID));

		URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
		urlconn.connect();
		HttpURLConnection httpconn = (HttpURLConnection) urlconn;
		int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
		if (httpStatus != HttpURLConnection.HTTP_OK) {
			throw new IOException("Please check your Internet.");
		} else {

			InputStream inputStream = urlconn.getInputStream();
			ZipInputStream zipInputStream = new ZipInputStream(inputStream,StandardCharsets.US_ASCII);
			
			ZipEntry nextEntry = zipInputStream.getNextEntry();
			if (nextEntry == null) {
				throw new IOException("Don not have content exception.");
			}
			
			// yudalang: only deal with the first file.
			//String name = nextEntry.getName();
			ret = IOUtils.readLines(zipInputStream);
			zipInputStream.close();
		}

		return ret;
	}
	public double[] getWholeGenomeMutationRateFrequency(String urlHeader, String cgbID) throws Exception{
		
		List<String> ret = null;
		URL url = new URL(urlHeader.concat(cgbID));
		
		URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
		urlconn.connect();
		HttpURLConnection httpconn = (HttpURLConnection) urlconn;
		int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
		if (httpStatus != HttpURLConnection.HTTP_OK) {
			throw new IOException("Please check your Internet.");
		} else {
			
			InputStream inputStream = urlconn.getInputStream();
			
			List<String> readLines = IOUtils.readLines(inputStream);
			
			System.out.println(readLines.size());
		}
		
		return new double[1];
	}
	
	public static void main(String[] args) throws Exception {
		String header = "http://localhost:9999/cgbrest/tree/genomeMutFreq?CGBID=";
//		String header = "http://localhost:9999/cgbrest/tree/nodeMutationInfo?CGBID=";
//		String header = "http://localhost:9999/cgbrest/tree/leafExportInfo?CGBID=";
		
		
//		double[] clusterOfNodeInformation = new BatchInforObtainer().getWholeGenomeMutationRateFrequency(header, "CGB4630195.4630326");
//		List<String> clusterOfNodeInformation = new BatchInforObtainer().getZipFileContentFromWeb(header, "123.311");
//		List<String> clusterOfNodeInformation = new BatchInforObtainer().getZipFileContentFromWeb(header, "CGB4630195.4630326");
		List<String> clusterOfNodeInformation = new BatchInforObtainer().getZipFileContentFromWeb(header, "1.3");
		
		System.out.println("Size is: " + clusterOfNodeInformation.size());
		for (String string : clusterOfNodeInformation) {
			System.out.println(string);
		}
		
		FileUtils.writeLines(new File("/Users/yudalang/Desktop/aaa.txt"), clusterOfNodeInformation);
		
	}
}
