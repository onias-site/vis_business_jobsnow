package com.vis.business.bots.recruiter;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityRecruiter;

/**
 * The single step of {@code /deleteRecruiter <email>} ({@code /excluirRh}) of the support bot (since 2026-11-30): the
 * e-mail, normalized and validated as in {@code /saveRecruiter}, is recorded as unsubscribed
 * ({@code vis_recruiter_unsubscribed}) and deleted from both sides of the recruiters, with no confirmation. Both sides
 * are read at once:
 * <ul>
 * <li>active or inactive: deleted from {@code vis_recruiter} and {@code vis_inactive_recruiter} by {@code deleteAnyWhere},
 * which also purges the history of the versions ({@link VisSupportDeleteRecruiterRemove}); the reply is
 * {@code deleted};</li>
 * <li>neither: only the unsubscription is recorded, and the reply says the e-mail was not a recruiter.</li>
 * </ul>
 * Since 2026-12-09 the command also takes a domain (a text without {@code @}): every recruiter of the domain, active or
 * inactive, is deleted and recorded as unsubscribed ({@link VisSupportDeleteRecruitersOfTheDomain}).
 */
public class VisSupportDeleteRecruiter implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportDeleteRecruiter INSTANCE = new VisSupportDeleteRecruiter();

	private VisSupportDeleteRecruiter() {}

	/** Fields of the procedure. */
	enum Fields implements CcpJsonFieldName {
		/** The procedure returns no field. */
		inexistentField,
		/** What separates the local part of an e-mail from its domain: a text without it is taken as a domain. */
		AT { public String getValue() { return "@"; } },
	}

	/**
	 * Deletes the recruiter and records the unsubscription; a domain goes to {@link VisSupportDeleteRecruitersOfTheDomain}.
	 * @param json the session, with {@code email} (an e-mail or a domain)
	 * @return the session with the reply {@code notRecruiter}, {@code domainDeleted} or {@code domainWithoutRecruiters}
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail} or {@code deleted}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedText = json.getAsString(JnJsonCommonsFields.email);
		String at = Fields.AT.getValue();
		boolean aDomain = false == typedText.contains(at);

		if(aDomain) {
			CcpJsonRepresentation sessionWithReply = VisSupportDeleteRecruitersOfTheDomain.INSTANCE.execute(json);
			return sessionWithReply;
		}

		CcpJsonRepresentation recruiter = VisSupportSaveRecruiter.prepare(json, VisSupportDeleteRecruiterMessages.invalidEmail, VisSupportDeleteRecruiterStatus.invalidEmail);
		String email = recruiter.getAsString(VisEntityRecruiter.Fields.email);
		CcpEntity twinEntity = VisEntityRecruiter.ENTITY.getTwinEntity();
		CcpBusiness remove = new VisSupportDeleteRecruiterRemove(json, email);
		CcpBusiness unsubscribe = new VisSupportDeleteRecruiterUnsubscribe(email);

		new CcpGetEntityId(recruiter)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(VisEntityRecruiter.ENTITY).executeAction(remove).and()
			.ifThisIdIsPresentInEntity(twinEntity).executeAction(remove).and()
			.executeAction(unsubscribe)
			.andFinallyReturningTheseFields(Fields.inexistentField)
		.endThisProcedure(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(json, VisSupportDeleteRecruiterMessages.notRecruiter, email);
		return sessionWithReply;
	}
}
