package egps.module.ncov.analysis.tracing;

import java.util.ArrayList;
import java.util.List;

/**
 * { "Query", "Target", "Similarity", "Mismatch", "Mutation" }
 *
 */
public class TracingProcedureResuls {
	final List<TracingResultRecord> records;

	public TracingProcedureResuls() {
		this.records = new ArrayList<TracingResultRecord>();
	}

	public List<TracingResultRecord> getRecords() {
		return records;
	}

	@Override
	public String toString() {
		StringBuilder sBuilder = new StringBuilder();
		for (TracingResultRecord resultRecord : records) {
			sBuilder.append(resultRecord.toString()).append("\n");
		}
		return sBuilder.toString();
	}
}
