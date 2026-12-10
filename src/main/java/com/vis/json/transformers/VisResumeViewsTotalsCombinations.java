package com.vis.json.transformers;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityVirtualResumeViewsTotals;

/**
 * Produces the group of {@code VisEntityVirtualResumeViewsTotals} every view of a resume is counted in: always the same
 * combination, the single group of the totals of views of the resumes.
 */
public class VisResumeViewsTotalsCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisResumeViewsTotalsCombinations INSTANCE = new VisResumeViewsTotalsCombinations();

	private VisResumeViewsTotalsCombinations() {}

	/**
	 * The combination of the group, whatever the view.
	 * @param json the view
	 * @return the combination
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation combination = VisEntityVirtualResumeViewsTotals.getCombination();
		return Arrays.asList(combination);
	}
}
