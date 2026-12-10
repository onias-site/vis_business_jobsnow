package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityAllowLinkedinViewing;

/**
 * Runs after a LinkedIn address is inserted in {@code vis_allow_linkedin_viewing}: in the group of the current month of
 * each counting with one counter per resume (the views and the job postings of each resume), the address, readable, takes the place of the ids of the resumes that use it, with their counter
 * ({@link VisResumeTotals#putTheAddress}).
 */
public class VisBusinessPutTheLinkedinInTheResumeTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPutTheLinkedinInTheResumeTotals INSTANCE = new VisBusinessPutTheLinkedinInTheResumeTotals();

	private VisBusinessPutTheLinkedinInTheResumeTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the inserted record, with its {@code linkedinAddress}
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityAllowLinkedinViewing.Fields.linkedinAddress);
		VisResumeTotals.putTheAddress(linkedinAddress);
		return json;
	}
}
