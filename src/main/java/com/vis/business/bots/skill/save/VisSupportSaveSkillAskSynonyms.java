package com.vis.business.bots.skill.save;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.bots.skill.VisSupportSkillConversation;
import com.vis.business.bots.skill.VisSupportSkillWords;
import com.vis.entities.VisEntitySkill;

/**
 * First step of {@code /saveSkill <skill>} ({@code /salvarHabilidade}, since 2026-12-04): the skill the operator
 * typed with the command, in upper case, may have spaces (it is the last parameter). A skill that already exists shows
 * its synonyms and asks the ones to add; a new one asks its synonyms. A skill without 2 to 50 characters, or one that
 * is already a synonym of another skill, ends the session ({@code invalidSkill}).
 */
public class VisSupportSaveSkillAskSynonyms implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveSkillAskSynonyms INSTANCE = new VisSupportSaveSkillAskSynonyms();

	private VisSupportSaveSkillAskSynonyms() {}

	/**
	 * Asks the synonyms of the skill.
	 * @param json the session, with {@code skill}
	 * @return the session with the skill normalized, the synonyms it already has and the question
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSkill}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedSkill = json.getAsString(VisEntitySkill.Fields.skill);
		String skill = VisSupportSkillWords.normalize(typedSkill);
		boolean invalidLength = false == VisSupportSkillWords.hasValidLength(skill);

		if(invalidLength) {
			CcpJsonRepresentation sessionWithReply = VisSupportSkillConversation.reply(json, VisSupportSaveSkillMessages.invalidSkill, CcpOtherConstants.EMPTY_JSON);
			return VisSupportSaveSkillStatus.invalidSkill.throwException(sessionWithReply);
		}

		CcpJsonRepresentation sessionWithSkill = json.put(VisEntitySkill.Fields.skill, skill);
		CcpJsonRepresentation skillParameter = CcpOtherConstants.EMPTY_JSON.put(VisEntitySkill.Fields.skill, skill);
		List<String> skills = List.of(skill);
		List<CcpJsonRepresentation> skillRecords = VisSupportSkillWords.getSkillRecords(skills);
		boolean newSkill = skillRecords.isEmpty();

		if(newSkill) {
			CcpJsonRepresentation sessionAskingTheSynonyms = askTheSynonymsOfANewSkill(sessionWithSkill, skillParameter, skills);
			return sessionAskingTheSynonyms;
		}

		CcpJsonRepresentation skillRecord = skillRecords.get(0);
		List<String> currentSynonyms = skillRecord.getAsStringList(VisEntitySkill.Fields.synonym);
		String synonymNames = VisSupportSaveSkillSave.getSynonymNames(json, currentSynonyms);
		CcpJsonRepresentation parameters = skillParameter.put(VisSupportSaveSkillMessageFields.synonymNames, synonymNames);
		CcpJsonRepresentation sessionWithTheSynonyms = sessionWithSkill.put(VisSupportSaveSkillMessageFields.currentSynonyms, currentSynonyms);
		CcpJsonRepresentation sessionAskingMoreSynonyms = VisSupportSkillConversation.reply(sessionWithTheSynonyms, VisSupportSaveSkillMessages.askMoreSynonyms, parameters);
		return sessionAskingMoreSynonyms;
	}

	/**
	 * Asks the synonyms of a skill without a record, unless it is already a synonym of another skill: then the session
	 * ends, because a word is the synonym of a single skill.
	 * @param session the session, with the skill normalized
	 * @param skillParameter the skill, as the parameter of the texts
	 * @param skills the skill, as a list
	 * @return the session with the question
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSkill}
	 */
	private static CcpJsonRepresentation askTheSynonymsOfANewSkill(CcpJsonRepresentation session, CcpJsonRepresentation skillParameter, List<String> skills) {
		List<String> knownWords = VisSupportSkillWords.getKnownWords(skills);
		boolean synonymOfAnotherSkill = false == knownWords.isEmpty();

		if(synonymOfAnotherSkill) {
			CcpJsonRepresentation sessionWithReply = VisSupportSkillConversation.reply(session, VisSupportSaveSkillMessages.skillKnownAsSynonym, skillParameter);
			return VisSupportSaveSkillStatus.invalidSkill.throwException(sessionWithReply);
		}

		CcpJsonRepresentation sessionAskingTheSynonyms = VisSupportSkillConversation.reply(session, VisSupportSaveSkillMessages.askSynonyms, skillParameter);
		return sessionAskingTheSynonyms;
	}
}
