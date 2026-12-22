package egps.module.ncov.analysis.tracing;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map.Entry;

import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.NeededResource4SARSCov2;

public class TracingProcedureFastaEnCapsulator {

	final TracingProcedureRunner procedure;
	
	public TracingProcedureFastaEnCapsulator(TracingProcedureRunner procedure) {
		super();
		this.procedure = procedure;
	}

	public void setConstrainedLocation(int constrainedFromLocation, int constrainedToLocation) {
		procedure.setConstrainedLocation(constrainedFromLocation, constrainedToLocation);
	}

	public TracingProcedureResuls runTracingProcedure(File file, GraphicsNode root, int number2keep)
			throws IOException {

		boolean hasRefSeqName = false, isAligned = true;
		
		TracingProcedureResuls runTracingProcedure = null;
		LinkedHashMap<String, String> readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(file);
		int alignedLengthIfPossible = 0;
		int index = 0;
		for (Entry<String, String> entry : readFastaDNASequence.entrySet()) {
			if (NeededResource4SARSCov2.REFERENCE_GENOME_ID.equals(entry.getKey())) {
				hasRefSeqName = true;
			}

			if (index == 0) {
				alignedLengthIfPossible = entry.getValue().length();
			} else {
				isAligned = (alignedLengthIfPossible == entry.getValue().length());
			}
			index++;
		}

		if (hasRefSeqName && isAligned) {
			runTracingProcedure = procedure.runTracingProcedureWithoutAlign(readFastaDNASequence, root, number2keep);
			 //System.out.println("Run with has ref seqname and is aligned!");
		} else {
			runTracingProcedure = procedure.runTracingProcedureIncludeAlign(file, root, number2keep);
			// System.out.println("Run with aligned!");
		}
		

		// long endTime = System.currentTimeMillis(); // 获取结束时间
		// System.out.println("程序运行时间：" + (endTime - startTime) + "ms"); // 输出程序运行

		return runTracingProcedure;

	}
}
