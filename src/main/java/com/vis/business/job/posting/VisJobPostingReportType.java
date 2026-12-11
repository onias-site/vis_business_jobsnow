package com.vis.business.job.posting;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * Why a user reported a job posting as fake (since 2026-12-10), the {@code type} of {@code vis_job_posting_report} and of
 * {@code vis_job_posting_locked}.
 */
public enum VisJobPostingReportType implements CcpJsonFieldName {
	/** The job posting was posted more than 24 hours after it was opened. */
	expiredJob,
	/** The link of the job posting does not open a real job posting. */
	invalidLink,
	;
}
