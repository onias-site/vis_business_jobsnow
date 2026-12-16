package com.vis.status;

import com.ccp.process.CcpProcessStatus;

/**
 * The process statuses of the job postings that the users post and report on the screen of the rankings and on the tab
 * of the job postings of the resume (since 2026-12-10), with their HTTP codes.
 */
public enum VisProcessStatusJobPostingOfTheUser implements CcpProcessStatus{
	/**
	 * Status 429: the user is in {@code vis_job_posting_locked} for the month: a report against a job posting they posted
	 * was accepted (they cannot post) or a report they made was reverted (they cannot report).
	 */
	locked(429),
	/** Status 400: the text does not have from 100 to 3,400 characters. */
	invalidText(400),
	/** Status 422: the contact of the text is not a link, the only contact accepted from a user. */
	withoutContactLink(422),
	/**
	 * Status 422: the text has no way to contact who is responsible for the job posting (a WhatsApp, a link of the site
	 * where one applies or an e-mail), refused by the endpoint of the engine of {@code /salvarVaga} (since 2026-12-15).
	 */
	withoutContact(422),
	/** Status 404: the job posting reported no longer exists. */
	jobPostingNotFound(404),
	/**
	 * Status 401 (since 2026-12-16): the API key of the endpoint of the job postings is unknown, expired or of another
	 * e-mail ({@code vis_job_posting_api_key}).
	 */
	invalidApiKey(401),
	;

	/** The HTTP status code. */
	final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisProcessStatusJobPostingOfTheUser(int status) {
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
