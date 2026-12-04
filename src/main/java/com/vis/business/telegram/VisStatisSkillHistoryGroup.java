package com.vis.business.telegram;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityStatisSkillHistory;
import com.vis.entities.VisEntityStatisSkillLineChart;
import com.vis.entities.VisEntityTelegramPosition;

/**
 * The group of {@link VisEntityStatisSkillHistory} of the positions of Telegram: every skill with the sum of the totals of
 * all its points of {@link VisEntityStatisSkillLineChart}, whatever their month, region and seniority. A position has each
 * of its skills once, so the total counts each position once per skill. The children go the most frequent skill first,
 * a tie by the name of the skill, each one a JSON text with {@code skill} and {@code total}.
 *
 * <p>Since 2026-12-04 the same parent has a second group, whose child name is {@link VisEntityTelegramPosition}: its only
 * child is the JSON text of the counters, {@code {skill: total}}, the format of the charts of the screen Curiosities
 * ({@code JnBusinessGetGrouperCharts}), which read it by id.
 */
public class VisStatisSkillHistoryGroup {

	/** The total of each skill, by name. */
	private final Map<String, Integer> totalBySkill;

	/**
	 * Sums the points of the line charts.
	 * @param lineCharts the points, each one with {@code skill} and {@code total}
	 */
	public VisStatisSkillHistoryGroup(Collection<CcpJsonRepresentation> lineCharts) {
		Map<String, Integer> totals = new TreeMap<>();
		for (CcpJsonRepresentation lineChart : lineCharts) {
			String skill = lineChart.getAsString(VisEntityStatisSkillLineChart.Fields.skill);
			Integer total = lineChart.getAsIntegerNumber(VisEntityStatisSkillLineChart.Fields.total);
			totals.merge(skill, total, Integer::sum);
		}
		this.totalBySkill = totals;
	}

	/**
	 * How many skills the group has.
	 * @return the number of skills
	 */
	public int getSkillsCount() {
		int skillsCount = this.totalBySkill.size();
		return skillsCount;
	}

	/**
	 * The bulk items that write the groups as a whole: the ranking and the counters.
	 * @return two items
	 */
	public List<CcpBulkItem> getItems() {
		String source = VisEntityStatisSkillHistory.Sources.telegram.getValue();
		CcpJsonRepresentation parentJson = CcpOtherConstants.EMPTY_JSON.put(VisEntityStatisSkillHistory.Fields.source, source);
		String parentId = VisEntityStatisSkillHistory.ENTITY.calculateId(parentJson);
		List<String> children = this.getChildren();
		Map<String, CcpJsonRepresentation> parentJsonByParentId = Map.of(parentId, parentJson);
		Map<String, List<String>> childrenByParentId = Map.of(parentId, children);
		CcpEntityMetaData parentDetails = VisEntityStatisSkillHistory.ENTITY.getEntityMetaData();
		CcpEntityMetaData lineChartDetails = VisEntityStatisSkillLineChart.ENTITY.getEntityMetaData();
		List<CcpBulkItem> rankingItems = JnGroupers.getItemsToCreateGroups(parentDetails.entityName, lineChartDetails.entityName, parentJsonByParentId, childrenByParentId);
		CcpJsonRepresentation counters = CcpOtherConstants.EMPTY_JSON;
		Set<String> skills = this.totalBySkill.keySet();
		for (String skill : skills) {
			Integer total = this.totalBySkill.get(skill);
			CcpFieldName skillField = new CcpFieldName(skill);
			counters = counters.put(skillField, total);
		}
		String countersText = counters.asUgglyJson();
		List<String> countersChildren = List.of(countersText);
		Map<String, List<String>> countersByParentId = Map.of(parentId, countersChildren);
		CcpEntityMetaData positionDetails = VisEntityTelegramPosition.ENTITY.getEntityMetaData();
		List<CcpBulkItem> countersItems = JnGroupers.getItemsToCreateGroups(parentDetails.entityName, positionDetails.entityName, parentJsonByParentId, countersByParentId);
		List<CcpBulkItem> items = new ArrayList<>(rankingItems);
		items.addAll(countersItems);
		return items;
	}

	/**
	 * The skills as JSON texts, the most frequent first.
	 * @return the children of the group
	 */
	private List<String> getChildren() {
		List<String> skills = new ArrayList<>(this.totalBySkill.keySet());
		skills.sort(VisSkillTotalComparator.of(this.totalBySkill));
		List<String> children = new ArrayList<>();
		for (String skill : skills) {
			Integer total = this.totalBySkill.get(skill);
			CcpJsonRepresentation child = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityStatisSkillHistory.ChildFields.skill, skill)
					.put(VisEntityStatisSkillHistory.ChildFields.total, total);
			String childText = child.asUgglyJson();
			children.add(childText);
		}
		return children;
	}
}
