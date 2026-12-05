package com.vis.business.bots.skill.save;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * Placeholders of the {@link VisSupportSaveSkillMessages} templates that are not fields of the skill, and the field of
 * the session that keeps the synonyms the skill already had.
 */
public enum VisSupportSaveSkillMessageFields implements CcpJsonFieldName {
	/** The synonyms of the skill, separated by commas. */
	synonymNames,
	/** The words refused, separated by commas. */
	words,
	/** The synonyms the skill already had when the command was typed, kept in the session. */
	currentSynonyms,
}
