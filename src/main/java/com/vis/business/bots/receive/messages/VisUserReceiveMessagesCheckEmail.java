package com.vis.business.bots.receive.messages;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.jn.entities.JnEntityForeignEntity;
import com.jn.entities.JnEntityInstantMessengerUser;
import com.jn.entities.JnForeignEntityNames;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityResume;

/**
 * Second step of {@code /receiveMessages} in the user bot (since 2026-12-03; until then the e-mail was a parameter of the
 * command): the e-mail typed by the user. An invalid one is asked again ({@code invalidEmail}), and one already
 * registered with this chat in {@code jn_instant_messenger_user} ends the command ({@code alreadyRegistered}). The others
 * go through one read of the three entities (FSED), whose diversions the flow of the step answers with its texts:
 * <ul>
 * <li>no password in {@code js_login_password} ({@code passwordNotFound}, 401): the user registers first;</li>
 * <li>the resume in {@code vis_inactive_resume} ({@code inactiveResume}, 301): the user reactivates it;</li>
 * <li>no resume in {@code vis_resume} ({@code resumeNotFound}, 404): the user registers one.</li>
 * </ul>
 * Past them, the login token e-mailed to the user is asked ({@link VisUserReceiveMessagesCheckToken} saves the chat).
 * {@code js_login_password} belongs to js: it comes from {@code jn_foreign_entity}, built by the name js seeded there.
 */
public class VisUserReceiveMessagesCheckEmail implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisUserReceiveMessagesCheckEmail INSTANCE = new VisUserReceiveMessagesCheckEmail();

	private VisUserReceiveMessagesCheckEmail() {}

	/** The fields of the procedure. */
	enum Fields implements CcpJsonFieldName {
		/** No field: the procedure returns nothing of the records. */
		inexistentField,
	}

	/**
	 * Checks the e-mail and asks the token.
	 * @param json the session, with the typed e-mail and {@code chatId}
	 * @return the session with the e-mail and the request of the token
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail}, {@code alreadyRegistered}, {@code passwordNotFound},
	 * {@code inactiveResume} or {@code resumeNotFound}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		String email = typedValue.trim();
		CcpJsonRepresentation jsonWithTheEmail = json.put(JnJsonCommonsFields.email, email);
		CcpStringDecorator emailText = new CcpStringDecorator(email);
		CcpEmailDecorator emailDecorator = emailText.email();
		boolean invalidEmail = false == emailDecorator.isValid();
		if(invalidEmail) {
			CcpJsonRepresentation jsonWithReply = VisUserReceiveMessagesConversation.reply(jsonWithTheEmail, VisUserReceiveMessagesMessages.invalidEmail);
			return VisUserReceiveMessagesStatus.invalidEmail.throwException(jsonWithReply);
		}
		boolean alreadyRegistered = isAlreadyRegistered(jsonWithTheEmail);
		if(alreadyRegistered) {
			CcpJsonRepresentation jsonWithReply = VisUserReceiveMessagesConversation.reply(jsonWithTheEmail, VisUserReceiveMessagesMessages.alreadyRegistered);
			return VisUserReceiveMessagesStatus.alreadyRegistered.throwException(jsonWithReply);
		}
		CcpEntity loginPassword = JnEntityForeignEntity.getEntity(JnForeignEntityNames.loginPassword);
		CcpEntity inactiveResume = VisEntityResume.ENTITY.getTwinEntity();
		CcpJsonRepresentation emailKey = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.email, email);
		new CcpGetEntityId(emailKey)
		.toBeginProcedureAnd()
			.ifThisIdIsNotPresentInEntity(loginPassword).returnStatus(VisUserReceiveMessagesStatus.passwordNotFound).and()
			.ifThisIdIsPresentInEntity(inactiveResume).returnStatus(VisUserReceiveMessagesStatus.inactiveResume).and()
			.ifThisIdIsNotPresentInEntity(VisEntityResume.ENTITY).returnStatus(VisUserReceiveMessagesStatus.resumeNotFound).and()
			.executeAction(CcpOtherConstants.DO_NOTHING)
			.andFinallyReturningTheseFields(Fields.inexistentField)
		.endThisProcedure(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation jsonWithReply = VisUserReceiveMessagesConversation.reply(jsonWithTheEmail, VisUserReceiveMessagesMessages.askToken);
		return jsonWithReply;
	}

	/**
	 * Whether {@code jn_instant_messenger_user} already holds the e-mail with the chat of the session (since 2026-11-13).
	 * The e-mail under another chat is not a repetition: the right token moves it to this chat.
	 * @param json the session, with {@code email} and {@code chatId}
	 * @return {@code true} when the record would be saved again as it is
	 */
	private static boolean isAlreadyRegistered(CcpJsonRepresentation json) {
		String email = json.getAsString(JnJsonCommonsFields.email);
		CcpJsonRepresentation instantMessengerUserKey = CcpOtherConstants.EMPTY_JSON.put(JnEntityInstantMessengerUser.Fields.email, email);
		CcpJsonRepresentation storedRecord;
		try {
			storedRecord = JnEntityInstantMessengerUser.ENTITY.getOneById(instantMessengerUserKey);
		} catch (CcpErrorFlowDisturb notRegistered) {
			return false;
		}
		// the stored number comes back from the JSON as a Double
		Long storedChatId = storedRecord.getAsLongNumber(JnEntityInstantMessengerUser.Fields.chatId);
		Long chatId = json.getAsLongNumber(JnJsonInstantMessengerFields.chatId);
		boolean sameChat = chatId.equals(storedChatId);
		return sameChat;
	}
}
