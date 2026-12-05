package com.vis.business.bots.skill.parent;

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
import com.vis.entities.VisEntitySkillFixHierarchyItemApproved;

/**
 * Configuration of {@code /changeSkillHierarchy <type> <parent>} ({@code /alterarHierarquiaDeHabilidades}) in the
 * support bot (since 2026-12-04): the version of {@code /fixSkillHierarchy} in which the operator provides the data,
 * without a request of a user. The bot asks the skills and runs on each one the engine of an approved item of a
 * hierarchy fix, which changes the {@code parent} of the skill in {@code vis_skill}. The implicit knowledge goes last
 * because it may have spaces (the last parameter takes the rest of the text). The texts of the types (association,
 * dissociation) are the ones seeded by {@code /fixSkillHierarchy}. Seeded by {@code VisEntitySkillFixHierarchyPending},
 * with the command of the review of the requests.
 */
public final class VisSupportChangeSkillHierarchyBotConfiguration {

	private VisSupportChangeSkillHierarchyBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisSupportBotCommands.changeSkillHierarchy.name();
		String changeTheSkills = VisSupportChangeSkillHierarchySteps.changeSkillHierarchySkills.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// an invalid command ends the session; invalid skills are asked again; the change ends the session normally
		int invalidCommand = VisSupportChangeSkillHierarchyStatus.invalidCommand.asNumber();
		CcpJsonRepresentation invalidCommandFlow = JnEntityBotCommandStep.getStepFlow(invalidCommand, "", botReply);
		CcpJsonRepresentation askStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisSupportChangeSkillHierarchyAskSkills.class, changeTheSkills, invalidCommandFlow);

		int invalidSkills = VisSupportChangeSkillHierarchyStatus.invalidSkills.asNumber();
		CcpJsonRepresentation invalidSkillsFlow = JnEntityBotCommandStep.getStepFlow(invalidSkills, changeTheSkills, botReply);
		CcpJsonRepresentation changeStep = JnEntityBotCommandStep.getBotCommandStep(changeTheSkills, VisSupportChangeSkillHierarchyChange.class, "", invalidSkillsFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName, changeTheSkills);

		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.support)
				.command(commandName, VisEntitySkillFixHierarchyItemApproved.Fields.type, VisEntitySkillFixHierarchyItemApproved.Fields.parent)
				.portugueseNames(VisCommandNamesInPortuguese.changeSkillHierarchy)
				.steps(askStep, changeStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Associa (add) ou desassocia (remove) habilidades de um conhecimento implícito, sem depender da solicitação de um usuário: /alterarHierarquiaDeHabilidades <add|remove> <conhecimento implícito>")
				.commandExplanation(commandName, JnLanguage.english, "Associates (add) or dissociates (remove) skills with an implicit knowledge, without depending on the request of a user: /changeSkillHierarchy <add|remove> <implicit knowledge>")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.invalidCommand
						, "Digite o comando assim: /alterarHierarquiaDeHabilidades <add|remove> <conhecimento implícito>\n"
						+ "• add associa as habilidades ao conhecimento implícito\n"
						+ "• remove desassocia as habilidades do conhecimento implícito\n"
						+ "O conhecimento implícito precisa ter de 2 a 50 caracteres."
						, "Type the command this way: /changeSkillHierarchy <add|remove> <implicit knowledge>\n"
						+ "• add associates the skills with the implicit knowledge\n"
						+ "• remove dissociates the skills from the implicit knowledge\n"
						+ "The implicit knowledge needs 2 to 50 characters.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.askSkills
						, "Digite as habilidades da {typeDescription} com o conhecimento implícito {parent}, separadas por vírgula."
						, "Type the skills of the {typeDescription} with the implicit knowledge {parent}, separated by commas.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.invalidSkills
						, "Cada habilidade precisa ter de 2 a 50 caracteres e ser diferente do conhecimento implícito {parent}. Inválidas: {words}.\nDigite as habilidades de novo, separadas por vírgula."
						, "Each skill needs 2 to 50 characters and must differ from the implicit knowledge {parent}. Invalid: {words}.\nType the skills again, separated by commas.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.skillsKnownAsSynonyms
						, "São sinônimos de outras habilidades: {words}. Use o nome principal delas.\nDigite as habilidades de novo, separadas por vírgula."
						, "They are synonyms of other skills: {words}. Use their main names.\nType the skills again, separated by commas.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.skillsNotFound
						, "Não são habilidades cadastradas, não há o que desassociar: {words}.\nDigite as habilidades de novo, separadas por vírgula."
						, "They are not registered skills, there is nothing to dissociate: {words}.\nType the skills again, separated by commas.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.changed
						, "Feita a {typeDescription} das habilidades {skillNames} com o conhecimento implícito {parent}. Os currículos passam a refletir a mudança."
						, "The {typeDescription} of the skills {skillNames} with the implicit knowledge {parent} is done. The resumes now reflect the change.")
				.systemMessage(VisSupportChangeSkillHierarchyMessages.skillsCreated
						, "\n\nHabilidades que não existiam e foram cadastradas agora: {words}."
						, "\n\nSkills that did not exist and were registered now: {words}.");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}
}
