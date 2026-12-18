package com.vis.json.fields.validation;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.validations.global.interfaces.CcpJsonValidator;
import com.vis.business.job.posting.VisBusinessClassifyTheAreaOfTheJobPosting;

/**
 * Class-level rule of the position filled in the screen (since 2026-12-17, the user's choice): the area of technology
 * ({@code resumeType} 1) is allowed only when the search of skills of the text ({@code skills/fromText}) finds in the
 * {@code description} more than {@value VisBusinessClassifyTheAreaOfTheJobPosting#MOST_SKILLS_OF_ANOTHER_AREA} skills of
 * {@code vis_skill}, the same limit that classifies the job postings of {@code /salvarVaga}
 * ({@link VisBusinessClassifyTheAreaOfTheJobPosting}). Born from two positions of a bakery saved as technology.
 */
public class VisJsonValidatorPositionTechnologyNeedsSkills implements CcpJsonValidator {
	/** The single instance: the class keeps no state. */
	public final static VisJsonValidatorPositionTechnologyNeedsSkills INSTANCE = new VisJsonValidatorPositionTechnologyNeedsSkills();

	/** The area of technology. */
	static final int TECHNOLOGY = 1;

	/** The fields read by the rule. */
	enum Fields implements CcpJsonFieldName {
		resumeType, description
	}

	private VisJsonValidatorPositionTechnologyNeedsSkills() {}

	/**
	 * Tells whether the position is of technology with too few skills in its description.
	 * @param json the position
	 * @param clazz the validation class
	 * @return {@code true} when the area of technology is not allowed
	 */
	public boolean hasError(CcpJsonRepresentation json, Class<?> clazz) {
		boolean incomplete = false == json.containsAllFields(Fields.resumeType, Fields.description);

		if(incomplete) {
			return false;
		}

		Integer resumeType = json.getAsIntegerNumber(Fields.resumeType);
		boolean anotherArea = resumeType != TECHNOLOGY;

		if(anotherArea) {
			return false;
		}

		String description = json.getAsString(Fields.description);
		int skills = VisBusinessClassifyTheAreaOfTheJobPosting.countSkills(description);
		boolean fewSkills = skills <= VisBusinessClassifyTheAreaOfTheJobPosting.MOST_SKILLS_OF_ANOTHER_AREA;
		return fewSkills;
	}

	/**
	 * Describes the refused area.
	 * @param json the position
	 * @param clazz the validation class
	 * @return the message
	 */
	public Object getErrorMessage(CcpJsonRepresentation json, Class<?> clazz) {
		return "The resumeType 1 (technology) requires more than " + VisBusinessClassifyTheAreaOfTheJobPosting.MOST_SKILLS_OF_ANOTHER_AREA
				+ " skills found in the description";
	}

	/**
	 * The refused area does not stop the other rules of the class.
	 * @param json the position
	 * @param clazz the validation class
	 * @return {@code false}
	 */
	public boolean isCriticalValidation(CcpJsonRepresentation json, Class<?> clazz) {
		return false;
	}

	/**
	 * Explains the rule.
	 * @param clazz the validation class
	 * @return the explanation
	 */
	public Object getRuleExplanation(Class<?> clazz) {
		return "A position of technology (resumeType 1) needs more than " + VisBusinessClassifyTheAreaOfTheJobPosting.MOST_SKILLS_OF_ANOTHER_AREA
				+ " skills of the dictionary found in its description by the search of skills of the text (skills/fromText); "
				+ "a position with fewer skills belongs to another area.";
	}
}
