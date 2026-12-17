package com.vis.business.job.posting;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.ccp.json.validations.global.annotations.CcpJsonGlobalValidations;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.business.telegram.VisTelegramContact;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingLocked;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.fields.validation.VisJsonValidatorHomeOfficeAlone;
import com.vis.json.transformers.VisSeniorityType;
import com.vis.status.VisProcessStatusJobPostingOfTheUser;

/**
 * The engine of {@code /salvarVaga} of the support bot ({@code VisSupportSaveJobPostingSaveTheText}) as an endpoint that
 * requires the session of the user (since 2026-12-15), {@code POST /resume/{email}/job-postings}, called by the screen of
 * the rankings and by {@code curl} (since 2026-12-16 the only endpoint that saves a job posting: until then the screen had
 * its own, which took only a link as the contact): the text, its
 * styled letters made plain and without the spaces around it, from 100 to 3,400 characters, with a way to contact who is
 * responsible for it (a WhatsApp, a link of the site where one applies or an e-mail,
 * {@link VisTelegramContact#findEmailLinkOrWhatsApp}), is saved in {@code vis_job_posting}, whose queue finds the resumes
 * that best answer it, e-mails its recruiters and publishes it in the groups. The same text, or one with the same skills
 * and contact, sent again updates the job posting ({@code VisBusinessSaveTheDescriptionOfTheJobPosting}).
 * <p>
 * Besides the engine of the bot:
 * <ul>
 * <li>the seniorities of the job posting ({@code seniority}, a query parameter that takes a list, each one of
 * {@link VisSeniorityType}): they choose the groups it is published in; absent (the screen of the rankings never sends
 * them), the job posting is for pleno, senior and especialista (since 2026-12-16, the default of the entity);</li>
 * <li>the regions of the job posting ({@code ddd}, a query parameter that takes a list, since 2026-12-17): 10, alone, when
 * it is home office, which puts it among the job postings of {@link VisBusinessJobPostingsOfTheDdd}; absent, the empty
 * list;</li>
 * <li>where the job posting came from ({@code source}, a query parameter, {@link VisJobPostingSource}): the screen of the
 * rankings sends {@code rankingsScreen}; absent, {@code endpoint};</li>
 * <li>the job posting keeps the SHA-1 of the e-mail of the session ({@code posterEmail}), and a user locked for the month
 * in {@code vis_job_posting_locked} (a report against a job posting of theirs accepted) is refused first, with
 * {@code locked} (429), by FSED;</li>
 * <li>a text of another size is refused with {@code invalidText} (400), a text without contact with
 * {@code withoutContact} (422); a text that is only an e-mail is just a text of another size;</li>
 * <li>a job posting of the screen of the rankings ({@code rankingsScreen}) must have a link to apply
 * ({@link VisJobPostingContactLink}), besides any other contact, or it is refused with {@code withoutContactLink} (422):
 * a report of a fake job posting is checked by the support through that link, which an e-mail or a WhatsApp alone does
 * not give (the user's choice, 2026-12-16).</li>
 * </ul>
 * Output: the {@code postId} of the job posting.
 */
public class VisBusinessSaveTheJobPostingThroughTheApi implements CcpBusiness {

	/** The input of the business: the home office (ddd 10) is chosen alone. */
	@CcpJsonGlobalValidations(customJsonValidators = {VisJsonValidatorHomeOfficeAlone.class})
	public static enum Fields implements CcpJsonFieldName {
		/** The user logged in. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		email,
		/** The text of the job posting. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 20000)
		description,
		/** The seniorities of the job posting, absent when it is for every seniority. */
		@CcpJsonFieldValidatorArray(minSize = 1, maxSize = 6)
		@CcpJsonFieldTypeString(allowedValuesEnum = VisSeniorityType.class)
		seniority,
		/** The regions of the job posting, 10 for the home office; absent or empty, not informed. */
		@CcpJsonFieldValidatorArray(minSize = 0, maxSize = 67)
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,
		/** Where the job posting came from, {@code endpoint} when absent. */
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingSource.class)
		source,
	}

	/** The field returned by the reading procedure, which answers nothing. */
	enum JsonFieldNames implements CcpJsonFieldName {
		/** The procedure returns no field. */
		inexistentField,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessSaveTheJobPostingThroughTheApi INSTANCE = new VisBusinessSaveTheJobPostingThroughTheApi();

	private VisBusinessSaveTheJobPostingThroughTheApi() {}

	/** The fewest characters of the text, as {@code /salvarVaga}. */
	private static final int MIN_LENGTH = 100;

	/** The most characters of the text, as {@code /salvarVaga}. */
	private static final int MAX_LENGTH = 3400;

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Saves the job posting.
	 * @param json the user, the text and, when given, the seniorities and the ddds
	 * @return the {@code postId} of the job posting
	 * @throws CcpErrorFlowDisturb with {@code locked}, {@code invalidText} or {@code withoutContact}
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

		String contact = VisTelegramContact.findEmailLinkOrWhatsApp(description);
		boolean withoutContact = contact.isEmpty();

		if(withoutContact) {
			return VisProcessStatusJobPostingOfTheUser.withoutContact.throwException(json);
		}

		String source = json.getOrDefault(Fields.source, () -> VisJobPostingSource.endpoint.name());
		String sourceOfTheScreen = VisJobPostingSource.rankingsScreen.name();
		boolean fromTheScreen = sourceOfTheScreen.equals(source);
		String contactLink = VisJobPostingContactLink.find(description);
		boolean withoutContactLink = fromTheScreen && contactLink.isEmpty();

		if(withoutContactLink) {
			return VisProcessStatusJobPostingOfTheUser.withoutContactLink.throwException(json);
		}

		long timestamp = System.currentTimeMillis();
		CcpJsonRepresentation jobPosting = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPosting.Fields.description, description)
				.put(VisEntityJobPosting.Fields.timestamp, timestamp)
				.put(VisEntityJobPosting.Fields.posterEmail, posterEmail)
				.put(VisEntityJobPosting.Fields.source, source);
		CcpJsonRepresentation jobPostingWithTheSeniorities = putTheSeniorities(json, jobPosting);
		List<Object> ddds = json.getAsObjectList(Fields.ddd);
		CcpJsonRepresentation jobPostingWithTheDdds = jobPostingWithTheSeniorities.put(VisEntityJobPosting.Fields.ddd, ddds);
		// the asynchronous writer publishes the record by its key: the postId goes calculated, as /salvarVaga does
		CcpJsonRepresentation jobPostingWithTheId = VisEntityJobPosting.ENTITY.getJsonWithHandledPrimaryKey(jobPostingWithTheDdds);
		VisEntityJobPosting.ENTITY.save(jobPostingWithTheId);
		CcpJsonRepresentation postId = jobPostingWithTheId.getJsonPiece(VisEntityJobPosting.Fields.postId);
		return postId;
	}

	/**
	 * Puts in the job posting the seniorities given, when there are some.
	 * @param json the input
	 * @param jobPosting the job posting
	 * @return the job posting, with the seniorities when given
	 */
	private static CcpJsonRepresentation putTheSeniorities(CcpJsonRepresentation json, CcpJsonRepresentation jobPosting) {
		List<String> seniorities = json.getAsStringList(Fields.seniority);
		boolean forEverySeniority = seniorities.isEmpty();

		if(forEverySeniority) {
			return jobPosting;
		}

		CcpJsonRepresentation jobPostingWithTheSeniorities = jobPosting.put(VisEntityJobPosting.Fields.seniority, seniorities);
		return jobPostingWithTheSeniorities;
	}
}
