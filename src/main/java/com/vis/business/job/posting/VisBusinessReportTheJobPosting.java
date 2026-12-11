package com.vis.business.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingLocked;
import com.vis.entities.VisEntityJobPostingReport;
import com.vis.status.VisProcessStatusJobPostingOfTheUser;

/**
 * Reports a job posting as fake, from the tab of the job postings of the resume ("denunciar vaga", since 2026-12-10):
 * saves the report in {@code vis_job_posting_report}, whose insert opens the ticket
 * {@code /verifyFakeJobPostingReport} to the support operator. In one read (FSED): a user locked for the month in
 * {@code vis_job_posting_locked} (a report of theirs reverted) is refused with {@code locked} (429), and a job posting
 * that no longer exists with {@code jobPostingNotFound} (404). Only a job posting whose contact is a link may be reported
 * ({@link VisJobPostingContactLink}); one whose contact is not answers {@code withoutContactLink} (422). The same user
 * reporting the same job posting again changes nothing.
 */
public class VisBusinessReportTheJobPosting implements CcpBusiness {

	/** The input of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The user logged in. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		email,
		/** The {@code postId} of the job posting. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		postId,
		/** Why the job posting is reported. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingReportType.class)
		type,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessReportTheJobPosting INSTANCE = new VisBusinessReportTheJobPosting();

	private VisBusinessReportTheJobPosting() {}

	/**
	 * Reports the job posting.
	 * @param json the user, the job posting and why
	 * @return the same json
	 * @throws CcpErrorFlowDisturb with {@code locked}, {@code jobPostingNotFound} or {@code withoutContactLink}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String email = json.getAsString(Fields.email);
		String postId = json.getAsString(Fields.postId);
		String type = json.getAsString(Fields.type);
		String reporterEmail = VisJobPostingLocks.hashOf(email);
		// one key for both entities: the lock reads the hash and the decision, the job posting its postId
		CcpJsonRepresentation lockKey = VisJobPostingLocks.getKey(reporterEmail, VisJobPostingLockResult.reverted);
		CcpJsonRepresentation keys = lockKey.put(VisEntityJobPosting.Fields.postId, postId);
		CcpJsonRepresentation resultingData = new CcpGetEntityId(keys)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(VisEntityJobPostingLocked.ENTITY).returnStatus(VisProcessStatusJobPostingOfTheUser.locked).and()
			.ifThisIdIsNotPresentInEntity(VisEntityJobPosting.ENTITY).returnStatus(VisProcessStatusJobPostingOfTheUser.jobPostingNotFound).and()
			.loadThisIdFromEntity(VisEntityJobPosting.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation storedRecords = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation jobPosting = storedRecords.getInnerJson(VisEntityJobPosting.ENTITY);
		String description = jobPosting.getAsString(VisEntityJobPosting.Fields.description);
		String contactLink = VisJobPostingContactLink.find(description);
		boolean withoutContactLink = contactLink.isEmpty();

		if(withoutContactLink) {
			return VisProcessStatusJobPostingOfTheUser.withoutContactLink.throwException(json);
		}

		CcpJsonRepresentation report = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPostingReport.Fields.email, email)
				.put(VisEntityJobPostingReport.Fields.postId, postId)
				.put(VisEntityJobPostingReport.Fields.type, type)
				.put(VisEntityJobPostingReport.Fields.contactLink, contactLink);
		VisEntityJobPostingReport.ENTITY.save(report);
		return json;
	}
}
