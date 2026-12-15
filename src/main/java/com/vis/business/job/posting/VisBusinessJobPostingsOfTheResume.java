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
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.process.CcpProcessStatusDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.utils.JnGroupers;
import com.vis.business.skill.VisSkillDictionary;
import com.vis.business.telegram.VisSkillWordsInMemory;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingReport;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityVirtualResumeJobPostingWeek;
import com.vis.entities.VisEntityVirtualSkillJobPostingWeek;
import com.vis.json.fields.validation.VisJsonFieldsSkills;
import com.vis.json.transformers.VisJobPostingResumeWeekCombinations;
import com.vis.json.transformers.VisResumeSkillsFromResumeChildField;

/**
 * The job postings of {@code /saveJobPosting} of the current week whose search found the resume of the candidate logged
 * in (screen "Meus dados → Minhas vagas", tab {@code posts}, since 2026-12-01): the children of the group of
 * {@link VisEntityVirtualResumeJobPostingWeek} of the resume in the week, read by id (OQL), each one with its text, the
 * millisecond of its saving and its id, the newest first. The week is the one of now, by the Brazilian rule of the weeks
 * ({@link VisJobPostingResumeWeekCombinations}). A candidate without a resume gets 404, one with the resume inactive 301.
 * <p>
 * Since 2026-12-02 the tab also shows the job postings of the week that would have found the resume had it existed
 * when they were saved (a resume registered or changed after them): the groups of
 * {@link VisEntityVirtualSkillJobPostingWeek} of each skill of the resume and of its parents in the week, read by id in
 * one round trip, give the candidates; the job postings themselves (which last the week), read by id, give the text and
 * the required skills ({@code requiredSkills}); a job posting goes on when the resume has each required skill or one below
 * it in the hierarchy of the dictionary, the rule of the search of resumes ({@code getSkillAndItsDescendants}). A
 * resume with BACKEND does not see a job posting that requires PHP; one with PHP sees one that requires BACKEND.
 */
public class VisBusinessJobPostingsOfTheResume implements CcpBusiness {

	/** The input of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The candidate logged in. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		email,
	}

	/** The output of the business. */
	public static enum ResponseFields implements CcpJsonFieldName {
		/**
		 * The job postings of the week, each one with {@code description}, {@code timestamp}, {@code id} and, since
		 * 2026-12-10, {@code postId} and {@code contactLink} (empty when the contact is not a link).
		 */
		jobPostings,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessJobPostingsOfTheResume INSTANCE = new VisBusinessJobPostingsOfTheResume();

	private VisBusinessJobPostingsOfTheResume() {}

