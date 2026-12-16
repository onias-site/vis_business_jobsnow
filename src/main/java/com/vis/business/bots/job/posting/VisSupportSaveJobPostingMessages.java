package com.vis.business.bots.job.posting;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code saveJobPosting} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntityJobPosting} (through {@code VisSupportSaveJobPostingBotConfiguration}).
 */
public enum VisSupportSaveJobPostingMessages implements JnSystemMessage {
	/** Asks the operator for the text of the job posting. */
	askTheText,
	/** The text does not have from 100 to 3,400 characters: takes {@code {length}}. */
	invalidText,
	/**
	 * The text has no way to contact who is responsible for the job posting: a WhatsApp, a link of the site where one
	 * applies or an e-mail (since 2026-12-03).
	 */
	withoutContact,
	/** The text was received and goes to be saved, with the search of its resumes; asks for the next one or {@code /sair}. */
	saved,
	/**
	 * Asks for the next job posting or {@code /sair}, after the reply of {@code /salvarRh} to a text that is only an e-mail
	 * (since 2026-12-02); starts with the line breaks that separate it from that reply.
	 */
	askTheNextText,
	/**
	 * The totals of the job postings, told when the operator leaves the command with {@code /sair} (since 2026-12-15):
	 * takes {@code {jobPostings}} and {@code {emailRecipients}}; starts with the line breaks that separate it from the
	 * notice of the command left.
	 */
	totals,
	;
}
