package com.vis.business.bots.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.entities.JnEntityVirtualRecordsTotal;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingEmailRecipient;

/**
 * The business that the default command {@code /sair} runs when the operator leaves {@code /saveJobPosting} (since
 * 2026-12-15): how many records {@code vis_job_posting} and {@code vis_job_posting_email_recipient} have now, each read by
 * id from its group of totals in {@code jn_grouper} ({@code @CcpEntityGrouperChildTotal}), put in the session as the
 * reply ({@link VisSupportSaveJobPostingMessages#totals}), which the engine of the bot sends after the notice of the
 * command left.
 */
public class VisSupportSaveJobPostingTotals implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveJobPostingTotals INSTANCE = new VisSupportSaveJobPostingTotals();

	private VisSupportSaveJobPostingTotals() {}

	/**
	 * Puts the totals in the session.
	 * @param json the session of the command left, with its language
	 * @return the session with the reply
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpEntityMetaData jobPostingDetails = VisEntityJobPosting.ENTITY.getEntityMetaData();
		CcpEntityMetaData emailRecipientDetails = VisEntityJobPostingEmailRecipient.ENTITY.getEntityMetaData();
		long jobPostings = JnEntityVirtualRecordsTotal.getTotal(false, jobPostingDetails.entityName);
		long emailRecipients = JnEntityVirtualRecordsTotal.getTotal(false, emailRecipientDetails.entityName);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(VisSupportSaveJobPostingConversation.Fields.jobPostings, jobPostings)
				.put(VisSupportSaveJobPostingConversation.Fields.emailRecipients, emailRecipients);
		CcpJsonRepresentation sessionWithReply = VisSupportSaveJobPostingConversation.reply(json, VisSupportSaveJobPostingMessages.totals, parameters);
		return sessionWithReply;
	}
}
