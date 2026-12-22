package genBrowser2.model.minimalism;

import java.util.logging.Handler;
import java.util.logging.LogRecord;

import javax.swing.JTextArea;

/**
 * 这个类是JAVA自带的日志的一个处理类
 * 
 * @author yudalang
 *
 */
public class TextLogHandler extends Handler {

	private final JTextArea jTextArea;
	private int currentIndex = 1;
	private int totalCount = 0;
	private StringBuilder sBuilder = new StringBuilder();

	public TextLogHandler(JTextArea jTextArea) {
		super();
		this.jTextArea = jTextArea;
	}
	
	public void initializeTotalCount(boolean isImportFromWeb) {
		if (isImportFromWeb) {
			totalCount = 3;
		}else {
			totalCount = 8;
		}
	}

	@Override
	public void publish(LogRecord record) {

		sBuilder.setLength(0);

		sBuilder.append("\t").append(record.getMessage()).append("\t").append(currentIndex).append(" / ")
				.append(totalCount);
		jTextArea.setText(sBuilder.toString());

		currentIndex++;

	}

	@Override
	public void flush() {

	}

	@Override
	public void close() throws SecurityException {

	}

}
