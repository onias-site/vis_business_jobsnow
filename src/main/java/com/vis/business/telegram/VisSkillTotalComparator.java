package com.vis.business.telegram;

import java.util.Comparator;
import java.util.Map;

/**
 * The order of the skills of the history: the greatest total first, a tie by the name of the skill.
 */
public class VisSkillTotalComparator implements Comparator<String> {

	/** The total of each skill. */
	private final Map<String, Integer> totalBySkill;

	private VisSkillTotalComparator(Map<String, Integer> totalBySkill) {
		this.totalBySkill = totalBySkill;
	}

	/**
	 * The order over the given totals.
	 * @param totalBySkill the total of each skill
	 * @return the comparator
	 */
	public static VisSkillTotalComparator of(Map<String, Integer> totalBySkill) {
		VisSkillTotalComparator comparator = new VisSkillTotalComparator(totalBySkill);
		return comparator;
	}

	/**
	 * Compares two skills.
	 * @param first a skill
	 * @param second another skill
	 * @return the order between them
	 */
	public int compare(String first, String second) {
		Integer firstTotal = this.totalBySkill.get(first);
		Integer secondTotal = this.totalBySkill.get(second);
		boolean differentTotals = false == firstTotal.equals(secondTotal);

		if(differentTotals) {
			return secondTotal.compareTo(firstTotal);
		}

		return first.compareTo(second);
	}
}
