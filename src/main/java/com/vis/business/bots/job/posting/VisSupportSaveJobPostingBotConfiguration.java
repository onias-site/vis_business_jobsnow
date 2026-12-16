package com.vis.business.bots.job.posting;

import java.util.List;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.business.bots.JnBotConfigurationSeeds;
import com.jn.business.messages.JnMessageType;
import com.jn.entities.JnEntityBotCommandStep;
import com.jn.entities.JnEntityBotCommandStepEndMessage;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.VisCommandNamesInPortuguese;
import com.vis.business.bots.VisSupportBotCommands;
import com.vis.business.bots.recruiter.VisSupportSaveRecruiterConfirmInactivation;
import com.vis.business.bots.recruiter.VisSupportSaveRecruiterConfirmReactivation;
import com.vis.business.bots.recruiter.VisSupportSaveRecruiterStatus;

/**
 * Configuration of {@code /saveJobPosting} in the support bot (since 2026-11-26): the bot asks the operator for the text
 * of a job posting, from 100 to 3,400 characters (5,000 until 2026-12-03), and saves it in {@code vis_job_posting},
 * whose queue finds the resumes that best answer it; a text of another size, or (since 2026-12-03) one with no way to
 * contact who is responsible for the job posting (a WhatsApp, a link of the site where one applies or an e-mail), is
 * asked again, the operator told why. Since 2026-11-27 the command is a loop: the step of the
 * text is its own next step, so after each saving the bot asks for the next job posting, until the operator types
 * {@code /sair} ({@code /exit}). Since 2026-12-02 a text that is only an e-mail borrows the flow of {@code /salvarRh}
 * ({@link VisSupportSaveJobPostingSaveTheRecruiter}): its questions go to copies of the steps of the confirmation of
 * {@code /salvarRh}, the same engines, whose end of the conversation leads back to the step of the text with the question
 * of the next job posting. Seeded by {@code VisEntityJobPosting}.
 */
public final class VisSupportSaveJobPostingBotConfiguration {

	private VisSupportSaveJobPostingBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisSupportBotCommands.saveJobPosting.name();
		String saveTheText = VisSupportSaveJobPostingSteps.saveJobPostingText.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// the question goes on to the text; a text of another size repeats the step of the text, and so does a saved one
		// (the loop of job postings, left only by /sair). A step needs a flow: the
		// question never diverts, so it gets the same one, which leads where the question already goes
		int invalidText = VisSupportSaveJobPostingStatus.invalidText.asNumber();
		CcpJsonRepresentation invalidTextFlow = JnEntityBotCommandStep.getStepFlow(invalidText, saveTheText, botReply);
		int withoutContact = VisSupportSaveJobPostingStatus.withoutContact.asNumber();
		CcpJsonRepresentation withoutContactFlow = JnEntityBotCommandStep.getStepFlow(withoutContact, saveTheText, botReply);
		CcpJsonRepresentation askStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisSupportSaveJobPostingAskTheText.class, saveTheText, invalidTextFlow);

		// a text that is only an e-mail borrows /salvarRh (since 2026-12-02): a new recruiter ends in the step of the text,
		// an active or inactive one goes to the copy of the confirmation of /salvarRh; the e-mail that the entity refuses is
		// a 400, the status of the text of another size, and so stays in the step of the text too
		String confirmReactivation = VisSupportSaveJobPostingSteps.saveJobPostingConfirmRecruiterReactivation.name();
		String confirmInactivation = VisSupportSaveJobPostingSteps.saveJobPostingConfirmRecruiterInactivation.name();
		int askReactivation = VisSupportSaveRecruiterStatus.askReactivation.asNumber();
		int askInactivation = VisSupportSaveRecruiterStatus.askInactivation.asNumber();
		CcpJsonRepresentation askReactivationFlow = JnEntityBotCommandStep.getStepFlow(askReactivation, confirmReactivation, botReply);
		CcpJsonRepresentation askInactivationFlow = JnEntityBotCommandStep.getStepFlow(askInactivation, confirmInactivation, botReply);
		// an e-mail suppressed or unsubscribed is refused by /salvarRh (since 2026-12-08): its reply goes with the question
		// of the next job posting, and the command stays in the step of the text
		CcpJsonFieldName[] replyAndNextQuestion = {JnJsonInstantMessengerFields.botReply, VisSupportSaveJobPostingConversation.Fields.nextJobPostingQuestion};
		CcpJsonRepresentation[] botReplyAndNextQuestion = JnEntityBotCommandStep.getFieldsInEveryLanguage(replyAndNextQuestion);
		int emailSuppressed = VisSupportSaveRecruiterStatus.emailSuppressed.asNumber();
		int emailUnsubscribed = VisSupportSaveRecruiterStatus.emailUnsubscribed.asNumber();
		CcpJsonRepresentation emailSuppressedFlow = JnEntityBotCommandStep.getStepFlow(emailSuppressed, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation emailUnsubscribedFlow = JnEntityBotCommandStep.getStepFlow(emailUnsubscribed, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation saveStep = JnEntityBotCommandStep.getBotCommandStep(saveTheText, VisSupportSaveJobPostingSaveTheText.class, saveTheText, invalidTextFlow, withoutContactFlow, askReactivationFlow, askInactivationFlow, emailSuppressedFlow, emailUnsubscribedFlow);

		// the borrowed confirmations: the end of the conversation about the recruiter goes back to the step of the text,
		// the reply of /salvarRh followed by the question of the next job posting; an answer not understood is asked again
		int invalidAnswer = VisSupportSaveRecruiterStatus.invalidAnswer.asNumber();
		int invalidEmail = VisSupportSaveRecruiterStatus.invalidEmail.asNumber();
		CcpJsonRepresentation invalidEmailFlow = JnEntityBotCommandStep.getStepFlow(invalidEmail, saveTheText, botReplyAndNextQuestion);

		int reactivated = VisSupportSaveRecruiterStatus.reactivated.asNumber();
		int reactivationCancelled = VisSupportSaveRecruiterStatus.reactivationCancelled.asNumber();
		int alreadyRecruiter = VisSupportSaveRecruiterStatus.alreadyRecruiter.asNumber();
		CcpJsonRepresentation reactivatedFlow = JnEntityBotCommandStep.getStepFlow(reactivated, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation reactivationCancelledFlow = JnEntityBotCommandStep.getStepFlow(reactivationCancelled, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation alreadyRecruiterFlow = JnEntityBotCommandStep.getStepFlow(alreadyRecruiter, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation invalidAnswerOfTheReactivationFlow = JnEntityBotCommandStep.getStepFlow(invalidAnswer, confirmReactivation, botReply);
		CcpJsonRepresentation confirmReactivationStep = JnEntityBotCommandStep.getBotCommandStep(confirmReactivation, VisSupportSaveRecruiterConfirmReactivation.class, saveTheText, reactivatedFlow, reactivationCancelledFlow, alreadyRecruiterFlow, invalidEmailFlow, invalidAnswerOfTheReactivationFlow, emailSuppressedFlow, emailUnsubscribedFlow);

		int inactivated = VisSupportSaveRecruiterStatus.inactivated.asNumber();
		int inactivationCancelled = VisSupportSaveRecruiterStatus.inactivationCancelled.asNumber();
		int noLongerActive = VisSupportSaveRecruiterStatus.noLongerActive.asNumber();
		CcpJsonRepresentation inactivatedFlow = JnEntityBotCommandStep.getStepFlow(inactivated, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation inactivationCancelledFlow = JnEntityBotCommandStep.getStepFlow(inactivationCancelled, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation noLongerActiveFlow = JnEntityBotCommandStep.getStepFlow(noLongerActive, saveTheText, botReplyAndNextQuestion);
		CcpJsonRepresentation invalidAnswerOfTheInactivationFlow = JnEntityBotCommandStep.getStepFlow(invalidAnswer, confirmInactivation, botReply);
		CcpJsonRepresentation confirmInactivationStep = JnEntityBotCommandStep.getBotCommandStep(confirmInactivation, VisSupportSaveRecruiterConfirmInactivation.class, saveTheText, inactivatedFlow, inactivationCancelledFlow, noLongerActiveFlow, invalidEmailFlow, invalidAnswerOfTheInactivationFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName, saveTheText);
		// the confirmation of the reactivation ends normally when the recruiter was deleted meanwhile and is saved as new
		List<CcpJsonRepresentation> endMessagesOfTheConfirmations = JnEntityBotCommandStepEndMessage.getEndMessagesOfTheFields(replyAndNextQuestion, confirmReactivation, confirmInactivation);
		endMessages.addAll(endMessagesOfTheConfirmations);
		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.support)
				// leaving the loop with /sair tells the totals of the job postings and of the recipients of their e-mails
				.command(commandName, VisSupportSaveJobPostingTotals.class)
				.portugueseNames(VisCommandNamesInPortuguese.saveJobPosting)
				.steps(askStep, saveStep, confirmReactivationStep, confirmInactivationStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Salva o texto de uma vaga e busca os currículos que atendem ao maior número possível das habilidades dela")
				.commandExplanation(commandName, JnLanguage.english, "Saves the text of a job posting and searches the resumes that answer as many of its skills as possible")
				.systemMessage(VisSupportSaveJobPostingMessages.askTheText
						, "Digite o texto da vaga, de 100 a 3400 caracteres, com um meio de contato com o responsável por ela: WhatsApp, link do site para inscrição ou e-mail."
						, "Type the text of the job posting, from 100 to 3400 characters, with a way to contact who is responsible for it: WhatsApp, link of the site to apply or e-mail.")
				.systemMessage(VisSupportSaveJobPostingMessages.invalidText
						, "O texto tem {length} caracteres. Digite o texto da vaga com 100 a 3400 caracteres."
						, "The text has {length} characters. Type the text of the job posting with 100 to 3400 characters.")
				.systemMessage(VisSupportSaveJobPostingMessages.withoutContact
						, "A vaga não foi salva: o texto não tem meio de contato com o responsável por ela. Digite o texto da vaga com um WhatsApp, link do site para inscrição ou e-mail."
						, "The job posting was not saved: the text has no way to contact who is responsible for it. Type the text of the job posting with a WhatsApp, link of the site to apply or e-mail.")
				.systemMessage(VisSupportSaveJobPostingMessages.saved
						, "A vaga foi recebida. Em instantes ela será gravada, junto com os currículos que atendem ao maior número possível das habilidades dela. Envie a próxima vaga ou digite /sair para encerrar."
						, "The job posting was received. In a moment it will be saved, with the resumes that answer as many of its skills as possible. Send the next job posting or type /exit to finish.")
				.systemMessage(VisSupportSaveJobPostingMessages.askTheNextText
						, "\n\nEnvie a próxima vaga ou digite /sair para encerrar."
						, "\n\nSend the next job posting or type /exit to finish.")
				.systemMessage(VisSupportSaveJobPostingMessages.totals
						, "\n\nTotais agora: {jobPostings} vaga(s) em vis_job_posting e {emailRecipients} destinatário(s) de e-mail em vis_job_posting_email_recipient."
						, "\n\nTotals now: {jobPostings} job posting(s) in vis_job_posting and {emailRecipients} e-mail recipient(s) in vis_job_posting_email_recipient.");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}
}