	/**
	 * The validation of the input (the one of the endpoint, which calls this business directly since 2026-12-14).
	 * @return the fields of the input
	 */
	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Lists the job postings of the week of the resume.
	 * @param json the candidate
	 * @return the year and the number of the week and its job postings, the newest first
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String email = json.getAsString(Fields.email);
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, email);
		CcpEntity inactiveResume = VisEntityResume.ENTITY.getTwinEntity();
		// an inactive resume answers 301, a missing one 404
		CcpJsonRepresentation resultingData = new CcpGetEntityId(resumeKey)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(inactiveResume).returnStatus(CcpProcessStatusDefault.REDIRECT).and()
			.ifThisIdIsNotPresentInEntity(VisEntityResume.ENTITY).returnStatus(CcpProcessStatusDefault.NOT_FOUND).and()
			.loadThisIdFromEntity(VisEntityResume.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation storedRecords = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation resume = storedRecords.getInnerJson(VisEntityResume.ENTITY);
		// the id of the resume in the groups is the hash of its e-mail, as the search of the job posting gives it
		CcpJsonRepresentation handledResumeKey = VisEntityResume.ENTITY.getJsonWithHandledPrimaryKey(resumeKey);
		String resumeId = handledResumeKey.getAsString(VisEntityResume.Fields.email);
		CcpTimeDecorator now = new CcpTimeDecorator();
		Long timestamp = now.getContent();
		List<String> resumeIds = List.of(resumeId);
		CcpJsonRepresentation jobPostingNow = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.timestamp, timestamp)
				.put(VisEntityJobPosting.Fields.resumeIds, resumeIds);
		List<CcpJsonRepresentation> groupsOfNow = VisJobPostingResumeWeekCombinations.INSTANCE.apply(jobPostingNow);
		CcpJsonRepresentation groupOfTheWeek = groupsOfNow.get(0);
		Integer year = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.year);
		Integer week = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.week);
		Map<String, CcpJsonRepresentation> jobPostingsById = getJobPostingsFoundBySearch(groupOfTheWeek);
		Set<String> alreadyFound = jobPostingsById.keySet();
		Set<String> skillsAndParents = getSkillsAndParents(resume);
		Set<String> skillsOfTheResume = getSkillsOfTheResume(resume);
		List<CcpJsonRepresentation> jobPostingsOfTheSkills = getJobPostingsOfTheSkills(skillsAndParents, skillsOfTheResume, year, week, alreadyFound);
		for (CcpJsonRepresentation jobPostingOfTheSkills : jobPostingsOfTheSkills) {
			String id = jobPostingOfTheSkills.getAsString(JnJsonCommonsFields.id);
			jobPostingsById.put(id, jobPostingOfTheSkills);
		}
		Collection<CcpJsonRepresentation> allJobPostings = jobPostingsById.values();
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>(allJobPostings);
		Comparator<CcpJsonRepresentation> bySaving = Comparator.comparing(jobPosting -> jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp));
		Comparator<CcpJsonRepresentation> newestFirst = bySaving.reversed();
		jobPostings.sort(newestFirst);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityVirtualResumeJobPostingWeek.Fields.year, year)
				.put(VisEntityVirtualResumeJobPostingWeek.Fields.week, week)
				.put(ResponseFields.jobPostings, jobPostings);
		return response;
	}

	/**
	 * The children of the group of the resume in the week, read by id: the job postings whose search found the resume when
	 * they were saved, each one with its text, the millisecond of the saving (stored as a double, answered as a long) and
	 * its id.
	 * @param groupOfTheWeek the year, the week and the id of the resume
	 * @return the job postings, by id
	 */
	static Map<String, CcpJsonRepresentation> getJobPostingsFoundBySearch(CcpJsonRepresentation groupOfTheWeek) {
		String parentId = VisEntityVirtualResumeJobPostingWeek.ENTITY.calculateId(groupOfTheWeek);
		String parentName = VisEntityVirtualResumeJobPostingWeek.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		List<String> children = JnGroupers.getChildren(false, parentName, childName, parentId);
		Map<String, CcpJsonRepresentation> jobPostingsById = new LinkedHashMap<>();
		for (String childText : children) {
			CcpJsonRepresentation child = new CcpJsonRepresentation(childText);
			Long saving = child.getAsLongNumber(JnJsonCommonsFields.timestamp);
			CcpJsonRepresentation jobPostingOfTheChild = child.put(JnJsonCommonsFields.timestamp, saving);
			CcpJsonRepresentation jobPosting = withTheReportFields(jobPostingOfTheChild);
			String id = jobPosting.getAsString(JnJsonCommonsFields.id);
			jobPostingsById.put(id, jobPosting);
		}
		return jobPostingsById;
	}

	/**
	 * The job postings of the week in the groups of the skills of the resume and of their parents whose required skills the
	 * resume has, apart from the ones already found: the groups read by id in one round trip, then the job postings by id.
	 * @param skillsAndParents the skills of the resume and their parents, in upper case: the groups to read
	 * @param skillsOfTheResume the skills the search of resumes compares, in upper case
	 * @param year the year of the week
	 * @param week the number of the week
	 * @param alreadyFound the ids of the job postings already in the answer
	 * @return the job postings, each one with {@code description}, {@code timestamp} and {@code id}
	 */
	static List<CcpJsonRepresentation> getJobPostingsOfTheSkills(Set<String> skillsAndParents, Set<String> skillsOfTheResume, Integer year, Integer week, Set<String> alreadyFound) {
		List<String> parentIds = new ArrayList<>();
		for (String skill : skillsAndParents) {
			CcpJsonRepresentation groupOfTheSkill = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.year, year)
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.week, week)
					.put(VisEntityVirtualSkillJobPostingWeek.Fields.skill, skill);
			String parentId = VisEntityVirtualSkillJobPostingWeek.ENTITY.calculateId(groupOfTheSkill);
			parentIds.add(parentId);
		}
		String parentName = VisEntityVirtualSkillJobPostingWeek.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		Map<String, List<String>> childrenByParentId = JnGroupers.getChildrenOfGroups(parentName, childName, parentIds);
		Set<String> candidateIds = new LinkedHashSet<>();
		Collection<List<String>> childrenOfTheGroups = childrenByParentId.values();
		for (List<String> children : childrenOfTheGroups) {
			for (String childText : children) {
				CcpJsonRepresentation child = new CcpJsonRepresentation(childText);
				String id = child.getAsString(JnJsonCommonsFields.id);
				candidateIds.add(id);
			}
		}
		candidateIds.removeAll(alreadyFound);
		CcpJsonRepresentation jobPostingsById = VisEntityJobPosting.ENTITY.getEntityMetaData().getMultipleByRecordIds(candidateIds);
		VisSkillWordsInMemory words = VisSkillDictionary.getWords();
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>();
		for (String candidateId : candidateIds) {
			CcpFieldName idKey = new CcpFieldName(candidateId);
			CcpJsonRepresentation stored = jobPostingsById.getInnerJson(idKey);
			boolean notTheRequiredSkills = false == hasTheRequiredSkills(stored, skillsOfTheResume, words);

			if(notTheRequiredSkills) {
				continue;
			}

			String description = stored.getAsString(VisEntityJobPosting.Fields.description);
			Long saving = stored.getAsLongNumber(JnJsonCommonsFields.timestamp);
			CcpJsonRepresentation jobPostingOfTheSkills = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityJobPosting.Fields.description, description)
					.put(JnJsonCommonsFields.timestamp, saving)
					.put(JnJsonCommonsFields.id, candidateId);
			CcpJsonRepresentation jobPosting = withTheReportFields(jobPostingOfTheSkills);
			jobPostings.add(jobPosting);
		}
		return jobPostings;
	}

	/**
	 * The job posting with what its report needs (since 2026-12-10): its {@code postId}, calculated from its text as the
	 * entity does, and the link of its contact ({@code contactLink}), empty when the contact is not a link (then it cannot
	 * be reported).
	 * @param jobPosting the job posting, with its text
	 * @return the job posting with {@code postId} and {@code contactLink}
	 */
	private static CcpJsonRepresentation withTheReportFields(CcpJsonRepresentation jobPosting) {
		String description = jobPosting.getAsString(VisEntityJobPosting.Fields.description);
		CcpJsonRepresentation text = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPosting.Fields.description, description);
		CcpJsonRepresentation textWithTheId = VisEntityJobPosting.ENTITY.getJsonWithHandledPrimaryKey(text);
		String postId = textWithTheId.getAsString(VisEntityJobPosting.Fields.postId);
		String contactLink = VisJobPostingContactLink.find(description);
		CcpJsonRepresentation jobPostingWithTheReportFields = jobPosting
				.put(VisEntityJobPosting.Fields.postId, postId)
				.put(VisEntityJobPostingReport.Fields.contactLink, contactLink);
		return jobPostingWithTheReportFields;
	}

	/**
	 * Every skill of the resume and its parents, in upper case: the groups of the skills of the job postings that may
	 * require something the resume has.
	 * @param resume the resume, as stored
	 * @return the skills and their parents
	 */
	static Set<String> getSkillsAndParents(CcpJsonRepresentation resume) {
		List<CcpJsonRepresentation> skillItems = resume.getAsJsonList(VisEntityResume.Fields.skill);
		Set<String> skillsAndParents = new LinkedHashSet<>();
		for (CcpJsonRepresentation skillItem : skillItems) {
			String skill = skillItem.getAsString(VisJsonFieldsSkills.skill);
			String upperCaseSkill = skill.toUpperCase();
			skillsAndParents.add(upperCaseSkill);
			List<String> parents = skillItem.getAsStringList(VisJsonFieldsSkills.parent);
			for (String parent : parents) {
				String upperCaseParent = parent.toUpperCase();
				skillsAndParents.add(upperCaseParent);
			}
		}
		return skillsAndParents;
	}

	/**
	 * The skills the search of resumes compares, in upper case: the ones of the resume itself
	 * ({@link VisResumeSkillsFromResumeChildField}, the list of the children of the groups the search reads).
	 * @param resume the resume, as stored
	 * @return the skills of the resume
	 */
	static Set<String> getSkillsOfTheResume(CcpJsonRepresentation resume) {
		CcpJsonRepresentation childField = VisResumeSkillsFromResumeChildField.INSTANCE.apply(resume);
		List<String> skills = childField.getAsStringList(VisEntityResume.Fields.skill);
		Set<String> skillsOfTheResume = new LinkedHashSet<>();
		for (String skill : skills) {
			String upperCaseSkill = skill.toUpperCase();
			skillsOfTheResume.add(upperCaseSkill);
		}
		return skillsOfTheResume;
	}

	/**
	 * Whether the resume has each skill the job posting required: the skill or one below it in the hierarchy, as the
	 * search of resumes takes it. A job posting not found (expired) or without required skills (saved before 2026-12-02)
	 * does not go on.
	 * @param jobPosting the job posting, as stored, or empty
	 * @param skillsOfTheResume the skills of the resume, in upper case
	 * @param words the dictionary
	 * @return {@code true} when the resume has every required skill
	 */
	private static boolean hasTheRequiredSkills(CcpJsonRepresentation jobPosting, Set<String> skillsOfTheResume, VisSkillWordsInMemory words) {
		List<String> requiredSkills = jobPosting.getOrDefault(VisEntityJobPosting.Fields.requiredSkills, () -> List.of());
		boolean noRequiredSkill = requiredSkills.isEmpty();

		if(noRequiredSkill) {
			return false;
		}

		for (String requiredSkill : requiredSkills) {
			Set<String> alternatives = words.getSkillAndItsDescendants(requiredSkill);
			Set<String> alternativesOfTheResume = new LinkedHashSet<>(alternatives);
			alternativesOfTheResume.retainAll(skillsOfTheResume);
			boolean notInTheResume = alternativesOfTheResume.isEmpty();

			if(notInTheResume) {
				return false;
			}
		}
		return true;
	}
}
