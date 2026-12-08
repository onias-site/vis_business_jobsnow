package com.vis.business.bots.recruiter;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.json.validations.global.engine.CcpJsonValidationError;
import com.ccp.process.CcpProcessStatus;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.messages.JnSystemMessage;
import com.jn.entities.JnEntityEmailSuppressed;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.business.recruiter.VisBusinessPrepareRecruiter;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityRecruiterUnsubscribed;

/**
 * First step of {@code /saveRecruiter <email>} of the support bot (since 2026-11-14): saves the e-mail as a recruiter in
 * {@code vis_recruiter}, with the source {@code support}. The e-mail is normalized as in the other loads (lower case, no
 * spaces around, no accents, {@link VisBusinessPrepareRecruiter}) and must be a valid address: the rules of
 * {@code CcpEmailDecorator.isValid} and the validation of the entity. Both sides of the recruiters are read at once:
 * <ul>
 * <li>an active recruiter: nothing is written yet and the operator is asked whether they want to inactivate them
 * ({@code askInactivation}, since 2026-11-19); the answer goes to {@link VisSupportSaveRecruiterConfirmInactivation};</li>
 * <li>an inactive recruiter ({@code vis_inactive_recruiter}): the operator is asked whether they really want to reactivate
 * them ({@code askReactivation}, since 2026-11-19); the answer goes to {@link VisSupportSaveRecruiterConfirmReactivation};</li>
 * <li>an e-mail suppressed by the e-mail provider ({@code jn_email_suppressed}) or unsubscribed from the e-mail of
 * resumes ({@code vis_recruiter_unsubscribed}), and not active: nothing is written, the operator is told why
 * ({@code emailSuppressed}, {@code emailUnsubscribed}, since 2026-12-08), and an inactive one is not offered the
 * reactivation;</li>
 * <li>neither: a new recruiter, and the step ends with the reply {@code saved}.</li>
 * </ul>
 */
