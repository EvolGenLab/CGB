package egps.module.ncov.model.ncov19;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.StringJoiner;

import egps.common.math.Tools;

public class VirusStrain {
	public int index = -1;
	public String accessionNumber = "";
	public String isolate = "";
	
	public String collectionDateStr;
	public String submissionDateStr;
	
	public String country = "";
	
	public String region = "";
	public String submittingOrg = "";
	public int regionIndex = -1; // If it appears only once, there is no index for the region
	
	public double patientAge = -1;
	public int patientSex = -1;
	
	public String oriLine;
	
	protected static final DateTimeFormatter dateFormatCoding = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	protected static final DateTimeFormatter dateFormatParse = DateTimeFormatter.ofPattern("yyyy-M-d");
	
	
	
	public LocalDate getCollectionDate() {
		
		LocalDate parse = null;
		
		try {
			parse = LocalDate.parse(collectionDateStr, dateFormatParse);
		} catch (Exception e) {
			System.err.println(getClass() + "\tSorry,  sequence has error happend: " + accessionNumber);
			throw e;
		}
		return parse;
	}
	
	public LocalDate getSubmissionDate() {
		return LocalDate.parse(submissionDateStr, dateFormatParse);
	}
	
	
	
	public String toString() {
		StringJoiner stringJoiner = new StringJoiner("\t");
		stringJoiner.add(accessionNumber).add(isolate).add(collectionDateStr);
		
		String formatDouble = Tools.formatDouble(patientAge);
		if ("-1".equals(formatDouble)) {
			formatDouble = "N/A";
		}
		if (region.isEmpty()) {
			region = "N/A";
		}
		stringJoiner.add(country).add(region).add(formatDouble);
		
		if (VirusStrainsMetaInfoReader.MALE == patientSex) {
			stringJoiner.add("M");
		}else if (VirusStrainsMetaInfoReader.FEMALE == patientSex) {
			stringJoiner.add("F");
		}else {
			stringJoiner.add("N/A");
		}
		stringJoiner.add(submissionDateStr);
		stringJoiner.add(submittingOrg);
		stringJoiner.add(String.valueOf(index));
		return stringJoiner.toString();
	}
	


	/**   
	 * <p>Title: hashCode</p>   
	 * <p>Description: 
	 *    TODO
	 * </p>   
	 * @return   
	 * @see java.lang.Object#hashCode()   
	 *
	 */ 
	@Override
	public int hashCode() {
		return Objects.hash(accessionNumber, index, isolate);
	}

	/**   
	 * <p>Title: equals</p>   
	 * <p>Description: 
	 *    TODO
	 * </p>   
	 * @param obj
	 * @return   
	 * @see java.lang.Object#equals(java.lang.Object)   
	 *
	 */ 
	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof VirusStrain)) {
			return false;
		}
		VirusStrain other = (VirusStrain) obj;
		return Objects.equals(accessionNumber, other.accessionNumber) && index == other.index
				&& Objects.equals(isolate, other.isolate);
	}
	
	
//	public static void main(String[] args) throws ParseException {
//		Date parse = dateFormat.parse("2021-10-01");
//		System.out.println(parse);
//		
//		LocalDate date2LocalDate = EGPSTimeUtil.date2LocalDate(parse);
//		System.out.println(date2LocalDate);
//		Date localDate2Date = EGPSTimeUtil.localDate2Date(date2LocalDate);
//		System.out.println(localDate2Date);
//	}
	
	
}
