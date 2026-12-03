package com.vis.business.resume;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnLanguage;
import com.vis.entities.VisEntityJobPosting;
import com.vis.json.fields.validation.VisResumeMessageTypes;

/**
 * Tells the owners of the resumes found by a job posting of {@code vis_job_posting} about it (since 2026-12-03), after its
 * insertion: each owner of the {@code resumeIds} (the hashes of their e-mails) with a chat in
 * {@code jn_instant_messenger_user} gets a record in {@code vis_resume_message} ({@code newJobPostingForYourResume}), whose
 * save sends it through the user bot ({@code VisNewJobPostingForYourResume}). The text holds the moment the job posting
 * was posted ({@code timestamp}; now, when absent) and its whole text. A refused job posting is not inserted and tells
 * nothing.
 */
public class VisBusinessTellTheOwnersAboutTheJobPosting implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessTellTheOwnersAboutTheJobPosting INSTANCE = new VisBusinessTellTheOwnersAboutTheJobPosting();

	private VisBusinessTellTheOwnersAboutTheJobPosting() {}

	/** The format of the moment of the job posting. */
	enum Patterns implements CcpJsonFieldName {
		/** Day, month, year, hours, minutes and seconds. */
		dateTime {
			public String getValue() {
				return "dd/MM/yyyy HH:mm:ss";
			}
		},
	}

	/**
	 * Saves the message of the job posting for each owner with a chat.
	 * @param json the job posting inserted
	 * @return the job posting, as it came
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<String> hashedEmails = json.getOrDefault(VisEntityJobPosting.Fields.resumeIds, () -> List.of());
		boolean noResume = hashedEmails.isEmpty();
		if(noResume) {
			return json;
		}
		CcpTimeDecorator now = new CcpTimeDecorator();
		Long currentTime = now.getContent();
		// the millisecond may come from the queue as a double
		Long timestamp = json.containsField(VisEntityJobPosting.Fields.timestamp) ? json.getAsLongNumber(VisEntityJobPosting.Fields.timestamp) : currentTime;
		CcpTimeDecorator postingTime = new CcpTimeDecorator(timestamp);
		String pattern = Patterns.dateTime.getValue();
		String date = postingTime.getFormattedDateTime(pattern);
		String description = json.getAsString(VisEntityJobPosting.Fields.description);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.date, date)
				.put(VisEntityJobPosting.Fields.description, description);
		// in Portuguese while the resumes keep no language
		String message = VisResumeOwnerNoticeMessages.newJobPosting.getMessage(JnLanguage.portuguese, parameters);
		VisResumeOwnerChats.saveTheMessage(this, hashedEmails, VisResumeMessageTypes.newJobPostingForYourResume, message);
		return json;
	}
}
