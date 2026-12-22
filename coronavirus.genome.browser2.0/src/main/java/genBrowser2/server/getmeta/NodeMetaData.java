package genBrowser2.server.getmeta;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.IOUtils;

import com.alibaba.fastjson.JSON;

/**
 * 
 * 解析服务端返回的json数据，设置节点的tooltip
 * 
 * @title NodeMetaData
 * @createdDate 2022-11-18 13:25
 * @lastModifiedDate 2022-11-18 13:25
 * @author yjn
 * @since 1.7
 *
 */
public class NodeMetaData {

	String cgbId;

	String accessionNumber;
	String strainName;
	char gender;
	double age;
	String province;

	int date;
	int dateDownwardOffset;
	int dateUpwardOffset;
	List<String> ntMut;
	Map<String, List<String>> aaMut;

	@Override
	public String toString() {
		StringBuilder sBuilder = new StringBuilder();
		sBuilder.append("cgbId:").append(cgbId).append("\t");
		sBuilder.append("accessionNumber:").append(accessionNumber).append("\t");
		sBuilder.append("strainName:").append(strainName).append("\t");
		sBuilder.append("gender:").append(gender).append("\t");
		sBuilder.append("age:").append(age).append("\t");
		sBuilder.append("province:").append(province).append("\t");
		sBuilder.append("date:").append(date).append("\t");
		sBuilder.append("dateDownwardOffset:").append(dateDownwardOffset).append("\t");
		sBuilder.append("dateUpwardOffset:").append(dateUpwardOffset).append("\t");
		sBuilder.append("ntMut:").append(ntMut).append("\t");
		sBuilder.append("aaMut:").append(aaMut);

		return sBuilder.toString();
	}

	public String getCgbId() {
		return cgbId;
	}

	public void setCgbId(String cgbId) {
		this.cgbId = cgbId;
	}

	

	public String getAccessionNumber() {
		return accessionNumber;
	}

	public void setAccessionNumber(String accessionNumber) {
		this.accessionNumber = accessionNumber;
	}

	public String getStrainName() {
		return strainName;
	}

	public void setStrainName(String strainName) {
		this.strainName = strainName;
	}

	public char getGender() {
		return gender;
	}

	public void setGender(char gender) {
		this.gender = gender;
	}

	public double getAge() {
		return age;
	}

	public void setAge(double age) {
		this.age = age;
	}

	public String getProvince() {
		return province;
	}

	public void setProvince(String province) {
		this.province = province;
	}

	public int getDate() {
		return date;
	}

	public void setDate(int date) {
		this.date = date;
	}

	public int getDateDownwardOffset() {
		return dateDownwardOffset;
	}

	public void setDateDownwardOffset(int dateDownwardOffset) {
		this.dateDownwardOffset = dateDownwardOffset;
	}

	public int getDateUpwardOffset() {
		return dateUpwardOffset;
	}

	public void setDateUpwardOffset(int dateUpwardOffset) {
		this.dateUpwardOffset = dateUpwardOffset;
	}

	public List<String> getNtMut() {
		return ntMut;
	}

	public void setNtMut(List<String> ntMut) {
		this.ntMut = ntMut;
	}

	public Map<String, List<String>> getAaMut() {
		return aaMut;
	}

	public void setAaMut(Map<String, List<String>> aaMut) {
		this.aaMut = aaMut;
	}

	/**
	 * Should input 3 not CGB3;
	 * 
	 * @param CGBID
	 * @return
	 * @throws IOException
	 */
	public static NodeMetaData getNodeMetaData(String urlHeader, String CGBID) throws IOException {
		NodeMetaData meta = null;
		// 创建URL
		String string = urlHeader.concat(CGBID);

		URL url = new URL(string);

		URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
		urlconn.connect();
		HttpURLConnection httpconn = (HttpURLConnection) urlconn;
		int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
		if (httpStatus != HttpURLConnection.HTTP_OK) {
			throw new IOException("Please check your Internet.");
		} else {

			String string2 = IOUtils.toString(urlconn.getInputStream());
			if (string2 == null || string2.isEmpty()) {
				throw new IOException("Sorry, can not get information with query: ".concat(CGBID));
			}
			meta = JSON.parseObject(string2, NodeMetaData.class);
		}

		return meta;
	}

	public static void main(String[] args) throws IOException {

		NodeMetaData nodeMetaData = getNodeMetaData("https://ngdc.cncb.ac.cn/cgbrest/tree/nodeinfo?CGBID=","5889754");

		System.out.println(nodeMetaData);
	}

}
