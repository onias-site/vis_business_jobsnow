package com.vis.business.bots.recruiter;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.vis.entities.VisEntityRecruiter;

/**
 * Step of the flow of {@code /deleteRecruiter}: the e-mail is a recruiter, active or inactive, so it is recorded as
 * unsubscribed ({@code vis_recruiter_unsubscribed}) and deleted from {@code vis_recruiter} and from its twin
 * {@code vis_inactive_recruiter} at once, with the history of the versions ({@code deleteAnyWhere}).
 */
class VisSupportDeleteRecruiterRemove implements CcpBusiness {

	/** The session of the command. */
	private final CcpJsonRepresentation session;

	/** The e-mail, normalized. */
	private final String email;

	/**
	 * Keeps what the step needs.
	 * @param session the session of the command
	 * @param email the e-mail, normalized
	 */
	VisSupportDeleteRecruiterRemove(CcpJsonRepresentation session, String email) {
		this.session = session;
		this.email = email;
	}

	/**
	 * Records the unsubscription, deletes the recruiter from both sides and ends the session telling the operator.
	 * @param json the json of the procedure
	 * @return never returns normally
	 * @throws CcpErrorFlowDisturb with {@code deleted}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpBusiness unsubscribe = new VisSupportDeleteRecruiterUnsubscribe(this.email);
		unsubscribe.execute(json);
		CcpJsonRepresentation recruiterKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiter.Fields.email, this.email);
		VisEntityRecruiter.ENTITY.deleteAnyWhere(recruiterKey);
		CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(this.session, VisSupportDeleteRecruiterMessages.deleted, this.email);
		return VisSupportDeleteRecruiterStatus.deleted.throwException(sessionWithReply);
	}
}
