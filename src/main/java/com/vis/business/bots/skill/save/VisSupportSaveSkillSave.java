package com.vis.business.bots.skill.save;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.bots.skill.VisSupportSkillConversation;
import com.vis.business.bots.skill.VisSupportSkillWords;
import com.vis.business.skill.VisBusinessSkillSuggestionApply;
import com.vis.entities.VisEntitySkill;
import com.vis.entities.VisEntitySkillApproved;

/**
 * Second step of {@code /saveSkill <skill>} ({@code /salvarHabilidade}, since 2026-12-04): the synonyms typed by the
 * operator, separated by commas ({@code nenhum} for none), go with the skill to the engine of the approval of a skill
 * suggested by a user, {@link VisBusinessSkillSuggestionApply}: a new skill enters {@link VisEntitySkill} with them and
 * the last ranking, an existing one gets the ones it did not have, and the save of the skill puts it in the groups of
 * initials of the lookup, so the skill starts being recognized in the resumes. There is no request of a user, so
 * nobody is emailed, nothing leaves a pending entity and the daily limit of the users does not apply.
 *
 * <p>A synonym without 2 to 50 characters, or one already known as a skill or as a synonym of one (other than the ones
 * of this skill), is refused, and the synonyms are asked again ({@code invalidSynonyms}).
 */
public class VisSupportSaveSkillSave implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveSkillSave INSTANCE = new VisSupportSaveSkillSave();

	private VisSupportSaveSkillSave() {}

	/**
	 * Saves the skill with the synonyms.
	 * @param json the session, with {@code skill}, {@code currentSynonyms} and {@code typedValue}
	 * @return the session with the reply {@code saved}
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSynonyms}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		String skill = json.getAsString(VisEntitySkill.Fields.skill);
		CcpJsonRepresentation skillParameter = CcpOtherConstants.EMPTY_JSON.put(VisEntitySkill.Fields.skill, skill);
		List<String> currentSynonyms = json.getAsStringList(VisSupportSaveSkillMessageFields.currentSynonyms);
		boolean noSynonym = VisSupportSkillWords.isNoItem(typedValue);
		List<String> typedSynonyms = noSynonym ? new ArrayList<>() : VisSupportSkillWords.split(typedValue);
		boolean nothingTyped = typedSynonyms.isEmpty() && false == noSynonym;

		if(nothingTyped) {
			CcpJsonRepresentation sessionAskingAgain = VisSupportSkillConversation.reply(json, VisSupportSaveSkillMessages.askSynonyms, skillParameter);
			return VisSupportSaveSkillStatus.invalidSynonyms.throwException(sessionAskingAgain);
		}

		List<String> invalidSynonyms = VisSupportSkillWords.getWordsWithInvalidLength(typedSynonyms);
		boolean someInvalid = false == invalidSynonyms.isEmpty();

		if(someInvalid) {
			return askAgain(json, VisSupportSaveSkillMessages.invalidSynonyms, invalidSynonyms);
		}

		// the synonyms the skill already has, and the skill itself, are not new: they would be found as known words
		Stream<String> typedSynonymsStream = typedSynonyms.stream();
		Stream<String> newSynonymsStream = typedSynonymsStream.filter(synonym -> false == synonym.equals(skill) && false == currentSynonyms.contains(synonym));
		List<String> newSynonyms = newSynonymsStream.collect(Collectors.toList());
		List<String> knownSynonyms = VisSupportSkillWords.getKnownWords(newSynonyms);
		boolean someKnown = false == knownSynonyms.isEmpty();

		if(someKnown) {
			return askAgain(json, VisSupportSaveSkillMessages.synonymsAlreadyKnown, knownSynonyms);
		}

		CcpJsonRepresentation approvedSkill = CcpOtherConstants.EMPTY_JSON
				.put(VisEntitySkillApproved.Fields.skill, skill)
				.put(VisEntitySkillApproved.Fields.synonym, newSynonyms);
		VisBusinessSkillSuggestionApply.INSTANCE.execute(approvedSkill);

		List<String> allSynonyms = new ArrayList<>(currentSynonyms);
		allSynonyms.addAll(newSynonyms);
		String synonymNames = getSynonymNames(json, allSynonyms);
		CcpJsonRepresentation parameters = skillParameter.put(VisSupportSaveSkillMessageFields.synonymNames, synonymNames);
		CcpJsonRepresentation sessionWithReply = VisSupportSkillConversation.reply(json, VisSupportSaveSkillMessages.saved, parameters);
		return sessionWithReply;
	}

	/**
	 * Refuses the synonyms and asks them again.
	 * @param session the session
	 * @param message the reason of the refusal
	 * @param refusedSynonyms the synonyms refused
	 * @return never returns normally
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSynonyms}
	 */
	private static CcpJsonRepresentation askAgain(CcpJsonRepresentation session, VisSupportSaveSkillMessages message, List<String> refusedSynonyms) {
		String words = VisSupportSkillWords.join(refusedSynonyms);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON.put(VisSupportSaveSkillMessageFields.words, words);
		CcpJsonRepresentation sessionAskingAgain = VisSupportSkillConversation.reply(session, message, parameters);
		return VisSupportSaveSkillStatus.invalidSynonyms.throwException(sessionAskingAgain);
	}

	/**
	 * The synonyms shown to the operator: separated by commas, or the text of {@code noSynonym}.
	 * @param session the session, for the language
	 * @param synonyms the synonyms
	 * @return the text
	 */
	static String getSynonymNames(CcpJsonRepresentation session, List<String> synonyms) {
		boolean noSynonym = synonyms.isEmpty();

		if(noSynonym) {
			return VisSupportSkillConversation.getText(session, VisSupportSaveSkillMessages.noSynonym, CcpOtherConstants.EMPTY_JSON);
		}

		String synonymNames = VisSupportSkillWords.join(synonyms);
		return synonymNames;
	}
}
