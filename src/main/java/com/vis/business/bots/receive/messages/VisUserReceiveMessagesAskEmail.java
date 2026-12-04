package com.vis.business.bots.receive.messages;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.flow.CcpErrorFlowDisturb;

/**
 * First step of {@code /receiveMessages} in the user bot (since 2026-12-03): asks the e-mail, which is no longer a
 * parameter of the command ({@link VisUserReceiveMessagesCheckEmail} receives it). A chat that reached the limit of wrong
 * tokens is told it is blocked ({@code blocked}).
 */
public class VisUserReceiveMessagesAskEmail implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisUserReceiveMessagesAskEmail INSTANCE = new VisUserReceiveMessagesAskEmail();

	private VisUserReceiveMessagesAskEmail() {}

	/**
	 * Asks the e-mail.
	 * @param json the session, with {@code chatId}
	 * @return the session with the request of the e-mail
	 * @throws CcpErrorFlowDisturb with {@code blocked}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		int attempts = VisUserReceiveMessagesConversation.getAttempts(json);
		int maxAttempts = VisUserReceiveMessagesConversation.getMaxAttempts();
		boolean blocked = attempts >= maxAttempts;
		if(blocked) {
			CcpJsonRepresentation jsonWithReply = VisUserReceiveMessagesConversation.reply(json, VisUserReceiveMessagesMessages.blocked);
			return VisUserReceiveMessagesStatus.blocked.throwException(jsonWithReply);
		}
		CcpJsonRepresentation jsonWithReply = VisUserReceiveMessagesConversation.reply(json, VisUserReceiveMessagesMessages.askEmail);
		return jsonWithReply;
	}
}
