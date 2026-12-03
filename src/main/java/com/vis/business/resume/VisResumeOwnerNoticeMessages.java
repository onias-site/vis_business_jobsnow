package com.vis.business.resume;

import com.jn.messages.JnSystemMessage;

/**
 * The texts of the messages to the owner of a resume about a job posting that found the resume and about the sending of
 * the resume to a recruiter (since 2026-12-03), seeded in {@code jn_system_message} by {@code VisEntityResumeMessage}.
 */
public enum VisResumeOwnerNoticeMessages implements JnSystemMessage {
	/** A job posting of {@code vis_job_posting} found the resume: {@code {date}} and {@code {description}}. */
	newJobPosting,
	/** The resume went to a recruiter of a company: {@code {recruiterDomain}}. */
	resumeSentToCompany,
	/** The resume went to a freelancer recruiter (an e-mail of a non-professional domain). */
	resumeSentToFreelancer,
	;
}
