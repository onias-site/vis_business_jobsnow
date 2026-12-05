package com.vis.business.bots.skill;

import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.messages.JnSystemMessage;
import com.jn.utils.JnLanguage;

/**
 * The replies to the operator of the commands that change the skills directly ({@code /salvarHabilidade} and
 * {@code /alterarHierarquiaDeHabilidades}, since 2026-12-04), in the language of the session.
 */
public final class VisSupportSkillConversation {

	/** Utility class; not instantiable. */
	private VisSupportSkillConversation() {}

	/**
	 * The language of the session, Portuguese by default.
	 * @param session the session
	 * @return the language
	 */
	public static JnLanguage getLanguage(CcpJsonRepresentation session) {
		String languageName = session.getAsString(JnJsonCommonsFields.language);
		boolean noLanguage = languageName.isEmpty();
		JnLanguage language = noLanguage ? JnLanguage.portuguese : JnLanguage.valueOf(languageName);
		return language;
	}

	/**
	 * The text of the message, in the language of the session, filled with the parameters.
	 * @param session the session
	 * @param message the text
	 * @param parameters the values of the text
	 * @return the text
	 */
	public static String getText(CcpJsonRepresentation session, JnSystemMessage message, CcpJsonRepresentation parameters) {
		JnLanguage language = getLanguage(session);
		String text = message.getMessage(language, parameters);
		return text;
	}

	/**
	 * Puts the text in {@code botReply}, the reply to the operator.
	 * @param session the session
	 * @param text the text
	 * @return the session with the reply
	 */
	public static CcpJsonRepresentation reply(CcpJsonRepresentation session, String text) {
		CcpJsonRepresentation sessionWithReply = session.put(JnJsonInstantMessengerFields.botReply, text);
		return sessionWithReply;
	}

	/**
	 * Puts the text of the message, in the language of the session and filled with the parameters, in {@code botReply}.
	 * @param session the session
	 * @param message the text
	 * @param parameters the values of the text
	 * @return the session with the reply
	 */
	public static CcpJsonRepresentation reply(CcpJsonRepresentation session, JnSystemMessage message, CcpJsonRepresentation parameters) {
		String text = getText(session, message, parameters);
		CcpJsonRepresentation sessionWithReply = reply(session, text);
		return sessionWithReply;
	}
}
