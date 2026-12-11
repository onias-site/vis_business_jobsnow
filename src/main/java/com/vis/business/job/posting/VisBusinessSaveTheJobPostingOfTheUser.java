package com.vis.business.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingLocked;
import com.vis.status.VisProcessStatusJobPostingOfTheUser;

/**
 * Saves a job posting posted by the user logged in, on the screen of the rankings ("Como influenciar neste ranking?",
 * since 2026-12-10): almost the engine of {@code /salvarVaga} ({@code VisSupportSaveJobPostingSaveTheText}), the text
 * from 100 to 3,400 characters, the styled letters made plain, saved in {@code vis_job_posting}, whose queue finds the
 * resumes that best answer it. The differences:
 * <ul>
 * <li>the contact must be a link ({@link VisJobPostingContactLink}): a text whose contact is an e-mail or a number is
 * refused with {@code withoutContactLink} (422); a text of another size, with {@code invalidText} (400);</li>
 * <li>a text that is only an e-mail does not run the flow of {@code /salvarRh}: it is just a text of another size;</li>
 * <li>the job posting keeps the SHA-1 of the e-mail of who posted it ({@code posterEmail}), whom a report accepted by
 * the support locks;</li>
 * <li>a user locked for the month in {@code vis_job_posting_locked} (a report against a job posting of theirs accepted)
 * is refused first, with {@code locked} (429), by FSED.</li>
 * </ul>
 */
public class VisBusinessSaveTheJobPostingOfTheUser implements CcpBusiness {

	/** The input of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The user logged in. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		email,
		/** The text of the job posting. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 20000)
		description,
	}

	/** The field returned by the reading procedure, which answers nothing. */
	enum JsonFieldNames implements CcpJsonFieldName {
		/** The procedure returns no field. */
		inexistentField,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessSaveTheJobPostingOfTheUser INSTANCE = new VisBusinessSaveTheJobPostingOfTheUser();

	private VisBusinessSaveTheJobPostingOfTheUser() {}

	/** The fewest characters of the text, as {@code /salvarVaga}. */
	private static final int MIN_LENGTH = 100;

	/** The most characters of the text, as {@code /salvarVaga}. */
	private static final int MAX_LENGTH = 3400;

	/**
	 * Saves the job posting.
	 * @param json the user and the text
	 * @return the same json
	 * @throws CcpErrorFlowDisturb with {@code locked}, {@code invalidText} or {@code withoutContactLink}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String email = json.getAsString(Fields.email);
		String posterEmail = VisJobPostingLocks.hashOf(email);
		CcpJsonRepresentation lockKey = VisJobPostingLocks.getKey(posterEmail, VisJobPostingLockResult.accepted);
		// a user whose job posting was found fake this month cannot post another one
		new CcpGetEntityId(lockKey)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(VisEntityJobPostingLocked.ENTITY).returnStatus(VisProcessStatusJobPostingOfTheUser.locked)
			.andFinallyReturningTheseFields(JsonFieldNames.inexistentField)
		.endThisProcedure(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		String typedValue = json.getAsString(Fields.description);
		CcpStringDecorator typedValueDecorator = new CcpStringDecorator(typedValue);
		CcpTextDecorator typedValueAsText = typedValueDecorator.text();
		CcpTextDecorator plainLettersText = typedValueAsText.replaceStyledLettersByPlainOnes();
		String plainText = plainLettersText.content;
		String description = plainText.trim();
		int length = description.length();
		boolean invalidLength = length < MIN_LENGTH || length > MAX_LENGTH;

		if(invalidLength) {
			return VisProcessStatusJobPostingOfTheUser.invalidText.throwException(json);
		}

		String contactLink = VisJobPostingContactLink.find(description);
		boolean withoutContactLink = contactLink.isEmpty();

		if(withoutContactLink) {
			return VisProcessStatusJobPostingOfTheUser.withoutContactLink.throwException(json);
		}

		long timestamp = System.currentTimeMillis();
		CcpJsonRepresentation jobPosting = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPosting.Fields.description, description)
				.put(VisEntityJobPosting.Fields.timestamp, timestamp)
				.put(VisEntityJobPosting.Fields.posterEmail, posterEmail);
		// the asynchronous writer publishes the record by its key: the postId goes calculated, as /salvarVaga does
		CcpJsonRepresentation jobPostingWithTheId = VisEntityJobPosting.ENTITY.getJsonWithHandledPrimaryKey(jobPosting);
		VisEntityJobPosting.ENTITY.save(jobPostingWithTheId);
		return json;
	}
}
