package com.vis.business.bots.job.posting;

/**
 * Steps of the {@code saveJobPosting} command after the first one (the first step has the name of the command itself).
 */
public enum VisSupportSaveJobPostingSteps {
	/** The text of the job posting typed by the operator. */
	saveJobPostingText,
	/**
	 * The answer of the operator to the confirmation of the reactivation of {@code /salvarRh}, borrowed by a text that is
	 * only the e-mail of an inactive recruiter (since 2026-12-02); then back to the text of the next job posting.
	 */
	saveJobPostingConfirmRecruiterReactivation,
	/**
	 * The answer of the operator to the confirmation of the inactivation of {@code /salvarRh}, borrowed by a text that is
	 * only the e-mail of an active recruiter (since 2026-12-02); then back to the text of the next job posting.
	 */
	saveJobPostingConfirmRecruiterInactivation
}
