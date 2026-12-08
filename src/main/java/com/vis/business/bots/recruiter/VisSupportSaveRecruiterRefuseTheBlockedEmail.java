package com.vis.business.bots.recruiter;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.flow.CcpErrorFlowDisturb;

/**
 * Step of the flow of {@code /saveRecruiter} (since 2026-12-08): the e-mail is not an active recruiter and is blocked,
 * suppressed by the e-mail provider ({@code jn_email_suppressed}) or unsubscribed from the e-mail of resumes
 * ({@code vis_recruiter_unsubscribed}), so nothing is written: the recruiter is neither saved nor reactivated, and the
 * operator is told why.
 */
class VisSupportSaveRecruiterRefuseTheBlockedEmail implements CcpBusiness {

	/** The session of the command. */
	private final CcpJsonRepresentation session;

	/** The e-mail, normalized. */
	private final String email;

	/** The reply that tells the block. */
	private final VisSupportSaveRecruiterMessages message;

	/** The status of the block. */
	private final VisSupportSaveRecruiterStatus status;

	/**
	 * Keeps what the step needs.
	 * @param session the session of the command
	 * @param email the e-mail, normalized
	 * @param message the reply that tells the block
	 * @param status the status of the block
	 */
	VisSupportSaveRecruiterRefuseTheBlockedEmail(CcpJsonRepresentation session, String email, VisSupportSaveRecruiterMessages message, VisSupportSaveRecruiterStatus status) {
		this.session = session;
		this.email = email;
		this.message = message;
		this.status = status;
	}

	/**
	 * Refuses the e-mail.
	 * @param json the json of the procedure
	 * @return never returns normally
	 * @throws CcpErrorFlowDisturb with {@code emailSuppressed} or {@code emailUnsubscribed}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(this.session, this.message, this.email);
		return this.status.throwException(sessionWithReply);
	}
}
