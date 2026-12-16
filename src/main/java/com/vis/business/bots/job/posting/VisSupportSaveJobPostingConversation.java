package com.vis.business.bots.job.posting;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnLanguage;

/** The replies of the {@code saveJobPosting} command to the operator, in the language of the session. */
final class VisSupportSaveJobPostingConversation {

	/** Utility class; not instantiable. */
	private VisSupportSaveJobPostingConversation() {}

	/** Parameters of the texts. */
	enum Fields implements CcpJsonFieldName {
		/** How many characters the text typed has. */
		length,
		/**
		 * The question of the next job posting ({@link VisSupportSaveJobPostingMessages#askTheNextText}), kept in the session
		 * while the command borrows the steps of {@code /salvarRh} (since 2026-12-02): the messages of those steps add it
		 * to their reply when the conversation about the recruiter ends.
		 */
		nextJobPostingQuestion,
		/** How many records {@code vis_job_posting} has now (since 2026-12-15). */
		jobPostings,
		/** How many records {@code vis_job_posting_email_recipient} has now (since 2026-12-15). */
		emailRecipients,
	}

	/**
	 * Puts in the session the text of the item, in the language of the session (Portuguese by default), filled with the
	 * parameters, as the reply to the operator.
	 * @param session the session
	 * @param message the text
	 * @param parameters the values of the text
	 * @return the session with the reply
	 */
	static CcpJsonRepresentation reply(CcpJsonRepresentation session, VisSupportSaveJobPostingMessages message, CcpJsonRepresentation parameters) {
		String text = getText(session, message, parameters);
		CcpJsonRepresentation sessionWithReply = session.put(JnJsonInstantMessengerFields.botReply, text);
		return sessionWithReply;
	}

	/**
	 * The text of the item, in the language of the session (Portuguese by default), filled with the parameters.
	 * @param session the session
	 * @param message the text
	 * @param parameters the values of the text
	 * @return the text
	 */
	static String getText(CcpJsonRepresentation session, VisSupportSaveJobPostingMessages message, CcpJsonRepresentation parameters) {
		String languageName = session.getAsString(JnJsonCommonsFields.language);
		boolean noLanguage = languageName.isEmpty();
		JnLanguage language = noLanguage ? JnLanguage.portuguese : JnLanguage.valueOf(languageName);
		String text = message.getMessage(language, parameters);
		return text;
	}
}
