package com.vis.business.bots.job.posting;

/**
 * Steps of the {@code saveJobPosting} command after the first one (the first step has the name of the command itself),
 * and (since 2026-12-16) their copies in {@code saveJuniorJobPosting}: the steps of the bot are global by name, so each
 * command has its own.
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
	saveJobPostingConfirmRecruiterInactivation,
	/** The text of the job posting of interns and juniors typed by the operator in {@code /salvarVagaJr} (since 2026-12-16). */
	saveJuniorJobPostingText,
	/** The copy of {@link #saveJobPostingConfirmRecruiterReactivation} in {@code /salvarVagaJr} (since 2026-12-16). */
	saveJuniorJobPostingConfirmRecruiterReactivation,
	/** The copy of {@link #saveJobPostingConfirmRecruiterInactivation} in {@code /salvarVagaJr} (since 2026-12-16). */
	saveJuniorJobPostingConfirmRecruiterInactivation,
}
