package com.vis.business.bots.job.posting;

import com.ccp.process.CcpProcessStatus;

/**
 * Diversions of the {@code saveJobPosting} command, mapped in the {@code stepFlow} of its steps: {@code invalidText} and
 * {@code withoutContact} ask for the text again, with the reply the step left in {@code botReply}.
 */
public enum VisSupportSaveJobPostingStatus implements CcpProcessStatus {
	/** Status 400: the text does not have from 100 to 3,400 characters (5,000 until 2026-12-03). */
	invalidText(400),
	/**
	 * Status 422 (since 2026-12-03): the text has no way to contact who is responsible for the job posting, a WhatsApp, a
	 * link of the site where one applies or an e-mail.
	 */
	withoutContact(422),
	;

	/** The HTTP status code. */
	public final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisSupportSaveJobPostingStatus(int status) {
		this.status = status;
	}

	/**
	 * Returns the HTTP status code.
	 * @return the status code
	 */
	public int asNumber() {
		return this.status;
	}
}
