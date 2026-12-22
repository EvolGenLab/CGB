package egps.module.ncov.model.entity;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.alibaba.fastjson.JSON;

import egps.module.ncov.util.Colors;

public class AgesEntity {
	
	private static File INPUT_EXPUT_FILE = new File("config/jsonData/ages.json");
	private static File DEFAULT_INPUT_FILE = new File("config/jsonData/defaultAge.json");
	
	private List<AgeEntity> list; 
	
	public List<AgeEntity> obatainEntities() {
		if (list == null) {
			try {
				String string = FileUtils.readFileToString(INPUT_EXPUT_FILE);
				list = JSON.parseArray(string, AgeEntity.class);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return list;
	}
	public List<AgeEntity> obatainDefaultAgeEntities() {
			try {
				String string = FileUtils.readFileToString(DEFAULT_INPUT_FILE);
				list = JSON.parseArray(string, AgeEntity.class);
			} catch (IOException e) {
				e.printStackTrace();
			}
		
		return list;
	}
	
	public Color invokeTheColorProperty(double age) {
		for (AgeEntity ageEntity : list) {
			if (age >= ageEntity.getFrom() && age < ageEntity.getTo()) {
				return Color.decode( ageEntity.getCurrentColorHexString() );
			}
		}
		
		return Color.lightGray;
	}
	
	public void saveEntites() {
		String ss = JSON.toJSONString(list);
		try {
			FileUtils.write(INPUT_EXPUT_FILE, ss);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	
	/** 内部使用，第一次产生json文件*/
	void firstSave4InternalUse() {
		List<AgeEntity> list = new ArrayList<AgeEntity>();
		
		AgeEntity age1Entity = new AgeEntity();
		age1Entity.setFrom(0);
		age1Entity.setTo(20);
		String hexFromColor1 = Colors.toHexFromColor(Color.yellow);
		age1Entity.setCurrentColorHexString(hexFromColor1);
		age1Entity.setDefaultColorHexString(hexFromColor1);
		list.add(age1Entity);
		
		AgeEntity age2Entity = new AgeEntity();
		age2Entity.setFrom(20);
		age2Entity.setTo(40);
		hexFromColor1 = Colors.toHexFromColor(Color.green);
		age2Entity.setCurrentColorHexString(hexFromColor1);
		age2Entity.setDefaultColorHexString(hexFromColor1);
		list.add(age2Entity);
		
		AgeEntity age3Entity = new AgeEntity();
		age3Entity.setFrom(40);
		age3Entity.setTo(60);
		hexFromColor1 = Colors.toHexFromColor(Color.cyan);
		age3Entity.setCurrentColorHexString(hexFromColor1);
		age3Entity.setDefaultColorHexString(hexFromColor1);
		list.add(age3Entity);
		
		AgeEntity age4Entity = new AgeEntity();
		age4Entity.setFrom(60);
		age4Entity.setTo(80);
		hexFromColor1 = Colors.toHexFromColor(Color.red);
		age4Entity.setCurrentColorHexString(hexFromColor1);
		age4Entity.setDefaultColorHexString(hexFromColor1);
		list.add(age4Entity);
		
		AgeEntity ageEntity = new AgeEntity();
		ageEntity.setFrom(80);
		ageEntity.setTo(100);
		hexFromColor1 = Colors.toHexFromColor(Color.pink);
		ageEntity.setCurrentColorHexString(hexFromColor1);
		ageEntity.setDefaultColorHexString(hexFromColor1);
		list.add(ageEntity);
		
		ageEntity = new AgeEntity();
		ageEntity.setFrom(100);
		ageEntity.setTo(200);
		hexFromColor1 = Colors.toHexFromColor(Color.black);
		ageEntity.setCurrentColorHexString(hexFromColor1);
		ageEntity.setDefaultColorHexString(hexFromColor1);
		list.add(ageEntity);
		
		
		String ss = JSON.toJSONString(list);
		try {
			FileUtils.write(INPUT_EXPUT_FILE, ss);
		} catch (IOException e) {
			e.printStackTrace();
		}
		
	}
	
	public static void main(String[] args) {
		new AgesEntity().firstSave4InternalUse();
	}

}
