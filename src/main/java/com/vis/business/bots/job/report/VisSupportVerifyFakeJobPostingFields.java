package com.vis.business.bots.job.report;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * Fields of the {@code verifyFakeJobPostingReport} command and of its texts. The first and the third parameters of the
 * command, the id of the job posting and why it was reported, are {@code postId} and {@code type} of
 * {@code VisEntityJobPostingReport}.
 */
public enum VisSupportVerifyFakeJobPostingFields implements CcpJsonFieldName {
	/** The second parameter of the command: the e-mail of who reported, as typed. */
	reporterEmail,
	/** The link of the job posting, on a line of its own so that the operator opens or copies it. */
	contactLink,
	/** Why the job posting was reported, in the language of the session. */
	reason,
	/** When the job posting was posted, {@code dd/MM/yyyy HH:mm}. */
	postedAt,
	/** The text of the job posting. */
	description,
	/** The options offered to the operator. */
	options,
}
