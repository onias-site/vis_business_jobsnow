package com.vis.business.job.posting;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.vis.business.resume.VisResumeTotals;
import com.vis.entities.VisEntityJobPosting;

/**
 * Runs after a job posting is deleted from {@code vis_job_posting} (since 2026-12-10: a report of a fake job posting
 * accepted by the support operator): takes it out of the group of the job postings of the month of its saving of each
 * resume it found ({@link VisResumeTotals#uncountTheJobPosting}), the counts that
 * {@link VisBusinessCountTheJobPostingInTheResumeTotals} put there.
 */
public class VisBusinessUncountTheJobPostingInTheResumeTotals implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessUncountTheJobPostingInTheResumeTotals INSTANCE = new VisBusinessUncountTheJobPostingInTheResumeTotals();

	private VisBusinessUncountTheJobPostingInTheResumeTotals() {}

	/**
	 * Runs the business described in the class documentation.
	 * @param json the deleted job posting, as stored: its {@code resumeIds} and the millisecond of its saving
	 * @return the same JSON
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<String> hashedEmails = json.getOrDefault(VisEntityJobPosting.Fields.resumeIds, () -> List.of());
		Long timestamp = json.getAsLongNumber(VisEntityJobPosting.Fields.timestamp);
		String monthYear = CcpEntityExpurgableOptions.monthly.getFormattedDate(timestamp);
		VisResumeTotals.uncountTheJobPosting(hashedEmails, monthYear);
		return json;
	}
}
