package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.fields.validation.CcpJsonCommonsFields;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.vis.business.skill.VisSkillDictionary;
import com.vis.business.telegram.VisSkillWordsInMemory;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.services.VisServiceSkills;

/**
 * Why the candidate sees a job posting of the tab "Vagas do linkedin" of "Meus dados → Minhas vagas" (since 2026-12-02,
 * the link "Porque vejo esta vaga"): the text of the job posting goes to the same search of skills of
 * {@code skills/fromText} ({@link VisBusinessFindTheSkillsOfTheJobPosting} does the same before the save of the job
 * posting), and each skill found is crossed with the skills of the resume the screen sends (its own and the implicit
 * ones). A skill of the text the resume has is in common; one it lacks is missing, unless the resume has one of its
 * parents, which is then in common, because the search of the job posting crosses the parents too and found the resume
 * by it. The names are compared without the suffix {@code 123}, the case and the spaces of the ends, the way the screen
 * keeps them. No record is read: the skills are in memory ({@link VisSkillDictionary}) and the resume comes from the
 * screen, so the route needs no session (OQL).
 */
public class VisBusinessCompareTheJobPostingWithTheResume implements CcpBusiness {

	/** The input of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The text of the job posting, as it was published. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(maxLength = 100_000, allowsEmptyString = true)
		text,
		/** The names of the skills of the resume: its own and the implicit ones. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldValidatorArray(maxSize = 1_000)
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 100)
		resumeSkills,
	}

	/** The output of the business. */
	public static enum ResponseFields implements CcpJsonFieldName {
		/** The skills of the job posting the resume has, in the order they were found. */
		commonSkills,
		/** The skills of the job posting the resume lacks, in the order they were found. */
		missingSkills,
	}

	/** The texts of the comparison of the names. */
	static enum Texts implements CcpJsonFieldName {
		/** The suffix some names keep so as not to be found in the texts. */
		HIDDEN_SKILL_SUFFIX {
			public String getValue() {
				return "123";
			}
		},
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessCompareTheJobPostingWithTheResume INSTANCE = new VisBusinessCompareTheJobPostingWithTheResume();

	private VisBusinessCompareTheJobPostingWithTheResume() {}

	/**
	 * Crosses the skills of the text with the skills of the resume.
	 * @param json the text and the skills of the resume
	 * @return the skills in common and the missing ones
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String text = json.getAsString(Fields.text);
		List<String> resumeSkills = json.getAsStringList(Fields.resumeSkills);
		Set<String> resumeKeys = new LinkedHashSet<>();
		for (String resumeSkill : resumeSkills) {
			String resumeKey = skillKey(resumeSkill);
			resumeKeys.add(resumeKey);
		}
		CcpJsonRepresentation searchInput = CcpOtherConstants.EMPTY_JSON.put(CcpJsonCommonsFields.text, text);
		CcpJsonRepresentation skillsOfTheText = VisServiceSkills.GetSkillsFromText.execute(searchInput);
		List<CcpJsonRepresentation> foundSkills = skillsOfTheText.getAsJsonList(VisJsonCommonsFields.skill);
		VisSkillWordsInMemory words = VisSkillDictionary.getWords();
		Set<String> commonSkills = new LinkedHashSet<>();
		Set<String> missingSkills = new LinkedHashSet<>();
		for (CcpJsonRepresentation foundSkill : foundSkills) {
			String skillName = foundSkill.getAsString(VisJsonCommonsFields.skill);
			String foundKey = skillKey(skillName);
			String shownName = shownName(skillName);
			boolean resumeHasTheSkill = resumeKeys.contains(foundKey);

			if(resumeHasTheSkill) {
				commonSkills.add(shownName);
				continue;
			}

			missingSkills.add(shownName);
			List<String> parents = foundSkill.getAsStringList(VisJsonCommonsFields.parent);
			List<String> parentsOfTheResume = parentsOfTheResume(parents, resumeKeys, words);
			commonSkills.addAll(parentsOfTheResume);
		}
		missingSkills.removeAll(commonSkills);
		List<String> commonSkillList = new ArrayList<>(commonSkills);
		List<String> missingSkillList = new ArrayList<>(missingSkills);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
				.put(ResponseFields.commonSkills, commonSkillList)
				.put(ResponseFields.missingSkills, missingSkillList);
		return response;
	}

	/**
	 * The parents of a skill of the text that the resume has and the dictionary knows as skills of their own (the same
	 * filter of {@link VisBusinessFindTheSkillsOfTheJobPosting}).
	 * @param parents the parents of the skill
	 * @param resumeKeys the skills of the resume, compared as {@link #skillKey(String)}
	 * @param words the dictionary of skills
	 * @return the names of the parents, as shown
	 */
	private static List<String> parentsOfTheResume(List<String> parents, Set<String> resumeKeys, VisSkillWordsInMemory words) {
		List<String> parentsOfTheResume = new ArrayList<>();
		for (String parent : parents) {
			boolean unknown = false == words.hasTheSkill(parent);

			if(unknown) {
				continue;
			}

			String parentKey = skillKey(parent);
			boolean resumeLacksTheParent = false == resumeKeys.contains(parentKey);

			if(resumeLacksTheParent) {
				continue;
			}

			String shownName = shownName(parent);
			parentsOfTheResume.add(shownName);
		}
		return parentsOfTheResume;
	}

	/**
	 * The name as the comparison sees it, the same rule of the screen: no suffix {@code 123}, no spaces at the ends, lower case.
	 * @param skill the name of the skill
	 * @return the key of the skill
	 */
	private static String skillKey(String skill) {
		String shownName = shownName(skill);
		String skillKey = shownName.toLowerCase();
		return skillKey;
	}

	/**
	 * The name as the candidate reads it: no suffix {@code 123} and no spaces at the ends.
	 * @param skill the name of the skill
	 * @return the name shown
	 */
	private static String shownName(String skill) {
		String trimmedSkill = skill.trim();
		String suffix = Texts.HIDDEN_SKILL_SUFFIX.getValue();
		boolean withoutSuffix = false == trimmedSkill.endsWith(suffix);

		if(withoutSuffix) {
			return trimmedSkill;
		}

		int nameLength = trimmedSkill.length() - suffix.length();
		String nameWithoutSuffix = trimmedSkill.substring(0, nameLength);
		String shownName = nameWithoutSuffix.trim();
		return shownName;
	}
}
