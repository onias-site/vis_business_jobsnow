package com.vis.business.telegram;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityStatisSkillAllRegions;
import com.vis.entities.VisEntityStatisSkillLineChart;

/**
 * The groups of {@link VisEntityStatisSkillAllRegions}: for each skill, its months in every region and seniority, each
 * one with the sum of the totals of the points of {@link VisEntityStatisSkillLineChart} of the skill in the month. A
 * position has each of its skills once, so the sum counts each position once per skill. The children go in the order of
 * the months, each one a JSON text with {@code year}, {@code month} and {@code total}.
 */
public class VisStatisSkillAllRegionsGroups {

	/** Where the year ends in {@code yearMonth} ({@code yyyyMM}). */
	private static final int YEAR_LENGTH = 4;

	/** The total of each month of each skill, the months in order. */
	private final Map<String, TreeMap<String, Integer>> totalByMonthBySkill;

	/**
	 * Sums the points of the line charts.
	 * @param lineCharts the points, each one with {@code skill}, {@code yearMonth} and {@code total}
	 */
	public VisStatisSkillAllRegionsGroups(Collection<CcpJsonRepresentation> lineCharts) {
		Map<String, TreeMap<String, Integer>> totals = new LinkedHashMap<>();
		for (CcpJsonRepresentation lineChart : lineCharts) {
			String skill = lineChart.getAsString(VisEntityStatisSkillLineChart.Fields.skill);
			String yearMonth = lineChart.getAsString(VisEntityStatisSkillLineChart.Fields.yearMonth);
			Integer total = lineChart.getAsIntegerNumber(VisEntityStatisSkillLineChart.Fields.total);
			totals.computeIfAbsent(skill, x -> new TreeMap<>()).merge(yearMonth, total, Integer::sum);
		}
		this.totalByMonthBySkill = totals;
	}

	/**
	 * How many skills have a group.
	 * @return the number of skills
	 */
	public int getSkillsCount() {
		int skillsCount = this.totalByMonthBySkill.size();
		return skillsCount;
	}

	/**
	 * The bulk items that write every group as a whole.
	 * @return one item per skill
	 */
	public List<CcpBulkItem> getItems() {
		Map<String, CcpJsonRepresentation> parentJsonByParentId = new LinkedHashMap<>();
		Map<String, List<String>> childrenByParentId = new LinkedHashMap<>();
		Set<String> skills = this.totalByMonthBySkill.keySet();
		for (String skill : skills) {
			CcpJsonRepresentation parentJson = CcpOtherConstants.EMPTY_JSON.put(VisEntityStatisSkillAllRegions.Fields.skill, skill);
			String parentId = VisEntityStatisSkillAllRegions.ENTITY.calculateId(parentJson);
			TreeMap<String, Integer> totalByMonth = this.totalByMonthBySkill.get(skill);
			List<String> children = getChildren(totalByMonth);
			parentJsonByParentId.put(parentId, parentJson);
			childrenByParentId.put(parentId, children);
		}
		CcpEntityMetaData parentDetails = VisEntityStatisSkillAllRegions.ENTITY.getEntityMetaData();
		CcpEntityMetaData lineChartDetails = VisEntityStatisSkillLineChart.ENTITY.getEntityMetaData();
		List<CcpBulkItem> items = JnGroupers.getItemsToCreateGroups(parentDetails.entityName, lineChartDetails.entityName, parentJsonByParentId, childrenByParentId);
		return items;
	}

	/**
	 * The months of a skill as JSON texts, in order.
	 * @param totalByMonth the total of each month ({@code yyyyMM})
	 * @return the children of the group
	 */
	private static List<String> getChildren(TreeMap<String, Integer> totalByMonth) {
		List<String> children = new ArrayList<>();
		Set<String> yearMonths = totalByMonth.keySet();
		for (String yearMonth : yearMonths) {
			String yearText = yearMonth.substring(0, YEAR_LENGTH);
			String monthText = yearMonth.substring(YEAR_LENGTH);
			Integer year = Integer.valueOf(yearText);
			Integer month = Integer.valueOf(monthText);
			Integer total = totalByMonth.get(yearMonth);
			CcpJsonRepresentation child = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityStatisSkillAllRegions.ChildFields.year, year)
					.put(VisEntityStatisSkillAllRegions.ChildFields.month, month)
					.put(VisEntityStatisSkillAllRegions.ChildFields.total, total);
			String childText = child.asUgglyJson();
			children.add(childText);
		}
		return children;
	}
}
