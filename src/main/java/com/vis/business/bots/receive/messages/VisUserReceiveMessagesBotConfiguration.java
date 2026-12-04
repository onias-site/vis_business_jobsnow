package com.vis.business.bots.receive.messages;

import java.util.List;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.business.bots.JnBotConfigurationSeeds;
import com.jn.business.messages.JnMessageType;
import com.jn.entities.JnEntityBotCommandStep;
import com.jn.entities.JnEntityBotCommandStepEndMessage;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.VisCommandNamesInPortuguese;
import com.vis.business.bots.VisUserBotCommands;

/**
 * Configuration of {@code /receiveMessages} ({@code /receberVagasAderentesAoMeuPerfil} since 2026-12-03) in the user bot: the first step asks
 * the e-mail ({@link VisUserReceiveMessagesAskEmail}); the second receives it and, when the user has a password and an
 * active resume, asks the login token ({@link VisUserReceiveMessagesCheckEmail}), the flow of the step answering each
 * missing record with its text; the third checks the token and saves the chat of the e-mail in
 * {@code jn_instant_messenger_user} ({@link VisUserReceiveMessagesCheckToken}), or waits for another token while the chat
 * has attempts. Until 2026-12-03 the e-mail was a parameter of the command. Seeded by {@code VisEntityLoginTokenAttempts}.
 */
public final class VisUserReceiveMessagesBotConfiguration {

	/** Where the user without a password goes (since 2026-12-04): the site opens the login modal, which registers the user. */
	private static final String LOGIN_LINK = "https://onias.site?modal=login";

	/** Where the user without an active resume goes (since 2026-12-04): the screen of the resume. */
	private static final String RESUME_LINK = "https://onias.site/meus-dados/sobre-mim";

	private VisUserReceiveMessagesBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisUserBotCommands.receiveMessages.name();
		String emailStep = VisUserReceiveMessagesSteps.receiveMessagesEmail.name();
		String tokenStep = VisUserReceiveMessagesSteps.receiveMessagesToken.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// a blocked chat ends the session with that notice
		int blocked = VisUserReceiveMessagesStatus.blocked.asNumber();
		CcpJsonRepresentation blockedFlow = JnEntityBotCommandStep.getStepFlow(blocked, "", botReply);
		CcpJsonRepresentation askEmailStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisUserReceiveMessagesAskEmail.class, emailStep, blockedFlow);

		// an invalid e-mail is asked again; one already registered with this chat ends the session; the records missing in
		// the read of the e-mail end it with the text of the flow
		int invalidEmail = VisUserReceiveMessagesStatus.invalidEmail.asNumber();
		int alreadyRegistered = VisUserReceiveMessagesStatus.alreadyRegistered.asNumber();
		CcpJsonRepresentation invalidEmailFlow = JnEntityBotCommandStep.getStepFlow(invalidEmail, emailStep, botReply);
		CcpJsonRepresentation alreadyRegisteredFlow = JnEntityBotCommandStep.getStepFlow(alreadyRegistered, "", botReply);
		CcpJsonRepresentation passwordNotFoundFlow = getFlowWithText(VisUserReceiveMessagesStatus.passwordNotFound
				, "Primeiro cadastre o seu usuário e depois cadastre o seu currículo, é mais rápido e simples do que você imagina. Acesse " + LOGIN_LINK
				, "First register your user and then register your resume, it is faster and simpler than you imagine. Go to " + LOGIN_LINK
				, "Primero registre su usuario y luego registre su currículum, es más rápido y sencillo de lo que imagina. Acceda a " + LOGIN_LINK);
		CcpJsonRepresentation inactiveResumeFlow = getFlowWithText(VisUserReceiveMessagesStatus.inactiveResume
				, "Reative o seu currículo para poder receber nossas vagas. Acesse " + RESUME_LINK
				, "Reactivate your resume to receive our job postings. Go to " + RESUME_LINK
				, "Reactive su currículum para poder recibir nuestras vacantes. Acceda a " + RESUME_LINK);
		CcpJsonRepresentation resumeNotFoundFlow = getFlowWithText(VisUserReceiveMessagesStatus.resumeNotFound
				, "Cadastre o seu currículo, é mais rápido e simples do que você imagina. Acesse " + RESUME_LINK
				, "Register your resume, it is faster and simpler than you imagine. Go to " + RESUME_LINK
				, "Registre su currículum, es más rápido y sencillo de lo que imagina. Acceda a " + RESUME_LINK);
		CcpJsonRepresentation checkEmailStep = JnEntityBotCommandStep.getBotCommandStep(emailStep, VisUserReceiveMessagesCheckEmail.class, tokenStep
				, invalidEmailFlow, alreadyRegisteredFlow, passwordNotFoundFlow, inactiveResumeFlow, resumeNotFoundFlow);

		// a wrong token waits for another one; at the limit, or without resume, the session ends
		int wrongToken = VisUserReceiveMessagesStatus.wrongToken.asNumber();
		int resumeNotFound = VisUserReceiveMessagesStatus.resumeNotFound.asNumber();
		CcpJsonRepresentation wrongTokenFlow = JnEntityBotCommandStep.getStepFlow(wrongToken, tokenStep, botReply);
		CcpJsonRepresentation tokenResumeNotFoundFlow = JnEntityBotCommandStep.getStepFlow(resumeNotFound, "", botReply);
		CcpJsonRepresentation checkTokenStep = JnEntityBotCommandStep.getBotCommandStep(tokenStep, VisUserReceiveMessagesCheckToken.class, "", wrongTokenFlow, blockedFlow, tokenResumeNotFoundFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName, emailStep, tokenStep);
		String email = "{" + JnJsonCommonsFields.email + "}";
		String remainingAttempts = "{" + VisUserReceiveMessagesConversation.Fields.remainingAttempts + "}";
		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.user)
				.command(commandName)
				.portugueseNames(VisCommandNamesInPortuguese.receiveMessages)
				.steps(askEmailStep, checkEmailStep, checkTokenStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Passa a enviar por aqui as vagas compatíveis com o seu currículo e as mensagens sobre ele. O bot pede o seu e-mail e depois o token de login que enviamos a esse e-mail. Uso: /receberVagasAderentesAoMeuPerfil")
				.commandExplanation(commandName, JnLanguage.english, "Starts sending here the job postings compatible with your resume and the messages about it. The bot asks your e-mail and then the login token we sent to that e-mail. Usage: /receiveMessages")
				.systemMessage(VisUserReceiveMessagesMessages.askEmail
						, "Digite seu e-mail"
						, "Type your e-mail")
				// the success of the checks of the e-mail (since 2026-12-03): the job postings already found for the resume
				// are on the site; the token only lets the next ones come here
				.systemMessage(VisUserReceiveMessagesMessages.askToken
						, "Tudo certo! Encontramos o seu usuário e o seu currículo ativo. Veja as vagas aderentes ao seu perfil que já encontramos em https://onias.site/meus-dados/vagas?tab=posts \n\nPara receber as próximas vagas por aqui, digite o token de login que enviamos ao e-mail " + email + " \nCaso tenha esquecido ou não saiba onde está o token, execute o comando \n/reenviarTokenDeLogin " + email
						, "All set! We found your user and your active resume. See the job postings matching your profile that we already found at https://onias.site/meus-dados/vagas?tab=posts \n\nTo receive the next job postings here, type the login token we sent to the e-mail " + email + " \nIf you forgot it or do not know where the token is, run the command \n/resendLoginToken " + email)
				.systemMessage(VisUserReceiveMessagesMessages.invalidEmail
						, "O e-mail '" + email + "' informado é inválido. Digite um e-mail válido"
						, "The e-mail '" + email + "' is invalid. Type a valid e-mail")
				.systemMessage(VisUserReceiveMessagesMessages.wrongToken
						, "O token informado está errado. Restam " + remainingAttempts + " tentativa(s). Se você não recebeu ou perdeu o token original, use o comando /reenviarTokenDeLogin " + email
						, "The token is wrong. You have " + remainingAttempts + " attempt(s) left. If you did not receive or lost the original token, use the command /resendLoginToken " + email)
				.systemMessage(VisUserReceiveMessagesMessages.blocked
						, "Você excedeu o número de tentativas e está bloqueado: não poderá mais usar o comando /receberVagasAderentesAoMeuPerfil por este bot."
						, "You exceeded the number of attempts and are blocked: you can no longer use the command /receiveMessages through this bot.")
				.systemMessage(VisUserReceiveMessagesMessages.resumeNotFound
						, "Cadastre o seu currículo, é mais rápido e simples do que você imagina. Acesse " + RESUME_LINK
						, "Register your resume, it is faster and simpler than you imagine. Go to " + RESUME_LINK)
				.systemMessage(VisUserReceiveMessagesMessages.chatSaved
						, "Pronto! A partir de agora você receberá por aqui as vagas compatíveis com o seu currículo e as mensagens do Onias.Site sobre ele."
						, "Done! From now on you will receive here the job postings compatible with your resume and the messages of Onias.Site about it.")
				.systemMessage(VisUserReceiveMessagesMessages.alreadyRegistered
						, "O e-mail " + email + " já está cadastrado para receber por aqui as vagas e as mensagens do Onias.Site sobre o seu currículo. Não é preciso fazer mais nada."
						, "The e-mail " + email + " is already registered to receive here the job postings and the messages of Onias.Site about your resume. There is nothing else to do.");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}

	/**
	 * The flow of a status that ends the session with a fixed text, in Portuguese, English and Spanish.
	 * @param status the status of the diversion
	 * @param portuguese the text in Portuguese
	 * @param english the text in English
	 * @param spanish the text in Spanish
	 * @return the flow
	 */
	private static CcpJsonRepresentation getFlowWithText(VisUserReceiveMessagesStatus status, String portuguese, String english, String spanish) {
		int statusNumber = status.asNumber();
		CcpJsonRepresentation portugueseMessage = JnEntityBotCommandStep.getStepFlowMessage(JnLanguage.portuguese, portuguese);
		CcpJsonRepresentation englishMessage = JnEntityBotCommandStep.getStepFlowMessage(JnLanguage.english, english);
		CcpJsonRepresentation spanishMessage = JnEntityBotCommandStep.getStepFlowMessage(JnLanguage.spanish, spanish);
		CcpJsonRepresentation flow = JnEntityBotCommandStep.getStepFlow(statusNumber, "", portugueseMessage, englishMessage, spanishMessage);
		return flow;
	}
}
