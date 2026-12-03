package com.vis.business.recruiter.resumes;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.fields.validation.CcpJsonCommonsFields;
import com.jn.utils.JnLanguage;
import com.vis.business.position.VisBusinessFiltersOfThePosition;
import com.vis.entities.VisEntityResume;
import com.vis.json.fields.validation.VisPositionSkillCategories;

/**
 * Puts in each row of the e-mail of the resumes of a position the optional requirements of the position (its desired
 * skills, {@code shouldSkills}) that the resume has and the ones it has not (since 2026-12-02): "Requisitos opcionais
 * encontrados: ..." and "Requisitos opcionais não encontrados: ...", each line only when it has some skill. A resume
 * has a skill when the candidate wrote it or when it is above one they wrote in the hierarchy, as in the order of the
 * position by the desired skills ({@code VisPositionSortFieldTypes.shouldSkillsTotal}). A position with no desired
 * skill leaves the rows as they came.
 * <p>
 * Receives the position as stored ({@code position}) and the rows, each one with its {@code sortValues}
 * ({@code resumes}); gives back the rows with {@code desiredSkillLines} ({@code resumes}).
 */
public class VisBusinessPutDesiredSkillLines implements CcpBusiness {

	/** The input and the output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The position, as stored. */
		position,
		/** The rows; the output: the same rows with their lines of the desired skills. */
		resumes,
		/** The language of the lines. */
		language,
	}

	/** The texts of this class. */
	static enum Constants implements CcpJsonFieldName {
		SEPARATOR { public String getValue() { return ", "; } },
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPutDesiredSkillLines INSTANCE = new VisBusinessPutDesiredSkillLines();

	private VisBusinessPutDesiredSkillLines() {}

	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation position = json.getInnerJson(Fields.position);
		List<CcpJsonRepresentation> rows = json.getAsJsonList(Fields.resumes);
		Set<String> desiredSkills = VisBusinessFiltersOfThePosition.getSkills(position, VisPositionSkillCategories.shouldSkills);
		boolean noDesiredSkill = desiredSkills.isEmpty();
		if(noDesiredSkill) {
			return json;
		}
		String languageName = json.getAsString(Fields.language);
		JnLanguage language = JnLanguage.valueOf(languageName);
		List<CcpJsonRepresentation> rowsWithLines = new ArrayList<>();
		for (CcpJsonRepresentation row : rows) {
			List<String> lines = getLines(row, desiredSkills, language);
			CcpJsonRepresentation rowWithLines = row.put(VisRecruiterResumesFields.desiredSkillLines, lines);
			rowsWithLines.add(rowWithLines);
		}
		CcpJsonRepresentation response = json.put(Fields.resumes, rowsWithLines);
		return response;
	}

	private static List<String> getLines(CcpJsonRepresentation row, Set<String> desiredSkills, JnLanguage language) {
		Set<String> resumeSkills = getResumeSkills(row);
		List<String> found = new ArrayList<>();
		List<String> notFound = new ArrayList<>();
		for (String desiredSkill : desiredSkills) {
			boolean has = resumeSkills.contains(desiredSkill);
			List<String> target = has ? found : notFound;
			target.add(desiredSkill);
		}
		List<String> lines = new ArrayList<>();
		addLine(lines, found, VisRecruiterResumesTexts.desiredSkillsFound, language);
		addLine(lines, notFound, VisRecruiterResumesTexts.desiredSkillsNotFound, language);
		return lines;
	}

	// the skills the candidate wrote and the ones above them in the hierarchy, as kept by the sortValues of the row
	private static Set<String> getResumeSkills(CcpJsonRepresentation row) {
		CcpJsonRepresentation sortValues = row.getInnerJson(VisRecruiterResumesFields.sortValues);
		List<String> writtenSkills = sortValues.getAsStringList(VisEntityResume.Fields.skill);
		List<String> parentSkills = sortValues.getAsStringList(VisBusinessResumeSortValues.Fields.parentSkill);
		Set<String> resumeSkills = new LinkedHashSet<>(writtenSkills);
		resumeSkills.addAll(parentSkills);
		return resumeSkills;
	}

	private static void addLine(List<String> lines, List<String> skills, VisRecruiterResumesTexts text, JnLanguage language) {
		boolean noSkill = skills.isEmpty();
		if(noSkill) {
			return;
		}
		String separator = Constants.SEPARATOR.getValue();
		String skillsText = String.join(separator, skills);
		CcpJsonRepresentation values = CcpOtherConstants.EMPTY_JSON.put(CcpJsonCommonsFields.value, skillsText);
		String line = text.getMessage(language, values);
		lines.add(line);
	}
}
