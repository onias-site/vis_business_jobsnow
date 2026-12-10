package com.vis.business.job.posting;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.resume.VisResumeTotals;
import com.vis.entities.VisEntityJobPosting;

/**
 * Runs after a job posting is inserted in {@code vis_job_posting}: counts it once for each resume its search found
 * ({@code resumeIds}) in the group of the current month of the job postings of each resume ({@code jn_grouper}, parent
 * {@code vis_virtual_resume_job_posting_totals}), under the id of the resume in {@code vis_resume} or, while it is in
 * {@code vis_allow_linkedin_viewing}, under its LinkedIn address ({@link VisResumeTotals#countTheJobPosting}). A refused
 * job posting is not inserted, so it does not count; a job posting saved again is not inserted again.
 */
public class VisBusinessCountTheJobPostingInTheResumeTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessCountTheJobPostingInTheResumeTotals INSTANCE = new VisBusinessCountTheJobPostingInTheResumeTotals();

	private VisBusinessCountTheJobPostingInTheResumeTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the inserted job posting, with its {@code resumeIds} (the SHA-1 of the e-mails of the resumes found)
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<String> hashedEmails = json.getOrDefault(VisEntityJobPosting.Fields.resumeIds, () -> List.of());
		VisResumeTotals.countTheJobPosting(hashedEmails);
		return json;
	}
}
