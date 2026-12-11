package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityVirtualResumeJobPostingWeek;
import com.vis.json.fields.validation.VisJsonFieldsSkills;
import com.vis.json.fields.validation.VisResumeSkillTypes;
import com.vis.json.transformers.VisJobPostingResumeWeekCombinations;

/**
 * The job postings of {@code /saveJobPosting} saved in the last 7 days that the tab {@code posts} of "Meus dados →
 * Minhas vagas" shows to the owner of a resume (since 2026-12-11, for the monthly e-mail of the job postings to the
 * candidates): the same two sources of {@link VisBusinessJobPostingsOfTheResume}, the group of the resume in the week
 * ({@code vis_virtual_resume_job_posting_week}) and the groups of its skills in the week
 * ({@code vis_virtual_skill_job_posting_week}) with the rule of the required skills, read for each week the 7 days touch
 * (the current one and, unless the 7 days fit in it, the one before) and kept only when saved inside the 7 days.
 * <p>
 * The resume may also be one that does not exist in {@code vis_resume}: the one of a candidate of the legacy index,
 * built from the old registration ({@code VisBusinessBuildLegacyCandidateTable.toResume}); its group of the week does not
 * exist and only its skills count. A skill item without {@code type} (the ones found in the text of the legacy resume) is
 * taken as declared by the resume.
 * <p>
 * The job postings of the week before whose record the weekly purge has already deleted are found only through the group
 * of the resume (whose children keep the text): their required skills are gone.
 */
public class VisBusinessJobPostingsOfTheLastDays implements CcpBusiness {

