package com.vis.business.bots.job.report;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.flow.CcpErrorFlowDisturb;

/**
 * First step of the {@code verifyFakeJobPostingReport} command
 * ({@code /verifyFakeJobPostingReport <postId> <reporterEmail> <type>}): shows the operator the report, the moment the job
 * posting was posted, its text and its link on a line of its own (a Telegram bot cannot write in the clipboard of the
 * operator: the link alone on its line opens with a touch and copies with a long touch), and asks for the decision. A
 * job posting that no longer exists (its week passed, or another report deleted it) closes the report and ends the
 * session with {@code jobPostingNotFound}.
 */
public class VisSupportVerifyFakeJobPostingShow implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportVerifyFakeJobPostingShow INSTANCE = new VisSupportVerifyFakeJobPostingShow();

	private VisSupportVerifyFakeJobPostingShow() {}

	/**
	 * Shows the report.
	 * @param json the session, with the parameters of the command
	 * @return the session with the reply
	 * @throws CcpErrorFlowDisturb with {@code jobPostingNotFound}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation jobPosting = VisSupportVerifyFakeJobPostingConversation.getJobPosting(json, this);
		boolean jobPostingNotFound = jobPosting.isEmpty();

		if(jobPostingNotFound) {
			VisSupportVerifyFakeJobPostingConversation.closeTheReport(json);
			CcpJsonRepresentation jsonWithReply = VisSupportVerifyFakeJobPostingConversation.reply(json, VisSupportVerifyFakeJobPostingMessages.jobPostingNotFound);
			return VisSupportVerifyFakeJobPostingStatus.jobPostingNotFound.throwException(jsonWithReply);
		}

		CcpJsonRepresentation jsonWithReply = VisSupportVerifyFakeJobPostingConversation.replyWithTheOptions(json, VisSupportVerifyFakeJobPostingMessages.ticket, jobPosting);
		return jsonWithReply;
	}
}
