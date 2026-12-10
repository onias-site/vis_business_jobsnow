package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityAllowLinkedinViewing;

/**
 * Runs after a LinkedIn address is inserted in {@code vis_allow_linkedin_viewing}: in the group of the totals of views of
 * the resumes, the address, readable, takes the place of the ids of the resumes that use it, with their counter
 * ({@link VisResumeViewsTotals#putTheAddress}).
 */
public class VisBusinessPutTheLinkedinInTheViewsTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPutTheLinkedinInTheViewsTotals INSTANCE = new VisBusinessPutTheLinkedinInTheViewsTotals();

	private VisBusinessPutTheLinkedinInTheViewsTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the inserted record, with its {@code linkedinAddress}
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityAllowLinkedinViewing.Fields.linkedinAddress);
		VisResumeViewsTotals.putTheAddress(linkedinAddress);
		return json;
	}
}
