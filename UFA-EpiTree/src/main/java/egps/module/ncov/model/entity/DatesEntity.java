package egps.module.ncov.model.entity;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

import com.alibaba.fastjson.JSON;

import egps.common.util.EGPSColors;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.util.Colors;

public class DatesEntity {

	private static File INPUT_EXPUT_FILE = new File("config/jsonData/dates.json");

	private List<DateEntity> list;
	List<Triple<LocalDate, LocalDate, Color>> operators;

	public List<DateEntity> obatainEntities(SarsCov2ViewerController controller) {
		Pair<LocalDate, LocalDate> pair = controller.getEarliestAndLatestDatesTwoTuple();
		return obatainEntities(pair.getLeft(), pair.getRight());

	}

	/**
	 * 
	 * @param eariestDate : inclusive
	 * @param latestDate  : inclusive
	 * @return
	 */
	public List<DateEntity> obatainEntities(LocalDate eariestDate, LocalDate latestDate) {
		if (list == null) {
			if (INPUT_EXPUT_FILE.exists()) {
				try {
					String string = FileUtils.readFileToString(INPUT_EXPUT_FILE);
					list = JSON.parseArray(string, DateEntity.class);
				} catch (IOException e) {
					e.printStackTrace();
				}
			} else {
				obatainDefaultDateEntities(eariestDate, latestDate);
			}
		}
		return list;
	}

	public List<DateEntity> obatainDefaultDateEntities(LocalDate inclusiveStartDate, LocalDate inclusiveEndDate) {
		if (!inclusiveEndDate.isAfter(inclusiveStartDate)) {
			throw new IllegalArgumentException();
		}

		List<DateEntity> ret = new ArrayList<>();

		final double defaultNumberOfInterval = 8;
		long between = ChronoUnit.DAYS.between(inclusiveStartDate, inclusiveEndDate) + 1;

		double a = between / defaultNumberOfInterval;
		int interval = (int) Math.ceil(a);

		LocalDate tempStartDate = inclusiveStartDate;
		LocalDate tempEndDate = inclusiveStartDate.plusDays(interval);

		int index = 0;
		while (tempStartDate.isBefore(inclusiveEndDate)) {
			DateEntity tempAgeEntity = new DateEntity();

//			String hexFromColor1 = Colors.toHexFromColor(Color.yellow);
//			hexFromColor1 = Colors.toHexFromColor(Color.green);
//			addRecord4InternalUse(calendarStartMonth, list, Color.cyan);
//			addRecord4InternalUse(calendarStartMonth, list, Color.red);
//			addRecord4InternalUse(calendarStartMonth, list, Color.pink);
//			addRecord4InternalUse(calendarStartMonth, list, Color.orange);
//			addRecord4InternalUse(calendarStartMonth, list, Color.magenta);

			String hexFromColor = Colors.toHexFromColor(EGPSColors.getColor(index));
			tempAgeEntity.setCurrentColorHexString(hexFromColor);
			tempAgeEntity.setFromDate(tempStartDate.toEpochDay());
			tempAgeEntity.setToDate(tempEndDate.toEpochDay());

			ret.add(tempAgeEntity);

			tempStartDate = tempStartDate.plusDays(interval);
			tempEndDate = tempEndDate.plusDays(interval);
			index++;
		}

		list = ret;
		if (INPUT_EXPUT_FILE.exists()) {
			boolean delete = INPUT_EXPUT_FILE.delete();
		}

		return ret;
	}

	public void prepare4assignColors() {
		operators = new ArrayList<>();
		int size = list.size();
		for (int i = 0; i < size; i++) {
			DateEntity dateEntity = list.get(i);
			LocalDate fromDate = LocalDate.ofEpochDay(dateEntity.getFromDate());
			LocalDate toDate = LocalDate.ofEpochDay(dateEntity.getToDate());
			Color color = Color.decode(dateEntity.getCurrentColorHexString());
			Triple<LocalDate, LocalDate, Color> triple = Triple.of(fromDate, toDate, color);
			operators.add(triple);
		}
	}
	
	/**
	 * 记住在不断地调用这个方法之前需要先调用一次 prepare4assignColors()方法
	 * @param date
	 * @return
	 */
	public Color invokeTheColorProperty(LocalDate date) {

		int size = list.size();

		for (int i = 0; i < size; i++) {
			Triple<LocalDate, LocalDate, Color> triple = operators.get(i);

			LocalDate fromDate = triple.getLeft();
			LocalDate toDate = triple.getMiddle();
			Color color = triple.getRight();

			if (i == 0) {
				if (!date.isAfter(toDate)) {
					return color;
				}
			} else if (i == size - 1) {
				if (!fromDate.isAfter(date)) {
					return color;
				}
			} else {
				// only date great or equal to fromDate AND date less or equal to toDate
				if (!fromDate.isAfter(date) && !date.isAfter(toDate)) {
					return color;
				}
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

	public static void main(String[] args) {
		DatesEntity datesEntity = new DatesEntity();

		LocalDate now = LocalDate.now();
		LocalDate minusDays = now.minusDays(81);
		List<DateEntity> obatainDefaultDateEntities = datesEntity.obatainDefaultDateEntities(minusDays, now);

		System.out.println("input: " + minusDays.toString() + "\t" + now.toString());

		for (DateEntity dateEntity : obatainDefaultDateEntities) {
			LocalDate from = LocalDate.ofEpochDay(dateEntity.getFromDate());
			LocalDate to = LocalDate.ofEpochDay(dateEntity.getToDate());
			System.out.println(from + "\t" + to);
		}
		System.out.println(obatainDefaultDateEntities);

	}


}