public class VisSupportSaveRecruiter implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveRecruiter INSTANCE = new VisSupportSaveRecruiter();

	private VisSupportSaveRecruiter() {}

	/** Fields of the procedure. */
	enum Fields implements CcpJsonFieldName {
		/** The procedure returns no field. */
		inexistentField,
	}

	/**
	 * Saves the recruiter, or asks to confirm the reactivation.
	 * @param json the session, with {@code email}
	 * @return the session with the reply {@code saved}
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail}, {@code askInactivation} or {@code askReactivation}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation recruiter = prepare(json);
		String email = recruiter.getAsString(VisEntityRecruiter.Fields.email);
		CcpBusiness askInactivation = new VisSupportSaveRecruiterAskInactivation(json, email);
		CcpBusiness askReactivation = new VisSupportSaveRecruiterAskReactivation(json, email);
		CcpJsonRepresentation sessionWithReply = save(this, json, recruiter, askInactivation, askReactivation);
		return sessionWithReply;
	}

	/**
	 * Reads both sides of the recruiters at once and acts on the side where the e-mail is: active or inactive, the given
	 * action; neither, a new recruiter.
	 * @param context the step that runs the procedure
	 * @param session the session of the command
	 * @param recruiter the recruiter, as prepared by {@link #prepare(CcpJsonRepresentation)}
	 * @param whenActive what is done to an active recruiter
	 * @param whenInactive what is done to an inactive recruiter
	 * @return the session with the reply {@code saved}
	 * @throws CcpErrorFlowDisturb with the status of {@code whenActive} or of {@code whenInactive}, or with
	 * {@code emailSuppressed} or {@code emailUnsubscribed} when the e-mail is blocked and not active
	 */
	static CcpJsonRepresentation save(CcpJsonFieldName context, CcpJsonRepresentation session, CcpJsonRepresentation recruiter, CcpBusiness whenActive, CcpBusiness whenInactive) {
		String email = recruiter.getAsString(VisEntityRecruiter.Fields.email);
		CcpEntity twinEntity = VisEntityRecruiter.ENTITY.getTwinEntity();
		CcpBusiness insert = new VisSupportSaveRecruiterInsert(recruiter);
		CcpBusiness refuseTheSuppressed = new VisSupportSaveRecruiterRefuseTheBlockedEmail(session, email, VisSupportSaveRecruiterMessages.emailSuppressed, VisSupportSaveRecruiterStatus.emailSuppressed);
		CcpBusiness refuseTheUnsubscribed = new VisSupportSaveRecruiterRefuseTheBlockedEmail(session, email, VisSupportSaveRecruiterMessages.emailUnsubscribed, VisSupportSaveRecruiterStatus.emailUnsubscribed);
		// the prepared recruiter carries the e-mail already handled by the recruiter's transformers (with originalEmail):
		// the key of the blocking entities, which keep the SHA-1 of the e-mail, is computed from the readable e-mail alone
		CcpJsonRepresentation blockKey = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.email, email);

		// since 2026-12-08 an e-mail suppressed by the e-mail provider or unsubscribed is neither saved nor reactivated
		new CcpGetEntityId(recruiter, blockKey)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(VisEntityRecruiter.ENTITY).executeAction(whenActive).and()
			.ifThisIdIsPresentInEntity(JnEntityEmailSuppressed.ENTITY).executeAction(refuseTheSuppressed).and()
			.ifThisIdIsPresentInEntity(VisEntityRecruiterUnsubscribed.ENTITY).executeAction(refuseTheUnsubscribed).and()
			.ifThisIdIsPresentInEntity(twinEntity).executeAction(whenInactive).and()
			.executeAction(insert)
			.andFinallyReturningTheseFields(Fields.inexistentField)
		.endThisProcedure(context, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(session, VisSupportSaveRecruiterMessages.saved, email);
		return sessionWithReply;
	}

	/**
	 * The record of the recruiter typed in the command, normalized, transformed and validated by the rules of the entity.
	 * @param session the session, with {@code email}
	 * @return the recruiter, with the source {@code support}
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail} when the address is not valid
	 */
	static CcpJsonRepresentation prepare(CcpJsonRepresentation session) {
		CcpJsonRepresentation recruiter = prepare(session, VisSupportSaveRecruiterMessages.invalidEmail, VisSupportSaveRecruiterStatus.invalidEmail);
		return recruiter;
	}

	/**
	 * The record of the recruiter typed in the command, normalized, transformed and validated by the rules of the entity,
	 * with the reply and the status of an invalid address of the command that runs it ({@code /deleteRecruiter} too).
	 * @param session the session, with {@code email}
	 * @param invalidEmailMessage the reply to an address that is not valid
	 * @param invalidEmailStatus the status of an address that is not valid
	 * @return the recruiter, with the source {@code support}
	 * @throws CcpErrorFlowDisturb with {@code invalidEmailStatus} when the address is not valid
	 */
	static CcpJsonRepresentation prepare(CcpJsonRepresentation session, JnSystemMessage invalidEmailMessage, CcpProcessStatus invalidEmailStatus) {
		String typedEmail = session.getAsString(JnJsonCommonsFields.email);
		// the styled letters of the LinkedIn posts (𝗲𝘁𝗮) become plain ones (since 2026-12-08)
		CcpStringDecorator typedEmailDecorator = new CcpStringDecorator(typedEmail);
		CcpTextDecorator typedEmailAsText = typedEmailDecorator.text();
		CcpTextDecorator plainLettersEmail = typedEmailAsText.replaceStyledLettersByPlainOnes();
		String plainEmail = plainLettersEmail.content;
		String trimmedEmail = plainEmail.trim();
		String lowerEmail = trimmedEmail.toLowerCase();
		CcpStringDecorator emailText = new CcpStringDecorator(lowerEmail);
		CcpEmailDecorator emailDecorator = emailText.email();
		CcpEmailDecorator emailWithoutAccents = emailDecorator.stripAccents();
		boolean invalidAddress = false == emailWithoutAccents.isValid();

		if(invalidAddress) {
			CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(session, invalidEmailMessage, trimmedEmail);
			return invalidEmailStatus.throwException(sessionWithReply);
		}

		String supportSource = VisEntityRecruiter.Sources.support.getValue();
		CcpJsonRepresentation recruiterEmail = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiter.Fields.email, trimmedEmail);
		CcpJsonRepresentation recruiterInput = recruiterEmail.put(VisEntityRecruiter.Fields.source, supportSource);
		try {
			CcpJsonRepresentation recruiter = VisBusinessPrepareRecruiter.INSTANCE.execute(recruiterInput);
			return recruiter;
		} catch (CcpJsonValidationError refusedByTheEntity) {
			CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(session, invalidEmailMessage, trimmedEmail);
			return invalidEmailStatus.throwException(sessionWithReply);
		}
	}
}
