package com.vis.services;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNestedJson;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.services.JnService;
import com.vis.business.job.posting.VisBusinessCompareTheJobPostingWithTheResume;
import com.vis.business.skill.VisBusinessPutTheBroadSkills;
import com.vis.business.skill.VisSkillDictionary;
import com.vis.business.telegram.VisSkillWordsInMemory;
import com.vis.json.fields.validation.VisJsonCommonsFields;

/** Fields of the skills services. */
enum Fields implements CcpJsonFieldName{
	/** The {@code text} field. */
	text,
	/** The {@code excludedSkill} field. */
	excludedSkill,
	/** The {@code label} field. */
	label, 
	/** The {@code discardedSkills} field. */
	discardedSkills,
	/** The {@code isPieceOfOtherWord} field. */
	isPieceOfOtherWord,
	/** The {@code associated} field. */
	associated,
	/** The {@code isPieceOfOtherSkill} field. */
	isPieceOfOtherSkill, 
	/** The {@code skillAlreadyAdded} field. */
	skillAlreadyAdded 
}

/**
 * Service for skill operations: extraction of skills from free text.
 * Holds the richest logic of the skills module. The hierarchy fix lives in
 * {@link VisServiceSkillFixHierarchy} and the skill suggestions in {@link VisServiceSkillSuggestion}.
 */
public enum VisServiceSkills implements JnService {
	
	/**
	 * Finds the known skills in a free text (upper case): words of 7 characters or more are found anywhere, unless they are
	 * part of a longer skill found; shorter words only as whole words. Excluded skills are ignored, and each skill is kept
	 * once (the shortest label). The discarded ones come back with the reason. The known words come from the groups of
	 * the dictionary of skills kept in memory ({@link VisSkillDictionary}, renewed by version), each skill with its synonyms.
	 */
	GetSkillsFromText{

		/**
		 * Finds the skills of the text.
		 * @param json {@code text} and the {@code excludedSkill} list
		 * @return {@code skill} (the chosen skills), {@code discardedSkills}, {@code excludedSkill} and {@code broadSkill}
		 * (the terms too broad, each one with the skills below it: {@link VisBusinessPutTheBroadSkills})
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			VisSkillWordsInMemory words = VisSkillDictionary.getWords();
			CcpJsonRepresentation skillsOfTheText = VisSkillsInText.find(json, words);
			// the terms too broad of the text (backend with no skill below it), for the screen of the position
			VisBusinessPutTheBroadSkills putTheBroadSkills = new VisBusinessPutTheBroadSkills(words);
			CcpJsonRepresentation withTheBroadSkills = putTheBroadSkills.execute(skillsOfTheText);
			return withTheBroadSkills;
		}
	},
	/**
	 * Why the candidate sees a job posting of the tab "Vagas do linkedin" (since 2026-12-02): the skills of the text of the
	 * job posting the resume has and the ones it lacks ({@link VisBusinessCompareTheJobPostingWithTheResume}).
	 */
	CompareTheJobPostingWithTheResume{

		/**
		 * Crosses the skills of the text with the skills of the resume.
		 * @param json {@code text} and {@code resumeSkills}
		 * @return {@code commonSkills} and {@code missingSkills}
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessCompareTheJobPostingWithTheResume.INSTANCE.execute(json);
			return response;
		}

		/**
		 * Validates the input with the fields of the business.
		 * @return the validation class
		 */
		public Class<?> getJsonValidationClass() {
			return VisBusinessCompareTheJobPostingWithTheResume.Fields.class;
		}
	}
	;

}

	/** Input rules of {@link VisServiceSkills#GetSkillsFromText}. */
	enum GetSkillsFromText implements CcpJsonFieldName{
		/** The {@code text} field: required, text. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(maxLength = 5_000_000, allowsEmptyString = true)
		text,
		/** The {@code excludedSkill} field: list, nested JSON. */
		@CcpJsonFieldValidatorArray
		@CcpJsonFieldTypeNestedJson(jsonValidation = ExcludedSkillFields.class)
		excludedSkill
	}
	
	
	/** Rules of an excluded skill. */
	enum ExcludedSkillFields implements CcpJsonFieldName{
		
		/** The {@code skill} field: validated as in {@code VisJsonCommonsFields}, required. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		skill, 

		/** The {@code word} field: validated as in {@code VisJsonCommonsFields}, required. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		word 
	
	}
