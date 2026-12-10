package com.vis.json.transformers;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityVirtualResumeViewsTotals;

/**
 * Produces the group of {@code VisEntityVirtualResumeViewsTotals} a view of a resume is counted in: the group of the
 * month of the view (the month of its {@code date}, the current one when it has none), so a recruiter who views the
 * resume again in another month counts again there, as in {@code VisResumeViewsOfTheMonthCombinations}.
 */
public class VisResumeViewsTotalsCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisResumeViewsTotalsCombinations INSTANCE = new VisResumeViewsTotalsCombinations();

	private VisResumeViewsTotalsCombinations() {}

	/**
	 * The combination of the group of the month of the view.
	 * @param json the view
	 * @return the combination
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		String monthYear = VisResumeViewsOfTheMonthCombinations.getMonthYear(json);
		CcpJsonRepresentation combination = VisEntityVirtualResumeViewsTotals.getCombination(monthYear);
		return Arrays.asList(combination);
	}
}
