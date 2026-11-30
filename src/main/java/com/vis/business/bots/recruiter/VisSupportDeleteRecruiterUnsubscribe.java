package com.vis.business.bots.recruiter;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityRecruiterUnsubscribed;

/**
 * Records the e-mail of {@code /deleteRecruiter} as unsubscribed ({@code vis_recruiter_unsubscribed}): run before the
 * deletion of a recruiter and, as the last step of the flow, for an e-mail that is in neither side of the recruiters, so
 * that the will of the operator is kept all the same.
 */
class VisSupportDeleteRecruiterUnsubscribe implements CcpBusiness {

	/** The e-mail, normalized. */
	private final String email;

	/**
	 * Keeps the e-mail.
	 * @param email the e-mail, normalized
	 */
	VisSupportDeleteRecruiterUnsubscribe(String email) {
		this.email = email;
	}

	/**
	 * Records the unsubscription.
	 * @param json the json of the procedure
	 * @return the same json
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation unsubscribed = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiterUnsubscribed.Fields.email, this.email);
		VisEntityRecruiterUnsubscribed.ENTITY.save(unsubscribed);
		return json;
	}
}
