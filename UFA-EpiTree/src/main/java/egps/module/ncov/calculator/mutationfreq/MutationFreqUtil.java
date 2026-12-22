package egps.module.ncov.calculator.mutationfreq;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MutationFreqUtil {
	
	public static List<LocalDate> splitingDatesWithGivenInterval(int intervalRange, LocalDate startDate,
			LocalDate endDate) {
		
		ArrayList<LocalDate> dateInterval = new ArrayList<>();
		
		LocalDate curr = LocalDate.ofEpochDay(startDate.toEpochDay());
		while (curr.isBefore(endDate)) {
			dateInterval.add(curr);

			// 时间段的划分
			curr = curr.plusDays(intervalRange);
		}
		// 时间段的划分
		dateInterval.add(curr);

		return dateInterval;
	}

}
