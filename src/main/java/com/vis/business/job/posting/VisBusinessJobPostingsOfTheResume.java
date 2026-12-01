package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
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
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityVirtualResumeJobPostingWeek;
import com.vis.json.transformers.VisJobPostingResumeWeekCombinations;

/**
 * The job postings of {@code /saveJobPosting} of the current week whose search found the resume of the candidate logged
 * in (screen "Meus dados → Minhas vagas", tab {@code posts}, since 2026-12-01): the children of the group of
 * {@link VisEntityVirtualResumeJobPostingWeek} of the resume in the week, read by id (OQL), each one with its text, the
 * millisecond of its saving and its id, the newest first. The week is the one of now, by the Brazilian rule of the weeks
 * ({@link VisJobPostingResumeWeekCombinations}). A candidate without a resume gets 404, one with the resume inactive 301.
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
		/** The job postings of the week, each one with {@code description}, {@code timestamp} and {@code id}. */
		jobPostings,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessJobPostingsOfTheResume INSTANCE = new VisBusinessJobPostingsOfTheResume();

	private VisBusinessJobPostingsOfTheResume() {}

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
		new CcpGetEntityId(resumeKey)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(inactiveResume).returnStatus(CcpProcessStatusDefault.REDIRECT).and()
			.ifThisIdIsNotPresentInEntity(VisEntityResume.ENTITY).returnStatus(CcpProcessStatusDefault.NOT_FOUND).and()
			.loadThisIdFromEntity(VisEntityResume.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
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
		List<CcpJsonRepresentation> jobPostings = getJobPostings(groupOfTheWeek);
		Integer year = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.year);
		Integer week = groupOfTheWeek.getAsIntegerNumber(VisEntityVirtualResumeJobPostingWeek.Fields.week);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityVirtualResumeJobPostingWeek.Fields.year, year)
				.put(VisEntityVirtualResumeJobPostingWeek.Fields.week, week)
				.put(ResponseFields.jobPostings, jobPostings);
		return response;
	}

	/**
	 * The children of the group of the resume in the week, read by id: the text, the millisecond of the saving (stored as
	 * a double, answered as a long) and the id of each job posting, the newest first.
	 * @param groupOfTheWeek the year, the week and the id of the resume
	 * @return the job postings
	 */
	private static List<CcpJsonRepresentation> getJobPostings(CcpJsonRepresentation groupOfTheWeek) {
		String parentId = VisEntityVirtualResumeJobPostingWeek.ENTITY.calculateId(groupOfTheWeek);
		String parentName = VisEntityVirtualResumeJobPostingWeek.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		List<String> children = JnGroupers.getChildren(false, parentName, childName, parentId);
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>();
		for (String childText : children) {
			CcpJsonRepresentation child = new CcpJsonRepresentation(childText);
			Long saving = child.getAsLongNumber(JnJsonCommonsFields.timestamp);
			CcpJsonRepresentation jobPosting = child.put(JnJsonCommonsFields.timestamp, saving);
			jobPostings.add(jobPosting);
		}
		Comparator<CcpJsonRepresentation> bySaving = Comparator.comparing(jobPosting -> jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp));
		Comparator<CcpJsonRepresentation> newestFirst = bySaving.reversed();
		jobPostings.sort(newestFirst);
		return jobPostings;
	}
}
