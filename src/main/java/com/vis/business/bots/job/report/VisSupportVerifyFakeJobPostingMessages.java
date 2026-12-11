package com.vis.business.bots.job.report;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code verifyFakeJobPostingReport} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntityJobPostingReport} (through {@link VisSupportVerifyFakeJobPostingBotConfiguration}).
 */
public enum VisSupportVerifyFakeJobPostingMessages implements JnSystemMessage {
	/**
	 * Shows the report: {@code {reporterEmail}}, {@code {postId}}, {@code {reason}}, {@code {postedAt}},
	 * {@code {contactLink}}, {@code {description}} and {@code {options}}.
	 */
	ticket,
	/** The options offered to the operator. */
	options,
	/** Answer that is none of the options: {@code {options}}. */
	notUnderstood,
	/** The report was accepted: {@code {postId}}. */
	accepted,
	/** The report was reverted: {@code {reporterEmail}}. */
	reverted,
	/** The report was inconclusive. */
	inconclusive,
	/** The job posting no longer exists: {@code {postId}}. */
	jobPostingNotFound,
	/** The reason {@code expiredJob}. */
	expiredJob,
	/** The reason {@code invalidLink}. */
	invalidLink,
	;
}
