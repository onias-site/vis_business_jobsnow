package com.vis.business.statistics;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.entities.JnEntityGrouper;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityStatisSkillHistory;
import com.vis.entities.VisEntityStatisSkillLineChart;

/**
 * The skills the positions of Telegram named the most in the whole history of the system (since 2026-12-04), each one as
 * a JSON text with its {@code skill} and {@code total}, the most frequent first: the skills that the panel of the evolution
 * of the skills shows when it opens. One read by id (OQL) of the group of {@link VisEntityStatisSkillHistory}, already in
 * order. With no position, the list is empty. Takes no input.
 */
public class VisBusinessTopSkillsOfTheHistory implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The skills, the most frequent first. */
		skills,
	}

	/** How many skills the answer has at most. */
	public static final int TOP = 10;

	/** The single instance. */
	public static final VisBusinessTopSkillsOfTheHistory INSTANCE = new VisBusinessTopSkillsOfTheHistory();

	private VisBusinessTopSkillsOfTheHistory() {}

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Reads the skills.
	 * @param json not used
	 * @return {@code skills}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String source = VisEntityStatisSkillHistory.Sources.telegram.getValue();
		CcpJsonRepresentation key = CcpOtherConstants.EMPTY_JSON.put(VisEntityStatisSkillHistory.Fields.source, source);
		String parentId = VisEntityStatisSkillHistory.ENTITY.calculateId(key);
		CcpEntityMetaData parentDetails = VisEntityStatisSkillHistory.ENTITY.getEntityMetaData();
		CcpEntityMetaData lineChartDetails = VisEntityStatisSkillLineChart.ENTITY.getEntityMetaData();
		CcpJsonRepresentation group = JnGroupers.getGroup(false, parentDetails.entityName, lineChartDetails.entityName, parentId);
		List<String> allSkills = group.getAsStringList(JnEntityGrouper.Fields.child);
		int allSkillsCount = allSkills.size();
		int topCount = Math.min(TOP, allSkillsCount);
		List<String> topSkills = allSkills.subList(0, topCount);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(Fields.skills, topSkills);
		return response;
	}
}
