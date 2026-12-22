package egps.module.ncov.model.entity;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.alibaba.fastjson.JSON;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.Colors;

public class GendersColorEntity {

	GenderColorEntity femaleEntity;
	GenderColorEntity maleEntity;
	GenderColorEntity unknowEntity;

	final String MALE_NAME = "Male";
	final String FEMAL_NAME = "Female";
	final String UNKNOW_NAME = "Unknow";
	final private File INPUT_OUTPUT_FILE = new File("config/jsonData/genderColor.json");

	public void obatainGendersColorEntity(SarsCov2ViewerController controller) {
		List<GraphicsNode> leaves = controller.getTreeLayoutProperties().getLeaves();
		int maleNum = 0, femaleNum = 0, unknowNum = 0;
		for (GraphicsNode graphicsNode : leaves) {
			char sexual = graphicsNode.getSexual();
			if (sexual == 'F') {
				femaleNum++;
			} else if (sexual == 'M') {
				maleNum++;
			} else {
				unknowNum++;
			}
		}

		String jsonString = null;
		try {
			jsonString = FileUtils.readFileToString(INPUT_OUTPUT_FILE);
		} catch (IOException e) {
			e.printStackTrace();
		}
		List<GenderColorEntity> beanList = JSON.parseArray(jsonString, GenderColorEntity.class);

		for (GenderColorEntity genderColorEntity : beanList) {
			String name = genderColorEntity.getName();
			if (MALE_NAME.equalsIgnoreCase(name)) {
				maleEntity = genderColorEntity;
				maleEntity.setNumber(maleNum);
			} else if (FEMAL_NAME.equalsIgnoreCase(name)) {
				femaleEntity = genderColorEntity;
				femaleEntity.setNumber(femaleNum);
			} else {
				unknowEntity = genderColorEntity;
				unknowEntity.setNumber(unknowNum);
			}
		}
	}
	
	public void saveEntities2Json() {
		ArrayList<GenderColorEntity> arrayList = new ArrayList<GenderColorEntity>();
		arrayList.add(femaleEntity);
		arrayList.add(maleEntity);
		arrayList.add(unknowEntity);
		
		String ss = JSON.toJSONString(arrayList);
		try {
			FileUtils.write(INPUT_OUTPUT_FILE, ss);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public Color getCurrentColor(GenderColorEntity entity) {
		String defaultColorHexString = entity.getCurrentColorHexString();
		return Color.decode(defaultColorHexString);
	}

	public Color getDefaultColor(GenderColorEntity entity) {

		String defaultColorHexString = entity.getDefaultColorHexString();
		return Color.decode(defaultColorHexString);
	}

	public GenderColorEntity getFemaleEntity() {
		return femaleEntity;
	}

	public GenderColorEntity getMaleEntity() {
		return maleEntity;
	}

	public GenderColorEntity getUnknowEntity() {
		return unknowEntity;
	}

	
	public static void main(String[] args) {
		//用来第一次产生这个配置文件
		GendersColorEntity gendersColorEntity = new GendersColorEntity();
		
		GenderColorEntity entity1 = new GenderColorEntity();
		entity1.setName(gendersColorEntity.MALE_NAME);
		String hexFromColor = Colors.toHexFromColor(Color.green);
		entity1.setCurrentColorHexString(hexFromColor);
		entity1.setDefaultColorHexString(hexFromColor);
		gendersColorEntity.maleEntity = entity1;
		
		entity1 = new GenderColorEntity();
		entity1.setName(gendersColorEntity.FEMAL_NAME);
		hexFromColor = Colors.toHexFromColor(Color.red);
		entity1.setCurrentColorHexString(hexFromColor);
		entity1.setDefaultColorHexString(hexFromColor);
		gendersColorEntity.femaleEntity = entity1;
		
		entity1 = new GenderColorEntity();
		entity1.setName(gendersColorEntity.UNKNOW_NAME);
		hexFromColor = Colors.toHexFromColor(Color.lightGray);
		entity1.setCurrentColorHexString(hexFromColor);
		entity1.setDefaultColorHexString(hexFromColor);
		gendersColorEntity.unknowEntity = entity1;
		
		
		gendersColorEntity.saveEntities2Json();
	}
}
