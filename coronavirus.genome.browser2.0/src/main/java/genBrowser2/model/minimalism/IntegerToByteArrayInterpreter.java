package genBrowser2.model.minimalism;

public class IntegerToByteArrayInterpreter {

	private IntegerToByteArrayInterpreter() {

	}

	// 255
	private static final int ONE_BYTE = (1 << 8);
	// 65535
	private static final int TWO_BYTE = (1 << 16);
	//
	private static final int THREE_BYTE = (1 << 24);
	// 16777215
	// 注意这个时候应该是要用long数据类型了
	private final long FOUR_BYTE = (1L << 32) - 1;

	public static byte[] integer2byteArray(int input) {
		byte[] ret = null;
		if (input < 0) {
			throw new IllegalArgumentException("Sorry, here we only support the positive integer.");
		}

		/**
		 * 我们使用的是无符号的转换，所以直接就转换了
		 */
		if (input < ONE_BYTE) {
			ret = new byte[1];
			ret[0] = (byte) (input);
		} else if (input < TWO_BYTE) {
			ret = new byte[2];
			ret[0] = (byte) (input >> 8);
			ret[1] = (byte) (input);

		} else if (input < THREE_BYTE) {
			ret = new byte[3];
			ret[0] = (byte) (input >> 16);
			ret[1] = (byte) (input >> 8);
			ret[2] = (byte) (input);

		} else {
			ret = new byte[4];
			long tempValue = input;
			ret[0] = (byte) (tempValue >> 24);
			ret[1] = (byte) (tempValue >> 16);
			ret[2] = (byte) (tempValue >> 8);
			ret[3] = (byte) (tempValue);
		}

		return ret;
	}

	public static int byteArray2integer(byte[] input, int startInclusive, int endExclusive) {
		int length = endExclusive - startInclusive;

		if (input == null || length == 0) {
			throw new IllegalArgumentException();
		}

		if (length == 1) {
			return Byte.toUnsignedInt(input[startInclusive]);
		} else if (length == 2) {
			byte a = input[startInclusive];
			byte b = input[startInclusive + 1];
			return (a & 0xff) << 8 | (b & 0xff);
		} else if (length == 3) {
			byte a = input[startInclusive];
			byte b = input[startInclusive + 1];
			byte c = input[startInclusive + 2];

			return (a & 0xff) << 16 | (b & 0xff) << 8 | (c & 0xff);
		} else {
			byte a = input[startInclusive];
			byte b = input[startInclusive + 1];
			byte c = input[startInclusive + 2];
			byte d = input[startInclusive + 3];

			return (a & 0xff) << 24 | (b & 0xff) << 16 | (c & 0xff) << 8 | (d & 0xff);
		}

	}

//  如果想要测试用法以及正确性，那么就直接就恢复注释
//	public static void main(String[] args) {
//		IntegerToByteArrayInterpreter instance = new IntegerToByteArrayInterpreter();
//
//		{
//			int exp = 0;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("1: " + (act == exp));
//		}
//		{
//			int exp = 1;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("2: " + (act == exp));
//		}
//		{
//			int exp = 127;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("3: " + (act == exp));
//		}
//		{
//			int exp = 128;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("4: " + (act == exp));
//		}
//		{
//			int exp = 255;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("5: " + (act == exp));
//		}
//		{
//			int exp = 256;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("6: " + (act == exp));
//		}
//		{
//			int exp = 2000;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("7: " + (act == exp));
//		}
//		{
//			int exp = 65535;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("8: " + (act == exp));
//		}
//		{
//			int exp = 65536;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("9: " + (act == exp));
//		}
//		{
//			int exp = Integer.MAX_VALUE;
//			byte[] integer2byteArray = instance.integer2byteArray(exp);
//			int act = instance.byteArray2integer(integer2byteArray, 0, integer2byteArray.length);
//			System.out.println("10: " + (act == exp));
//		}
//
//	}

}
