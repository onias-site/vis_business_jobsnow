package com.vis.json.transformers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualResumeJobPostingWeek;

/**
 * Produces the groups of {@code VisEntityVirtualResumeJobPostingWeek} a job posting is a child of (since 2026-12-01):
 * one per resume found by its search ({@code resumeIds}), all of them in the week of the saving, which is the period of
 * {@code CcpEntityExpurgableOptions.weekly} ({@code YYYYww}, the Brazilian rule of the weeks) split into its year and its
 * number. Both fields are stored, so the stored record gives the same groups again; none when the record has no
 * {@code timestamp} or found no resume.
 */
public class VisJobPostingResumeWeekCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingResumeWeekCombinations INSTANCE = new VisJobPostingResumeWeekCombinations();

	private VisJobPostingResumeWeekCombinations() {}

	/** How many characters the year takes at the start of the period of the week. */
	private static final int YEAR_LENGTH = 4;

	/**
	 * The group of each resume found, in the week of the saving.
	 * @param json the job posting
	 * @return one combination per resume, {@code {"year": <YYYY>, "week": <ww>, "resumeId": <id>}}, or none
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		boolean noTimestamp = false == json.containsAllFields(JnJsonCommonsFields.timestamp);

		if(noTimestamp) {
			return List.of();
		}

		List<String> resumeIds = json.getOrDefault(VisEntityJobPosting.Fields.resumeIds, () -> List.of());
		Long timestamp = json.getAsLongNumber(JnJsonCommonsFields.timestamp);
		String period = CcpEntityExpurgableOptions.weekly.getFormattedDate(timestamp);
		String yearText = period.substring(0, YEAR_LENGTH);
		String weekText = period.substring(YEAR_LENGTH);
		int year = Integer.parseInt(yearText);
		int week = Integer.parseInt(weekText);
		List<CcpJsonRepresentation> combinations = new ArrayList<>();
		for (String resumeId : resumeIds) {
			CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityVirtualResumeJobPostingWeek.Fields.year, year)
					.put(VisEntityVirtualResumeJobPostingWeek.Fields.week, week)
					.put(VisEntityVirtualResumeJobPostingWeek.Fields.resumeId, resumeId);
			combinations.add(combination);
		}
		return combinations;
	}
}
