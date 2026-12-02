package com.vis.json.transformers;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualSkillJobPostingWeek;

/**
 * Produces the groups of {@code VisEntityVirtualSkillJobPostingWeek} a job posting is a child of (since 2026-12-02): one
 * per skill of its text ({@code skills}: each one found and its parents; in upper case and once each, as the parents of
 * the dictionary come in either case), all of them in the week of the saving, which is
 * the period of {@code CcpEntityExpurgableOptions.weekly} ({@code YYYYww}, the Brazilian rule of the weeks) split into
 * its year and its number. Both fields are stored, so the stored record gives the same groups again; none when the
 * record has no {@code timestamp} or no skill.
 */
public class VisJobPostingSkillWeekCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingSkillWeekCombinations INSTANCE = new VisJobPostingSkillWeekCombinations();

	private VisJobPostingSkillWeekCombinations() {}

	/** How many characters the year takes at the start of the period of the week. */
	private static final int YEAR_LENGTH = 4;

	/**
	 * The group of each skill of the text, in the week of the saving.
	 * @param json the job posting
	 * @return one combination per skill, {@code {"year": <YYYY>, "week": <ww>, "skill": <skill>}}, or none
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		boolean noTimestamp = false == json.containsAllFields(JnJsonCommonsFields.timestamp);

		if(noTimestamp) {
			return List.of();
		}

		List<String> skills = json.getOrDefault(VisEntityJobPosting.Fields.skills, () -> List.of());
		Long timestamp = json.getAsLongNumber(JnJsonCommonsFields.timestamp);
		String period = CcpEntityExpurgableOptions.weekly.getFormattedDate(timestamp);
		String yearText = period.substring(0, YEAR_LENGTH);
		String weekText = period.substring(YEAR_LENGTH);
		int year = Integer.parseInt(yearText);
		int week = Integer.parseInt(weekText);
		Set<String> upperCaseSkills = new LinkedHashSet<>();
		for (String skill : skills) {
			String upperCaseSkill = skill.toUpperCase();
			upperCaseSkills.add(upperCaseSkill);
		}
		List<CcpJsonRepresentation> combinations = new ArrayList<>();
		for (String skill : upperCaseSkills) {
			CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.year, year)
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.week, week)
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.skill, skill);
			combinations.add(combination);
		}
		return combinations;
	}
}
