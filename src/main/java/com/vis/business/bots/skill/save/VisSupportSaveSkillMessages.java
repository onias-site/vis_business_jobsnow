package com.vis.business.bots.skill.save;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code saveSkill} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntitySkillPending} (through {@link VisSupportSaveSkillBotConfiguration}). The placeholders are
 * {@code {skill}} and the fields of {@link VisSupportSaveSkillMessageFields}.
 */
public enum VisSupportSaveSkillMessages implements JnSystemMessage {
	/** The skill typed with the command does not have from 2 to 50 characters: how to type the command. */
	invalidSkill,
	/** The skill typed with the command is a synonym of another skill: {@code {skill}}. */
	skillKnownAsSynonym,
	/** Asks the synonyms of a new skill: {@code {skill}}. */
	askSynonyms,
	/** Asks the synonyms to add to a skill that already exists: {@code {skill}} and {@code {synonymNames}}. */
	askMoreSynonyms,
	/** Some synonyms do not have from 2 to 50 characters: {@code {words}}. */
	invalidSynonyms,
	/** Some synonyms are already known as a skill or as a synonym of one: {@code {words}}. */
	synonymsAlreadyKnown,
	/** How a skill without synonyms is shown in {@code {synonymNames}}. */
	noSynonym,
	/** The skill was saved: {@code {skill}} and {@code {synonymNames}}. */
	saved,
	;
}
