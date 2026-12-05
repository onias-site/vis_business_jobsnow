package com.vis.business.bots.skill.parent;

import java.util.Arrays;
import java.util.stream.Stream;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.skill.VisSupportSkillConversation;
import com.vis.business.bots.skill.VisSupportSkillWords;
import com.vis.entities.VisEntitySkillFixHierarchyItemApproved;
import com.vis.json.fields.validation.VisSkillFixHierarchyTypes;

/**
 * First step of {@code /changeSkillHierarchy <type> <parent>} ({@code /alterarHierarquiaDeHabilidades}, since
 * 2026-12-04): the type ({@code add} associates the skills with the implicit knowledge, {@code remove} dissociates them)
 * and the implicit knowledge, in upper case, that may have spaces (it is the last parameter). Asks the skills. A type
 * other than {@code add} or {@code remove}, or an implicit knowledge without 2 to 50 characters, ends the session with
 * how to type the command ({@code invalidCommand}).
 */
public class VisSupportChangeSkillHierarchyAskSkills implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportChangeSkillHierarchyAskSkills INSTANCE = new VisSupportChangeSkillHierarchyAskSkills();

	private VisSupportChangeSkillHierarchyAskSkills() {}

	/**
	 * Asks the skills.
	 * @param json the session, with {@code type} and {@code parent}
	 * @return the session with the type and the implicit knowledge normalized and the question
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidCommand}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedType = json.getAsString(VisEntitySkillFixHierarchyItemApproved.Fields.type);
		String trimmedType = typedType.trim();
		String typeName = trimmedType.toLowerCase();
		String typedParent = json.getAsString(VisEntitySkillFixHierarchyItemApproved.Fields.parent);
		String parent = VisSupportSkillWords.normalize(typedParent);
		VisSkillFixHierarchyTypes[] types = VisSkillFixHierarchyTypes.values();
		Stream<VisSkillFixHierarchyTypes> typesStream = Arrays.stream(types);
		boolean knownType = typesStream.anyMatch(type -> type.name().equals(typeName));
		boolean validCommand = knownType && VisSupportSkillWords.hasValidLength(parent);

		if(false == validCommand) {
			CcpJsonRepresentation sessionWithReply = VisSupportSkillConversation.reply(json, VisSupportChangeSkillHierarchyMessages.invalidCommand, CcpOtherConstants.EMPTY_JSON);
			return VisSupportChangeSkillHierarchyStatus.invalidCommand.throwException(sessionWithReply);
		}

		VisSkillFixHierarchyTypes type = VisSkillFixHierarchyTypes.valueOf(typeName);
		CcpJsonRepresentation sessionWithType = json.put(VisEntitySkillFixHierarchyItemApproved.Fields.type, typeName);
		CcpJsonRepresentation sessionWithParent = sessionWithType.put(VisEntitySkillFixHierarchyItemApproved.Fields.parent, parent);
		CcpJsonRepresentation parameters = getParameters(sessionWithParent, type, parent);
		CcpJsonRepresentation sessionAskingTheSkills = VisSupportSkillConversation.reply(sessionWithParent, VisSupportChangeSkillHierarchyMessages.askSkills, parameters);
		return sessionAskingTheSkills;
	}

	/**
	 * The parameters common to the texts of the command: the implicit knowledge and how the type is written in the
	 * language of the session.
	 * @param session the session
	 * @param type the type
	 * @param parent the implicit knowledge
	 * @return the parameters
	 */
	static CcpJsonRepresentation getParameters(CcpJsonRepresentation session, VisSkillFixHierarchyTypes type, String parent) {
		JnLanguage language = VisSupportSkillConversation.getLanguage(session);
		String typeDescription = type.getDescription(language);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(VisEntitySkillFixHierarchyItemApproved.Fields.parent, parent)
				.put(VisSupportChangeSkillHierarchyMessageFields.typeDescription, typeDescription);
		return parameters;
	}
}
