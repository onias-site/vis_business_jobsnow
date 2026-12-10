package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityAllowLinkedinViewing;

/**
 * Runs after a LinkedIn address is deleted from {@code vis_allow_linkedin_viewing} (delete and deleteAnyWhere): in every
 * group of the current month of each counting with one counter per resume (the views and the job postings of each resume), the ids of the resumes that use the address take its place, with its
 * counter ({@link VisResumeTotals#takeTheAddressOut}).
 */
public class VisBusinessTakeTheLinkedinOutOfTheResumeTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessTakeTheLinkedinOutOfTheResumeTotals INSTANCE = new VisBusinessTakeTheLinkedinOutOfTheResumeTotals();

	private VisBusinessTakeTheLinkedinOutOfTheResumeTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the key of the deleted record, its {@code linkedinAddress}
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityAllowLinkedinViewing.Fields.linkedinAddress);
		VisResumeTotals.takeTheAddressOut(linkedinAddress);
		return json;
	}
}
