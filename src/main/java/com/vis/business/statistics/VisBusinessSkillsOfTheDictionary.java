package com.vis.business.statistics;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.skill.VisSkillDictionary;
import com.vis.business.telegram.VisSkillWordsInMemory;

/**
 * Every skill of the dictionary, in alphabetical order (since 2026-12-02): the options of the autocomplete of the panel
 * of the evolution of the skills. Read from the dictionary kept in memory ({@link VisSkillDictionary}, one read by id, and
 * the skills again only when its version changes), so no query runs (OQL). Takes no input.
 */
public class VisBusinessSkillsOfTheDictionary implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The skills. */
		skills,
	}

	/** The single instance. */
	public static final VisBusinessSkillsOfTheDictionary INSTANCE = new VisBusinessSkillsOfTheDictionary();

	private VisBusinessSkillsOfTheDictionary() {}

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Reads the skills.
	 * @param json not used
	 * @return {@code skills}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		VisSkillWordsInMemory words = VisSkillDictionary.getWords();
		List<String> skills = words.getSkills();
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(Fields.skills, skills);
		return response;
	}
}
