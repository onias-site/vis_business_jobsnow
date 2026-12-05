package com.vis.business.bots.skill.parent;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * Placeholders of the {@link VisSupportChangeSkillHierarchyMessages} templates that are not fields of the hierarchy fix.
 */
public enum VisSupportChangeSkillHierarchyMessageFields implements CcpJsonFieldName {
	/** How the type is written in the language of the session: association or dissociation. */
	typeDescription,
	/** The skills changed, separated by commas. */
	skillNames,
	/** The words refused or created, separated by commas. */
	words,
}
