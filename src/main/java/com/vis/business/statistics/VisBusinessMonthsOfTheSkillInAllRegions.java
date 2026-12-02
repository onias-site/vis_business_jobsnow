package com.vis.business.statistics;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.jn.entities.JnEntityGrouper;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityStatisSkillAllRegions;
import com.vis.entities.VisEntityStatisSkillLineChart;
import com.vis.json.fields.validation.VisJsonSkillStatisticsFields;

/**
 * The months of a skill in every region and seniority (since 2026-12-02), each one as a JSON text with its {@code year},
 * {@code month} and {@code total}: a line of the panel of the evolution of the skills, one read by id (OQL) of the group
 * of {@link VisEntityStatisSkillAllRegions}. With no position, the list is empty.
 */
public class VisBusinessMonthsOfTheSkillInAllRegions implements CcpBusiness {

	/** The input and the output of this business, with the validation rules of the input. */
	public static enum Fields implements CcpJsonFieldName {
		/** The skill. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonSkillStatisticsFields.class)
		@CcpJsonFieldValidatorRequired
		skill,

		/** The months of the skill. */
		months,
	}

	/** The single instance. */
	public static final VisBusinessMonthsOfTheSkillInAllRegions INSTANCE = new VisBusinessMonthsOfTheSkillInAllRegions();

	private VisBusinessMonthsOfTheSkillInAllRegions() {}

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Reads the months.
	 * @param json the skill, in any case
	 * @return {@code skill} (in upper case) and {@code months}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String skill = json.getAsString(Fields.skill);
		String upperCaseSkill = skill.toUpperCase();
		CcpJsonRepresentation key = CcpOtherConstants.EMPTY_JSON.put(VisEntityStatisSkillAllRegions.Fields.skill, upperCaseSkill);
		String parentId = VisEntityStatisSkillAllRegions.ENTITY.calculateId(key);
		CcpEntityMetaData parentDetails = VisEntityStatisSkillAllRegions.ENTITY.getEntityMetaData();
		CcpEntityMetaData lineChartDetails = VisEntityStatisSkillLineChart.ENTITY.getEntityMetaData();
		CcpJsonRepresentation group = JnGroupers.getGroup(false, parentDetails.entityName, lineChartDetails.entityName, parentId);
		List<String> months = group.getAsStringList(JnEntityGrouper.Fields.child);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(Fields.skill, upperCaseSkill).put(Fields.months, months);
		return response;
	}
}
