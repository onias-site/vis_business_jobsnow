package com.vis.business.bots.skill.save;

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
import com.vis.entities.VisEntitySkill;

/**
 * Configuration of {@code /saveSkill <skill>} ({@code /salvarHabilidade}) in the support bot (since 2026-12-04): the
 * version of {@code /reviewSkillSuggestion} in which the operator provides the data, without a suggestion of a user.
 * The bot asks the synonyms of the skill and runs the engine of the approval of a suggestion, which puts the skill in
 * {@code vis_skill}. The skill goes with the command, as the last parameter, so it may have spaces. Seeded by
 * {@code VisEntitySkillPending}, with the command of the review of the suggestions.
 */
public final class VisSupportSaveSkillBotConfiguration {

	private VisSupportSaveSkillBotConfiguration() {}

	/**
	 * The seed records of the command.
	 * @return the bulk items
	 */
	public static List<CcpBulkItem> getSeeds() {
		String commandName = VisSupportBotCommands.saveSkill.name();
		String saveTheSynonyms = VisSupportSaveSkillSteps.saveSkillSynonyms.name();
		CcpJsonRepresentation[] botReply = JnEntityBotCommandStep.getBotReplyInEveryLanguage();

		// an invalid skill ends the session; invalid synonyms are asked again; the saving ends the session normally
		int invalidSkill = VisSupportSaveSkillStatus.invalidSkill.asNumber();
		CcpJsonRepresentation invalidSkillFlow = JnEntityBotCommandStep.getStepFlow(invalidSkill, "", botReply);
		CcpJsonRepresentation askStep = JnEntityBotCommandStep.getBotCommandStep(commandName, VisSupportSaveSkillAskSynonyms.class, saveTheSynonyms, invalidSkillFlow);

		int invalidSynonyms = VisSupportSaveSkillStatus.invalidSynonyms.asNumber();
		CcpJsonRepresentation invalidSynonymsFlow = JnEntityBotCommandStep.getStepFlow(invalidSynonyms, saveTheSynonyms, botReply);
		CcpJsonRepresentation saveStep = JnEntityBotCommandStep.getBotCommandStep(saveTheSynonyms, VisSupportSaveSkillSave.class, "", invalidSynonymsFlow);

		List<CcpJsonRepresentation> endMessages = JnEntityBotCommandStepEndMessage.getBotReplyEndMessages(commandName, saveTheSynonyms);

		JnBotConfigurationSeeds seeds = new JnBotConfigurationSeeds(JnMessageType.JnBotType.support)
				.command(commandName, VisEntitySkill.Fields.skill)
				.portugueseNames(VisCommandNamesInPortuguese.saveSkill)
				.steps(askStep, saveStep)
				.endMessages(endMessages)
				.commandExplanation(commandName, JnLanguage.portuguese, "Cadastra uma habilidade, ou acrescenta sinônimos a uma que já existe, sem depender da sugestão de um usuário: /salvarHabilidade <habilidade>")
				.commandExplanation(commandName, JnLanguage.english, "Registers a skill, or adds synonyms to one that already exists, without depending on the suggestion of a user: /saveSkill <skill>")
				.systemMessage(VisSupportSaveSkillMessages.invalidSkill
						, "Digite a habilidade junto com o comando, com 2 a 50 caracteres: /salvarHabilidade <habilidade>"
						, "Type the skill with the command, with 2 to 50 characters: /saveSkill <skill>")
				.systemMessage(VisSupportSaveSkillMessages.skillKnownAsSynonym
						, "{skill} já é sinônimo de uma habilidade cadastrada. Para mudar os sinônimos dela, digite /salvarHabilidade com o nome principal."
						, "{skill} is already a synonym of a registered skill. To change its synonyms, type /saveSkill with the main name.")
				.systemMessage(VisSupportSaveSkillMessages.askSynonyms
						, "Digite os sinônimos da habilidade {skill}, separados por vírgula, ou: nenhum"
						, "Type the synonyms of the skill {skill}, separated by commas, or: none")
				.systemMessage(VisSupportSaveSkillMessages.askMoreSynonyms
						, "A habilidade {skill} já existe, com os sinônimos: {synonymNames}.\nDigite os sinônimos a acrescentar, separados por vírgula, ou: nenhum"
						, "The skill {skill} already exists, with the synonyms: {synonymNames}.\nType the synonyms to add, separated by commas, or: none")
				.systemMessage(VisSupportSaveSkillMessages.invalidSynonyms
						, "Cada sinônimo precisa ter de 2 a 50 caracteres. Inválidos: {words}.\nDigite os sinônimos de novo, separados por vírgula, ou: nenhum"
						, "Each synonym needs 2 to 50 characters. Invalid: {words}.\nType the synonyms again, separated by commas, or: none")
				.systemMessage(VisSupportSaveSkillMessages.synonymsAlreadyKnown
						, "Já são habilidades ou sinônimos cadastrados: {words}.\nDigite os sinônimos de novo, sem eles, separados por vírgula, ou: nenhum"
						, "Already registered as skills or synonyms: {words}.\nType the synonyms again, without them, separated by commas, or: none")
				.systemMessage(VisSupportSaveSkillMessages.noSynonym
						, "nenhum"
						, "none")
				.systemMessage(VisSupportSaveSkillMessages.saved
						, "A habilidade {skill} foi salva, com os sinônimos: {synonymNames}. Ela passa a ser reconhecida nos currículos."
						, "The skill {skill} was saved, with the synonyms: {synonymNames}. It is now recognized in the resumes.");
		List<CcpBulkItem> bulkItems = seeds.getBulkItems();
		return bulkItems;
	}
}
