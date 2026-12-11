package com.vis.messages;

import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.business.messages.JnMessageTemplate;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.vis.business.bots.job.report.VisSupportVerifyFakeJobPostingFields;

/**
 * The ticket of a job posting reported by a user as fake (since 2026-12-10), sent to the support operator as the command
 * {@code /verifyFakeJobPostingReport <postId> <reporterEmail> <type>} by the insert of {@code vis_job_posting_report},
 * with the priority {@value #PRIORITY}. The same user reporting the same job posting again does not open a second
 * ticket: the report is only inserted once.
 */
public class VisNotifySupportAboutFakeJobPostingTicket implements JnMessageTemplate{
	/** The single instance: the class keeps no state. */
	public final static VisNotifySupportAboutFakeJobPostingTicket INSTANCE = new VisNotifySupportAboutFakeJobPostingTicket();

	/** The priority of the ticket in {@code /pendingTickets}. */
	public static final int PRIORITY = 2;

	private VisNotifySupportAboutFakeJobPostingTicket() {}

	/**
	 * Puts the e-mail of who reported as typed (the stored one is the hash) and the priority of the ticket.
	 * @param json the report as saved: the id of the job posting, the e-mail of who reported and why
	 * @return the values of the command
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String reporterEmail = json.getAsString(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail);
		CcpJsonRepresentation jsonWithReporterEmail = json.put(VisSupportVerifyFakeJobPostingFields.reporterEmail, reporterEmail);
		CcpJsonRepresentation jsonWithPriority = jsonWithReporterEmail.put(JnJsonInstantMessengerFields.priority, PRIORITY);
		return jsonWithPriority;
	}
}
