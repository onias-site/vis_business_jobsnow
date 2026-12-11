package com.vis.business.job.posting;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * What the support operator decided about a report of a fake job posting (since 2026-12-10), the {@code result} of
 * {@code vis_job_posting_locked}: each decision locks a different user for the month.
 */
public enum VisJobPostingLockResult implements CcpJsonFieldName {
	/** The report was right: who posted the job posting cannot post another one. */
	accepted,
	/** The report was wrong: who reported cannot report another one. */
	reverted,
	;
}
