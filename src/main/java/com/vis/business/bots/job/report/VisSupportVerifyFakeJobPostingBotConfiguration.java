package com.vis.business.bots.job.report;

import java.util.List;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.business.bots.JnBotConfigurationSeeds;
import com.jn.business.messages.JnMessageType;
import com.jn.entities.JnEntityBotCommandStep;
import com.jn.entities.JnEntityBotCommandStepEndMessage;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.VisCommandNamesInPortuguese;
import com.vis.business.bots.VisSupportBotCommands;
import com.vis.entities.VisEntityJobPostingReport;

/**
 * Configuration of {@code /verifyFakeJobPostingReport <postId> <reporterEmail> <type>} in the support bot (since
 * 2026-12-10, {@code /verificarDenunciaDeVagaFalsa} in Portuguese): a user reported, on the tab of the job postings of
 * the resume, that a job posting whose contact is a link is fake (posted more than 24 hours after it was opened, or a link
 * that is not a real job posting); the operator opens the link and decides: "Confirmar" locks who posted it for the
 * month and deletes it, "Negar" locks who reported for the month, "Inconclusiva" locks nobody. Seeded by
 * {@code VisEntityJobPostingReport}.
 */
public final class VisSupportVerifyFakeJobPostingBotConfiguration {

	private VisSupportVerifyFakeJobPostingBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisSupportBotCommands.verifyFakeJobPostingReport.name();
		String decide = VisSupportVerifyFakeJobPostingSteps.verifyFakeJobPostingReportDecide.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// a job posting that no longer exists ends the session with that notice
		int jobPostingNotFound = VisSupportVerifyFakeJobPostingStatus.jobPostingNotFound.asNumber();
		CcpJsonRepresentation jobPostingNotFoundFlow = JnEntityBotCommandStep.getStepFlow(jobPostingNotFound, "", botReply);
		CcpJsonRepresentation showStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisSupportVerifyFakeJobPostingShow.class, decide, jobPostingNotFoundFlow);

		// each decision closes the report; an answer not understood repeats the step
		int invalidAnswer = VisSupportVerifyFakeJobPostingStatus.invalidAnswer.asNumber();
		int accepted = VisSupportVerifyFakeJobPostingStatus.accepted.asNumber();
		int reverted = VisSupportVerifyFakeJobPostingStatus.reverted.asNumber();
		int inconclusive = VisSupportVerifyFakeJobPostingStatus.inconclusive.asNumber();
		CcpJsonRepresentation invalidAnswerFlow = JnEntityBotCommandStep.getStepFlow(invalidAnswer, decide, botReply);
		CcpJsonRepresentation acceptedFlow = JnEntityBotCommandStep.getStepFlow(accepted, "", botReply);
		CcpJsonRepresentation revertedFlow = JnEntityBotCommandStep.getStepFlow(reverted, "", botReply);
		CcpJsonRepresentation inconclusiveFlow = JnEntityBotCommandStep.getStepFlow(inconclusive, "", botReply);
		CcpJsonRepresentation decideStep = JnEntityBotCommandStep.getBotCommandStep(decide, VisSupportVerifyFakeJobPostingDecide.class, "", invalidAnswerFlow, acceptedFlow, revertedFlow, inconclusiveFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName, decide);
		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.support)
				.command(commandName, VisEntityJobPostingReport.Fields.postId, VisSupportVerifyFakeJobPostingFields.reporterEmail, VisEntityJobPostingReport.Fields.type)
				.portugueseNames(VisCommandNamesInPortuguese.verifyFakeJobPostingReport)
				.steps(showStep, decideStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Quando um usuário denuncia uma vaga como falsa, o operador de suporte evoca este comando para abrir o link da vaga e decidir se a denúncia procede")
				.commandExplanation(commandName, JnLanguage.english, "When a user reports a job posting as fake, the support operator invokes this command to open the link of the job posting and decide whether the report is right")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.ticket
						, "Denúncia de vaga falsa\n\n"
						+ "O usuário {reporterEmail} denunciou a vaga {postId}: {reason}.\n\n"
						+ "Vaga postada em {postedAt}. Link da vaga (toque para abrir ou segure para copiar):\n\n"
						+ "{contactLink}\n\n"
						+ "Texto da vaga:\n\n{description}\n\n"
						+ "A denúncia procede?\n\n"
						+ "{options}"
						, "Report of a fake job posting\n\n"
						+ "The user {reporterEmail} reported the job posting {postId}: {reason}.\n\n"
						+ "Job posting posted at {postedAt}. Link of the job posting (touch to open or hold to copy):\n\n"
						+ "{contactLink}\n\n"
						+ "Text of the job posting:\n\n{description}\n\n"
						+ "Is the report right?\n\n"
						+ "{options}")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.options
						, "Digite \"Confirmar\" (a vaga é falsa: quem postou fica um mês sem postar vagas e a vaga é excluída), \"Negar\" (a vaga é verdadeira: quem denunciou fica um mês sem denunciar) ou \"Inconclusiva\" (ninguém é restringido)"
						, "Type \"Confirm\" (the job posting is fake: who posted it cannot post for a month and the job posting is deleted), \"Deny\" (the job posting is real: who reported cannot report for a month) or \"Inconclusive\" (nobody is restricted)")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.notUnderstood
						, "Não entendi a resposta.\n\n{options}"
						, "I did not understand the answer.\n\n{options}")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.accepted
						, "Denúncia confirmada: a vaga {postId} foi excluída e quem a postou ficou um mês sem postar vagas."
						, "Report confirmed: the job posting {postId} was deleted and who posted it cannot post job postings for a month.")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.reverted
						, "Denúncia negada: {reporterEmail} ficou um mês sem fazer denúncias."
						, "Report denied: {reporterEmail} cannot report for a month.")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.inconclusive
						, "Denúncia inconclusiva: ninguém foi restringido."
						, "Inconclusive report: nobody was restricted.")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.jobPostingNotFound
						, "A vaga {postId} não existe mais. A denúncia foi encerrada."
						, "The job posting {postId} no longer exists. The report was closed.")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.expiredJob
						, "vaga expirada (mais de 24 horas de idade)"
						, "expired job posting (more than 24 hours old)")
				.systemMessage(VisSupportVerifyFakeJobPostingMessages.invalidLink
						, "link inválido"
						, "invalid link");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}
}
