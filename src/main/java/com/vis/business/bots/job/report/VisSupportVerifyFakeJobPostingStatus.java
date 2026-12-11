package com.vis.business.bots.job.report;

import com.ccp.process.CcpProcessStatus;

/**
 * Diversions of the steps of the {@code verifyFakeJobPostingReport} command, mapped in the {@code stepFlow} of each step:
 * the job posting no longer exists ({@code jobPostingNotFound}), the answer was not understood ({@code invalidAnswer},
 * the same step asks again), and the three decisions, which end the session and close the report.
 */
public enum VisSupportVerifyFakeJobPostingStatus implements CcpProcessStatus {
	/** Status 404: the job posting no longer exists. */
	jobPostingNotFound(404),
	/** Status 400: the answer was not understood. */
	invalidAnswer(400),
	/** Status 200: the report was accepted. */
	accepted(200),
	/** Status 202: the report was reverted. */
	reverted(202),
	/** Status 203: the report was inconclusive. */
	inconclusive(203),
	;

	/** The HTTP status code. */
	public final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisSupportVerifyFakeJobPostingStatus(int status) {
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
