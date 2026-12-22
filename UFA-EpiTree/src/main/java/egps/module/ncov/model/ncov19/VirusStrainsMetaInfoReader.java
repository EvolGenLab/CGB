package egps.module.ncov.model.ncov19;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;

import com.alibaba.fastjson.JSON;

import egps.common.util.EGPSFileUtil;
import egps.readonlydata.BasicNeedDataObtainer;

public class VirusStrainsMetaInfoReader {
	public static final int MALE = 1;
	public static final int FEMALE = 2;

	protected List<VirusStrain> listOfStrains = new ArrayList<VirusStrain>(300000);

	protected Map<String, VirusStrain> accessionNumber2originalLineMap;

	protected final Map<String, String> provinceAbbreviation;

	private static final String UNAVAILIABLE = "N/A";
	private static Logger log = Logger.getGlobal();

	@SuppressWarnings("unchecked")
	public VirusStrainsMetaInfoReader() {
		String readLines = new BasicNeedDataObtainer().getProvnceAbbrJSONString();
		provinceAbbreviation = (Map<String, String>) JSON.parse(readLines);
	}

	public int getNumOfStrains() {
		return listOfStrains.size();
	}

	public List<VirusStrain> getListOfStrains() {
		return listOfStrains;
	}

	public void loadVirusStrainsInfo(File totalInforFile) throws ParseException, IOException {
		listOfStrains.clear();
		appendVirusStrainsInfo(totalInforFile);
	}

	public void loadVirusStrainsInfo(InputStream resourceAsStream) throws ParseException, IOException {
		listOfStrains.clear();

		List<String> contentFromInputStreamAsLines = EGPSFileUtil.getContentFromInputStreamAsLines(resourceAsStream);
		appendingByLines(contentFromInputStreamAsLines);
	}
	
	public void appendVirusStrainsInfo(File appendInforFile) throws IOException, ParseException {
		log.finest("Start to loading infor file");
		List<String> readLines = FileUtils.readLines(appendInforFile);
		log.finest("Finish loading infor file, and start to parse lines:");
		appendingByLines(readLines);
		log.finest("Finish loading lines:");
	}

	public void appendVirusStrainsInfo(List<String> totalInforList) throws ParseException, IOException {
		listOfStrains.clear();
		log.finest("Start to parse lines:");
		appendingByLines(totalInforList);
		log.finest("Finish loading lines:");
	}
	
	private void appendingByLines(List<String> readLines) throws ParseException {
		int lineIndex = 0;
		for (String line : readLines) {
			if (line.length() > 0) {
				if (line.charAt(0) == '#') { // head line, or comment line
					// ignored.
					// System.out.println("Ignored line: " + line);
				} else {
					lineIndex++;
					addOneStrainInformation(line, lineIndex);

//					if (lineIndex % 10000 == 0) {
//						System.out.println("Parsed lines ".concat(String.valueOf(lineIndex)));
//					}
				}
			}
		}
	}

	/**
	 * @throws ParseException @param line @Title:
	 *                        addOneStrainInformation @Description: Add one record!
	 * 
	 * @param: @param index @return: void @throws
	 */
	private void addOneStrainInformation(String line, int lineIndex) throws ParseException {

		String[] split = line.split("\t");
		if (split.length < 10) {
			new ParseException("Record can not less than 10", 0);
		}
		String accessionNumber = split[0]; // accessionNumber
		String isolate = split[1]; // isolate

		String country = split[3];
		String region = split[4];

		if (UNAVAILIABLE.equals(region))
			region = "";

		if (region.length() > 0 && country.equals("USA")) {
			String string = provinceAbbreviation.get(region);
			if (string != null) {
				region = string;
				// System.out.println(isolate + " " + country + ": " + abb + " -> " + region);
			}
		}
		
		double age = -1;
		String ageStr = split[5];
		if (!UNAVAILIABLE.equals(ageStr)) {
			try {
				age = Double.parseDouble(ageStr); // -1 means N/A
			} catch (NumberFormatException e) {
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add("warning for string: ");
				sJoiner.add(ageStr).add("for input accession number:");
				sJoiner.add(accessionNumber);

				throw new InputMismatchException(sJoiner.toString());
			}

		}

		int sex = -1; // -1 means N/A
		String sexStr = split[6];
		if ("M".equals(sexStr)) {
			sex = MALE;
		} else if ("F".equals(sexStr)) {
			sex = FEMALE;

		}

		// submissionDate

		int strainIndex = Integer.parseInt(split[9]);

		VirusStrain strain = new VirusStrain();

		strain.index = strainIndex;
		strain.accessionNumber = accessionNumber;
		strain.isolate = isolate;

		strain.collectionDateStr = split[2];
		strain.submittingOrg = split[8];
		strain.country = country;
		strain.region = region;

		strain.patientAge = age;
		strain.patientSex = sex;

		strain.submissionDateStr = split[7];
		// lab don not needed.
		strain.oriLine = line;

		listOfStrains.add(strain);

	}

