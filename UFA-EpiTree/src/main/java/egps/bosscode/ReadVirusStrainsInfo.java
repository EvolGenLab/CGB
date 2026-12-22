package egps.bosscode;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.List;

import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;

public class ReadVirusStrainsInfo {
	public static final int MALE = VirusStrainsMetaInfoReader.MALE;
	public static final int FEMALE = VirusStrainsMetaInfoReader.FEMALE;
	
	
	private VirusStrainsMetaInfoReader workReader = new VirusStrainsMetaInfoReader();
	private File dataInfoFile;
	
	public int getNumOfStrains() {
		return workReader.getNumOfStrains();
	}
	
	public void loadVirusStrainsInfo() {
		
		try {
			workReader.loadVirusStrainsInfo(dataInfoFile);
		} catch (ParseException | IOException e) {
			e.printStackTrace();
		}
	}
	
	public VirusStrain getVirusStrain(String accessionNumber) {
		return workReader.getVirusStrain(accessionNumber);
	}
	
	public LocalDate getMostRecentCollectionDate() {
		return workReader.getMostRecentCollectionDate();
	}

	public void setFile(File dataInfoFile) {
		this.dataInfoFile = dataInfoFile;
	}
	
	public List<VirusStrain> getListOfStrains() {
		return workReader.getListOfStrains();
	}
}
