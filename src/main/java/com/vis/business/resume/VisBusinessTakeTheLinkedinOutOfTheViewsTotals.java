package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityAllowLinkedinViewing;

/**
 * Runs after a LinkedIn address is deleted from {@code vis_allow_linkedin_viewing} (delete and deleteAnyWhere): in the
 * group of the totals of views of the resumes, the ids of the resumes that use the address take its place, with its
 * counter ({@link VisResumeViewsTotals#takeTheAddressOut}).
 */
public class VisBusinessTakeTheLinkedinOutOfTheViewsTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessTakeTheLinkedinOutOfTheViewsTotals INSTANCE = new VisBusinessTakeTheLinkedinOutOfTheViewsTotals();

	private VisBusinessTakeTheLinkedinOutOfTheViewsTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the key of the deleted record, its {@code linkedinAddress}
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityAllowLinkedinViewing.Fields.linkedinAddress);
		VisResumeViewsTotals.takeTheAddressOut(linkedinAddress);
		return json;
	}
}