	public VirusStrain getVirusStrain(String accessionNumber) {
		if (accessionNumber2originalLineMap == null) {
			accessionNumber2originalLineMap = new HashMap<>(getNumOfStrains());
			for (VirusStrain virusStrain : listOfStrains) {
				if (accessionNumber2originalLineMap.containsKey(virusStrain.accessionNumber)) {
					System.err.println("Sorry the sequence " + virusStrain.accessionNumber + " already exists.\t" + getClass());
				}
				accessionNumber2originalLineMap.put(virusStrain.accessionNumber, virusStrain);
			}

		}
		return accessionNumber2originalLineMap.get(accessionNumber);
	}

	public LocalDate getMostRecentCollectionDate() {
		LocalDate recentCollectionDate = null;

		int numOfStrains = getNumOfStrains();
		for (int i = 0; i < numOfStrains; i++) {
			VirusStrain virusStrain = listOfStrains.get(i);

			LocalDate collectionDate = virusStrain.getCollectionDate();
			if (recentCollectionDate == null) {
				recentCollectionDate = collectionDate;
			} else {
				if (collectionDate.isAfter(recentCollectionDate)) {
					recentCollectionDate = collectionDate;
				}
			}

		}

		return recentCollectionDate;
	}

	public LocalDate getMostRecentCollectionLocalDate() {
		return getMostRecentCollectionDate();
	}

	public LocalDate getEarliestCollectionDate() {
		LocalDate recentCollectionDate = null;

		int numOfStrains = getNumOfStrains();
		for (int i = 0; i < numOfStrains; i++) {
			VirusStrain virusStrain = listOfStrains.get(i);

			LocalDate collectionDate = virusStrain.getCollectionDate();
			if (recentCollectionDate == null) {
				recentCollectionDate = collectionDate;
			} else {
				if (collectionDate.isBefore(recentCollectionDate)) {
					recentCollectionDate = collectionDate;
				}
			}

		}

		return recentCollectionDate;
	}

	public static void main(String[] args) throws ParseException, IOException {

		File totalInforFile = new File(
				"/Users/yudalang/git/Coronavirus-genome-browser/coronavirus.genome.browser/totalDoc/currentDATA/lastInforFile/20220125/adjsted.infor3.txt");

		VirusStrainsMetaInfoReader loader = new VirusStrainsMetaInfoReader();

		loader.loadVirusStrainsInfo(totalInforFile);

		int numOfStrains = loader.getNumOfStrains();
		System.out.println(loader.getVirusStrain("EPI_ISL_7265236"));

//		List<String> outputStrings = new LinkedList<String>();
//		Map<String, VirusStrain> map = loader.accessionNumber2originalLineMap;
//		
//		for (Entry<String, VirusStrain> entry : map.entrySet()) {
//			outputStrings.add(entry.getValue().oriLine);
//		}
//		
//		FileUtils.writeLines(new File(totalInforFile.getParentFile(),"adj2.txt"), outputStrings);
//		System.out.println("Before size is " + numOfStrains +" After size is: " + map.size());
	}
}
