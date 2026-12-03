package com.vis.json.fields.validation;

/**
 * The kinds of message to the owner of a resume kept in {@code vis_resume_message} (since 2026-11-12), part of its primary
 * key: one message of each kind per chat.
 */
public enum VisResumeMessageTypes {
	/** The support confirmed as invalid the LinkedIn address reported by a recruiter. */
	invalidLinkedinAddress,
	/** A recruiter viewed the resume (not sent yet). */
	newViewInYourResume,
	/** A company of the resume's notAllowedCompany is not valid (not sent yet). */
	invalidNotAllowedCompany,
	/** A job posting of {@code vis_job_posting} found the resume (since 2026-12-03): its whole text and the moment it was posted. */
	newJobPostingForYourResume,
	/** The resume went in an e-mail of resumes to a recruiter (since 2026-12-03): the domain of the recruiter. */
	resumeSentToRecruiter,
	;
}
