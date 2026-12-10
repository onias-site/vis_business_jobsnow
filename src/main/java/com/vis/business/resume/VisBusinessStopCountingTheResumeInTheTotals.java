package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;

/**
 * Runs after a resume is deactivated (it goes to {@code vis_inactive_resume}): its keys go to the inactive part of the groups of totals of views and of job postings, where nothing counts them, until it is reactivated or saved again ({@link VisResumeTotals#stopCounting}).
 */
public class VisBusinessStopCountingTheResumeInTheTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessStopCountingTheResumeInTheTotals INSTANCE = new VisBusinessStopCountingTheResumeInTheTotals();

	private VisBusinessStopCountingTheResumeInTheTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the key of the deactivated resume
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		VisResumeTotals.stopCounting(json);
		return json;
	}
}
