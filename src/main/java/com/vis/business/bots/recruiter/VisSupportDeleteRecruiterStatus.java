package com.vis.business.bots.recruiter;

import com.ccp.process.CcpProcessStatus;

/**
 * Diversions of the {@code deleteRecruiter} command, mapped in the {@code stepFlow} of its step: both end the session,
 * with the reply the step left in {@code botReply}.
 */
public enum VisSupportDeleteRecruiterStatus implements CcpProcessStatus {
	/** Status 400: the e-mail is not a valid address, nothing is written. */
	invalidEmail(400),
	/** Status 200: the recruiter was deleted from both sides and recorded as unsubscribed. */
	deleted(200),
	;

	/** The HTTP status code. */
	public final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisSupportDeleteRecruiterStatus(int status) {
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
