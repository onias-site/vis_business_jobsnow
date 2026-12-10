package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;

/**
 * Runs after a resume is saved and after it is reactivated (it leaves {@code vis_inactive_resume}): its keys come back from the inactive part of the groups of totals of views and of job postings, with their counters, and count again ({@link VisResumeTotals#countAgain}).
 */
public class VisBusinessCountTheResumeAgainInTheTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessCountTheResumeAgainInTheTotals INSTANCE = new VisBusinessCountTheResumeAgainInTheTotals();

	private VisBusinessCountTheResumeAgainInTheTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the saved resume, or the key of the reactivated one
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		VisResumeTotals.countAgain(json);
		return json;
	}
}
