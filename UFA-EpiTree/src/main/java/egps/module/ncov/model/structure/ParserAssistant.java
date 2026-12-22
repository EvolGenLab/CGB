package egps.module.ncov.model.structure;

public class ParserAssistant {
	
	/**
	 * @param s
	 * @return 0 : If input string is null; length is 0 and equals "-"!
	 */
	public double getDouble(String s) {
		if (s == null || s.length() == 0 || "-".equalsIgnoreCase(s)) {
			return -1;
		}

		return Double.parseDouble(s);
	}

	public int getInteger(String s) {
		if (s == null || s.length() == 0 || "-".equalsIgnoreCase(s)) {
			return -1;
		}
		return Integer.parseInt(s);
	}

	public String doubleTransInteger(double num) {
		if (num % 1.0 == 0) {
			return String.valueOf((long) num);
		}
		return String.valueOf(num);
	}

}
