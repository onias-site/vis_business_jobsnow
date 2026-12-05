package com.vis.business.bots.skill.parent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.bots.skill.VisSupportSkillConversation;
import com.vis.business.bots.skill.VisSupportSkillWords;
import com.vis.business.skill.VisBusinessSkillFixHierarchyItem;
import com.vis.entities.VisEntitySkill;
import com.vis.entities.VisEntitySkillFixHierarchyItemApproved;
import com.vis.json.fields.validation.VisSkillFixHierarchyTypes;

/**
 * Second step of {@code /changeSkillHierarchy <type> <parent>} ({@code /alterarHierarquiaDeHabilidades}, since
 * 2026-12-04): each skill typed by the operator, separated by commas, goes to the engine of an approved item of a
 * hierarchy fix requested by a user, {@link VisBusinessSkillFixHierarchyItem}: the implicit knowledge enters
 * ({@code add}) or leaves ({@code remove}) the {@code parent} of its record in {@link VisEntitySkill}, and the save of
 * the skill updates its groups of initials, so the implicit knowledge of the resumes follows the change. An association
 * of a skill without a record creates it, with the implicit knowledge as its parent, and the reply tells which ones were
 * created. There is no request of a user, so nobody is emailed, nothing leaves a pending entity and the daily limit of
 * the users does not apply.
 *
 * <p>The skills are asked again ({@code invalidSkills}) when one does not have from 2 to 50 characters or is the
 * implicit knowledge itself, when one has no record but is a synonym of another skill (the main name is the one with
 * parents), and, in a dissociation, when one has no record (there is no parent to take out).
 */
public class VisSupportChangeSkillHierarchyChange implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportChangeSkillHierarchyChange INSTANCE = new VisSupportChangeSkillHierarchyChange();

	private VisSupportChangeSkillHierarchyChange() {}

	/**
	 * Changes the parents of the skills.
	 * @param json the session, with {@code type}, {@code parent} and {@code typedValue}
	 * @return the session with the reply {@code changed}
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSkills}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		String parent = json.getAsString(VisEntitySkillFixHierarchyItemApproved.Fields.parent);
		VisSkillFixHierarchyTypes type = json.getAsEnum(VisEntitySkillFixHierarchyItemApproved.Fields.type, VisSkillFixHierarchyTypes.class);
		CcpJsonRepresentation parameters = VisSupportChangeSkillHierarchyAskSkills.getParameters(json, type, parent);
		List<String> skills = VisSupportSkillWords.split(typedValue);
		boolean noSkill = skills.isEmpty();

		if(noSkill) {
			CcpJsonRepresentation sessionAskingAgain = VisSupportSkillConversation.reply(json, VisSupportChangeSkillHierarchyMessages.askSkills, parameters);
			return VisSupportChangeSkillHierarchyStatus.invalidSkills.throwException(sessionAskingAgain);
		}

		Stream<String> skillsStream = skills.stream();
		Stream<String> invalidSkillsStream = skillsStream.filter(skill -> skill.equals(parent) || false == VisSupportSkillWords.hasValidLength(skill));
		List<String> invalidSkills = invalidSkillsStream.collect(Collectors.toList());
		boolean someInvalid = false == invalidSkills.isEmpty();

		if(someInvalid) {
			return askAgain(json, parameters, VisSupportChangeSkillHierarchyMessages.invalidSkills, invalidSkills);
		}

		List<CcpJsonRepresentation> skillRecords = VisSupportSkillWords.getSkillRecords(skills);
		Stream<CcpJsonRepresentation> skillRecordsStream = skillRecords.stream();
		Set<String> storedSkills = skillRecordsStream.map(skillRecord -> skillRecord.getAsString(VisEntitySkill.Fields.skill)).collect(Collectors.toSet());
		Stream<String> skillsToCheckStream = skills.stream();
		Stream<String> skillsWithoutRecordStream = skillsToCheckStream.filter(skill -> false == storedSkills.contains(skill));
		List<String> skillsWithoutRecord = skillsWithoutRecordStream.collect(Collectors.toList());
		List<String> synonymsOfOtherSkills = VisSupportSkillWords.getKnownWords(skillsWithoutRecord);
		boolean someSynonyms = false == synonymsOfOtherSkills.isEmpty();

		if(someSynonyms) {
			return askAgain(json, parameters, VisSupportChangeSkillHierarchyMessages.skillsKnownAsSynonyms, synonymsOfOtherSkills);
		}

		// the engine creates a skill without a record only when the type leaves it with a parent (an association)
		Set<String> parentsOfANewSkill = new LinkedHashSet<>();
		type.execute(parentsOfANewSkill, parent);
		boolean createsTheMissingSkills = false == parentsOfANewSkill.isEmpty();
		boolean someWithoutRecord = false == skillsWithoutRecord.isEmpty();

		if(someWithoutRecord && false == createsTheMissingSkills) {
			return askAgain(json, parameters, VisSupportChangeSkillHierarchyMessages.skillsNotFound, skillsWithoutRecord);
		}

		for (String skill : skills) {
			CcpJsonRepresentation item = CcpOtherConstants.EMPTY_JSON
					.put(VisEntitySkillFixHierarchyItemApproved.Fields.skill, skill)
					.put(VisEntitySkillFixHierarchyItemApproved.Fields.parent, parent)
					.put(VisEntitySkillFixHierarchyItemApproved.Fields.type, type.name());
			VisBusinessSkillFixHierarchyItem.INSTANCE.execute(item);
		}

		String skillNames = VisSupportSkillWords.join(skills);
		CcpJsonRepresentation changedParameters = parameters.put(VisSupportChangeSkillHierarchyMessageFields.skillNames, skillNames);
		String changed = VisSupportSkillConversation.getText(json, VisSupportChangeSkillHierarchyMessages.changed, changedParameters);

		if(false == someWithoutRecord) {
			return VisSupportSkillConversation.reply(json, changed);
		}

		String createdSkills = VisSupportSkillWords.join(skillsWithoutRecord);
		CcpJsonRepresentation createdParameters = CcpOtherConstants.EMPTY_JSON.put(VisSupportChangeSkillHierarchyMessageFields.words, createdSkills);
		String created = VisSupportSkillConversation.getText(json, VisSupportChangeSkillHierarchyMessages.skillsCreated, createdParameters);
		String changedWithTheCreated = changed + created;
		CcpJsonRepresentation sessionWithReply = VisSupportSkillConversation.reply(json, changedWithTheCreated);
		return sessionWithReply;
	}

	/**
	 * Refuses the skills and asks them again.
	 * @param session the session
	 * @param parameters the parameters common to the texts
	 * @param message the reason of the refusal
	 * @param refusedSkills the skills refused
	 * @return never returns normally
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidSkills}
	 */
	private static CcpJsonRepresentation askAgain(CcpJsonRepresentation session, CcpJsonRepresentation parameters, VisSupportChangeSkillHierarchyMessages message, List<String> refusedSkills) {
		String words = VisSupportSkillWords.join(refusedSkills);
		CcpJsonRepresentation parametersWithTheWords = parameters.put(VisSupportChangeSkillHierarchyMessageFields.words, words);
		CcpJsonRepresentation sessionAskingAgain = VisSupportSkillConversation.reply(session, message, parametersWithTheWords);
		return VisSupportChangeSkillHierarchyStatus.invalidSkills.throwException(sessionAskingAgain);
	}
}
