package com.vis.business.job.posting;

/**
 * Where a job posting of {@code vis_job_posting} came from (since 2026-12-16), the field {@code source}.
 */
public enum VisJobPostingSource {
	/** The automation of the job postings read by the support team, which sends them straight to the entity. */
	automation,
	/** The command {@code /salvarVaga} of the support bot. */
	bot,
	/** The endpoint {@code POST /resume/{email}/job-postings} called by anyone but the screen of the rankings (curl). */
	endpoint,
	/** The screen of the rankings ("Como influenciar neste ranking?"), through the same endpoint. */
	rankingsScreen,
	/** The job postings saved before the field existed. */
	none,
	;
}
