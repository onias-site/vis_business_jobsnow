package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;

/**
 * Runs before a resume is deleted everywhere, while it can still be read: its keys leave both parts of the groups of totals of views and of job postings ({@link VisResumeTotals#stopCountingForever}).
 */
public class VisBusinessTakeTheResumeOutOfTheTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessTakeTheResumeOutOfTheTotals INSTANCE = new VisBusinessTakeTheResumeOutOfTheTotals();

	private VisBusinessTakeTheResumeOutOfTheTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the key of the resume being deleted
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		VisResumeTotals.stopCountingForever(json);
		return json;
	}
}
