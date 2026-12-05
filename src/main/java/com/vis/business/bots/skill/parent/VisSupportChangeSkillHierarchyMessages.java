package com.vis.business.bots.skill.parent;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code changeSkillHierarchy} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntitySkillFixHierarchyPending} (through {@link VisSupportChangeSkillHierarchyBotConfiguration}). The
 * placeholders are {@code {parent}} and the fields of {@link VisSupportChangeSkillHierarchyMessageFields}.
 */
public enum VisSupportChangeSkillHierarchyMessages implements JnSystemMessage {
	/** The type or the implicit knowledge typed with the command is invalid: how to type the command. */
	invalidCommand,
	/** Asks the skills: {@code {typeDescription}} and {@code {parent}}. */
	askSkills,
	/** Some skills do not have from 2 to 50 characters or are the implicit knowledge itself: {@code {words}} and {@code {parent}}. */
	invalidSkills,
	/** Some skills are synonyms of other skills: {@code {words}}. */
	skillsKnownAsSynonyms,
	/** In a dissociation, some skills have no record: {@code {words}}. */
	skillsNotFound,
	/** The change was made: {@code {typeDescription}}, {@code {skillNames}} and {@code {parent}}. */
	changed,
	/** Added to {@code changed} when an association created skills that had no record: {@code {words}}. */
	skillsCreated,
	;
}
