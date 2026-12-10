package com.vis.status;

import com.ccp.process.CcpProcessStatus;

/**
 * Defines the process statuses of the LinkedIn address of a resume, with their corresponding HTTP codes.
 */
public enum VisProcessStatusResumeLinkedin implements CcpProcessStatus{
	/**
	 * Status 409: the LinkedIn address of the resume being saved is already used by the resume of another e-mail; a
	 * LinkedIn address belongs to a single resume (since 2026-12-10).
	 */
	linkedinAlreadyUsed(409),
	;

	/** The HTTP status code. */
	final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisProcessStatusResumeLinkedin(int status) {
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