	/** The input and the output of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The id of the resume in the groups: the hash of the e-mail of its owner, as {@code vis_resume} stores it. */
		resumeId,
		/** The resume, as {@code vis_resume} stores it, with its {@code skill} list. */
		resume,
		/** The moment the 7 days end, in milliseconds. */
		timestamp,
		/** The job postings found, the newest first, each one with {@code description}, {@code timestamp} and {@code id}. */
		jobPostings,
	}

	/** How many days back the job postings are taken. */
	public static final int DAYS = 7;

	/** The milliseconds of a day. */
	private static final long DAY_IN_MILLISECONDS = 24L * 60 * 60 * 1000;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessJobPostingsOfTheLastDays INSTANCE = new VisBusinessJobPostingsOfTheLastDays();

	private VisBusinessJobPostingsOfTheLastDays() {}

	/**
	 * Lists the job postings of the last 7 days of the resume.
	 * @param json the {@code resumeId}, the {@code resume} and the {@code timestamp} of the end of the 7 days
	 * @return the input with {@code jobPostings}, the newest first
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String resumeId = json.getAsString(Fields.resumeId);
		CcpJsonRepresentation resume = json.getInnerJson(Fields.resume);
		Long end = json.getAsLongNumber(Fields.timestamp);
		long start = end - DAYS * DAY_IN_MILLISECONDS;
		CcpJsonRepresentation resumeWithTypes = withTheSkillTypes(resume);
		Set<String> skillsAndParents = VisBusinessJobPostingsOfTheResume.getSkillsAndParents(resumeWithTypes);
		Set<String> skillsOfTheResume = VisBusinessJobPostingsOfTheResume.getSkillsOfTheResume(resumeWithTypes);
		List<CcpJsonRepresentation> weeks = getWeeks(resumeId, start, end);
		Map<String, CcpJsonRepresentation> jobPostingsById = new LinkedHashMap<>();
		for (CcpJsonRepresentation groupOfTheWeek : weeks) {
			Map<String, CcpJsonRepresentation> foundBySearch = VisBusinessJobPostingsOfTheResume.getJobPostingsFoundBySearch(groupOfTheWeek);
			jobPostingsById.putAll(foundBySearch);
		}
		for (CcpJsonRepresentation groupOfTheWeek : weeks) {
			Integer year = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.year);
			Integer week = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.week);
			Set<String> alreadyFound = new LinkedHashSet<>(jobPostingsById.keySet());
			List<CcpJsonRepresentation> ofTheSkills = VisBusinessJobPostingsOfTheResume.getJobPostingsOfTheSkills(skillsAndParents, skillsOfTheResume, year, week, alreadyFound);
			for (CcpJsonRepresentation jobPosting : ofTheSkills) {
				String id = jobPosting.getAsString(JnJsonCommonsFields.id);
				jobPostingsById.put(id, jobPosting);
			}
		}
		Collection<CcpJsonRepresentation> allJobPostings = jobPostingsById.values();
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>();
		for (CcpJsonRepresentation jobPosting : allJobPostings) {
			Long saving = jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp);
			boolean outsideTheDays = saving < start || saving > end;

			if(outsideTheDays) {
				continue;
			}

			jobPostings.add(jobPosting);
		}
		Comparator<CcpJsonRepresentation> bySaving = Comparator.comparing(jobPosting -> jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp));
		Comparator<CcpJsonRepresentation> newestFirst = bySaving.reversed();
		jobPostings.sort(newestFirst);
		CcpJsonRepresentation response = json.put(Fields.jobPostings, jobPostings);
		return response;
	}

	/**
	 * The groups of the resume in each week the 7 days touch, without repetition, by the rule of the weeks of the groups.
	 * @param resumeId the id of the resume
	 * @param start the first millisecond of the 7 days
	 * @param end the last millisecond of the 7 days
	 * @return the year, the week and the id of the resume of each week
	 */
	private static List<CcpJsonRepresentation> getWeeks(String resumeId, long start, long end) {
		List<String> resumeIds = List.of(resumeId);
		long[] moments = {start, end};
		Map<String, CcpJsonRepresentation> weeks = new LinkedHashMap<>();
		for (long moment : moments) {
			CcpJsonRepresentation jobPostingAtTheMoment = CcpOtherConstants.EMPTY_JSON
					.put(JnJsonCommonsFields.timestamp, moment)
					.put(VisEntityJobPosting.Fields.resumeIds, resumeIds);
			List<CcpJsonRepresentation> groups = VisJobPostingResumeWeekCombinations.INSTANCE.apply(jobPostingAtTheMoment);
			CcpJsonRepresentation group = groups.get(0);
			String groupKey = group.asUgglyJson();
			weeks.put(groupKey, group);
		}
		Collection<CcpJsonRepresentation> distinctWeeks = weeks.values();
		List<CcpJsonRepresentation> result = new ArrayList<>(distinctWeeks);
		return result;
	}

	/**
	 * The resume whose skill items without {@code type} (found in the text of a legacy resume) are taken as declared by
	 * the resume, the ones the search of resumes compares.
	 * @param resume the resume
	 * @return the resume with a type in every skill item
	 */
	private static CcpJsonRepresentation withTheSkillTypes(CcpJsonRepresentation resume) {
		boolean noSkills = false == resume.containsAllFields(VisEntityResume.Fields.skill);

		if(noSkills) {
			return resume;
		}

		List<CcpJsonRepresentation> skillItems = resume.getAsJsonList(VisEntityResume.Fields.skill);
		String declaredByTheResume = VisResumeSkillTypes.skillsFromResume.name();
		List<CcpJsonRepresentation> typedItems = new ArrayList<>();
		for (CcpJsonRepresentation skillItem : skillItems) {
			boolean typed = skillItem.containsAllFields(VisJsonFieldsSkills.type);
			CcpJsonRepresentation typedItem = typed ? skillItem : skillItem.put(VisJsonFieldsSkills.type, declaredByTheResume);
			typedItems.add(typedItem);
		}
		CcpJsonRepresentation resumeWithTypes = resume.put(VisEntityResume.Fields.skill, typedItems);
		return resumeWithTypes;
	}

}
