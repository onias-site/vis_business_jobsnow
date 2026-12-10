package com.vis.business.bots.recruiter;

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
import com.vis.business.bots.VisSupportBotCommands;

/**
 * Configuration of {@code /deleteRecruiter <email>} ({@code /excluirRh}) in the support bot (since 2026-11-30): the
 * operator deletes a recruiter from {@code vis_recruiter} and from its twin and records them in
 * {@code vis_recruiter_unsubscribed}, in a single step and with no confirmation; since 2026-12-09 a domain deletes every
 * recruiter of it the same way. Seeded by
 * {@code VisEntityRecruiterUnsubscribed}.
 */
public final class VisSupportDeleteRecruiterBotConfiguration {

	private VisSupportDeleteRecruiterBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisSupportBotCommands.deleteRecruiter.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// an invalid address and a deleted recruiter end the session; an e-mail that was not a recruiter ends it normally
		int invalidEmail = VisSupportDeleteRecruiterStatus.invalidEmail.asNumber();
		int deleted = VisSupportDeleteRecruiterStatus.deleted.asNumber();
		CcpJsonRepresentation invalidEmailFlow = JnEntityBotCommandStep.getStepFlow(invalidEmail, "", botReply);
		CcpJsonRepresentation deletedFlow = JnEntityBotCommandStep.getStepFlow(deleted, "", botReply);
		CcpJsonRepresentation firstStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisSupportDeleteRecruiter.class, "", invalidEmailFlow, deletedFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName);
		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.support)
				.command(commandName, JnJsonCommonsFields.email)
				.portugueseNames(VisCommandNamesInPortuguese.deleteRecruiter)
				.steps(firstStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Exclui um recrutador, ativo ou inativo, e o marca como descadastrado, para que ele não receba mais o e-mail de currículos. Recebe um e-mail ou um domínio: com um domínio, exclui todos os recrutadores dele")
				.commandExplanation(commandName, JnLanguage.english, "Deletes a recruiter, active or inactive, and marks them as unsubscribed, so that they no longer receive the e-mail of resumes. Takes an e-mail or a domain: with a domain, deletes every recruiter of it")
				.systemMessage(VisSupportDeleteRecruiterMessages.invalidEmail
						, "O texto {email} não é um e-mail nem um domínio válido. Nenhum recrutador foi excluído."
						, "The text {email} is neither a valid e-mail nor a valid domain. No recruiter was deleted.")
				.systemMessage(VisSupportDeleteRecruiterMessages.domainDeleted
						, "Os {total} recrutadores do domínio {domain} foram excluídos e marcados como descadastrados."
						, "The {total} recruiters of the domain {domain} were deleted and marked as unsubscribed.")
				.systemMessage(VisSupportDeleteRecruiterMessages.domainWithoutRecruiters
						, "Nenhum recrutador, ativo ou inativo, tem o domínio {domain}. Nada foi excluído."
						, "No recruiter, active or inactive, has the domain {domain}. Nothing was deleted.")
				.systemMessage(VisSupportDeleteRecruiterMessages.deleted
						, "O recrutador {email} foi excluído e marcado como descadastrado."
						, "The recruiter {email} was deleted and marked as unsubscribed.")
				.systemMessage(VisSupportDeleteRecruiterMessages.notRecruiter
						, "O e-mail {email} não estava cadastrado como recrutador. Ele foi marcado como descadastrado."
						, "The e-mail {email} was not saved as a recruiter. It was marked as unsubscribed.");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}
}
