package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.ccp.especifications.db.query.CcpQueryExecutorDecorator;
import com.ccp.especifications.db.query.CcpQueryOptions;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.jn.entities.JnEntityGrouper;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingDddHour;
import com.vis.json.transformers.VisJobPostingDddHourCombinations;

/**
 * Deletes the expired groups of the job postings by ddd (since 2026-12-17): {@code jn_grouper} has no validity by record
 * and the purge of the disposable entities does not touch its groups, so the groups of
 * {@code vis_virtual_job_posting_ddd_hour} whose hour ended more than 24 hours ago, which
 * {@link VisBusinessJobPostingsOfTheDdd} no longer reads, leave here. A scheduled process (every hour, in the job
 * {@code jobsnow-reenvio-token-login}), so it may run a query (OQL).
 */
public class VisBusinessPurgeTheJobPostingsOfTheDdds implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** How many groups were read, and how many of them had expired and were deleted. */
		groupsRead,
		purgedGroups,
	}

	/** The texts of this class. */
	enum Constants implements CcpJsonFieldName {
		/** How long the scroll of the groups is kept between two pages. */
		SCROLL_TIME { public String getValue() { return "1m"; } },
		/** An hour with its two digits. */
		TWO_DIGITS { public String getValue() { return "%02d"; } },
	}

	/** How many groups each page of the scroll brings: each one has the texts of an hour of job postings. */
	private static final int PAGE_SIZE = 50;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPurgeTheJobPostingsOfTheDdds INSTANCE = new VisBusinessPurgeTheJobPostingsOfTheDdds();

	private VisBusinessPurgeTheJobPostingsOfTheDdds() {}

	/**
	 * Deletes the groups of the hours that ended more than 24 hours ago.
	 * @param json not read
	 * @return the input with the counters of the purge
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		long now = System.currentTimeMillis();
		String parentName = VisEntityVirtualJobPostingDddHour.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		List<CcpJsonRepresentation> groups = getGroups(parentName, childName);
		Map<String, List<String>> expiredChildrenByParentId = new LinkedHashMap<>();
		for (CcpJsonRepresentation group : groups) {
			long expiration = getExpiration(group);
			boolean stillValid = expiration > now;

			if(stillValid) {
				continue;
			}

			String parentId = group.getAsString(JnEntityGrouper.Fields.parentId);
			List<String> children = group.getAsStringList(JnEntityGrouper.Fields.child);
			expiredChildrenByParentId.put(parentId, children);
		}
		// a group left with no child is deleted by the script
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.removeChildren(grouper, parentName, childName, expiredChildrenByParentId);
		int groupsRead = groups.size();
		int purgedGroups = expiredChildrenByParentId.size();
		CcpJsonRepresentation response = json.put(Fields.groupsRead, groupsRead).put(Fields.purgedGroups, purgedGroups);
		return response;
	}

	/**
	 * When the last job posting the group may have is out of the 24 hours: the end of its hour plus 24 hours.
	 * @param group the group
	 * @return the millisecond of the expiration
	 */
	private static long getExpiration(CcpJsonRepresentation group) {
		CcpJsonRepresentation parentJson = group.getInnerJson(JnEntityGrouper.Fields.parentJson);
		String day = parentJson.getAsString(VisEntityVirtualJobPostingDddHour.Fields.day);
		Integer hour = parentJson.getAsIntegerNumber(VisEntityVirtualJobPostingDddHour.Fields.hour);
		String twoDigits = Constants.TWO_DIGITS.getValue();
		String hourText = String.format(twoDigits, hour);
		String dayAndHour = day + hourText;
		String dayAndHourPattern = VisJobPostingDddHourCombinations.Constants.DAY_AND_HOUR_PATTERN.getValue();
		CcpTimeDecorator startOfTheHour = new CcpTimeDecorator(dayAndHour, dayAndHourPattern);
		Long start = startOfTheHour.getContent();
		long expiration = start + (1 + VisBusinessJobPostingsOfTheDdd.HOURS) * VisBusinessJobPostingsOfTheDdd.ONE_HOUR;
		return expiration;
	}

	/**
	 * Every group of the job postings by ddd.
	 * @param parentName the kind of group
	 * @param childName the name of the entity of the children
	 * @return the groups, each one with its parent id, its key and its children
	 */
	private static List<CcpJsonRepresentation> getGroups(String parentName, String childName) {
		CcpQueryOptions groupsByDdd = CcpQueryOptions.INSTANCE
				.startQuery()
					.startBool()
						.startMust()
							.term(JnEntityGrouper.Fields.parentName, parentName)
							.term(JnEntityGrouper.Fields.childName, childName)
						.endMustAndBackToBool()
					.endBoolAndBackToQuery()
				.endQueryAndBackToRequest();
		List<CcpJsonRepresentation> groups = new ArrayList<>();
		String scrollTime = Constants.SCROLL_TIME.getValue();
		String parentIdField = JnEntityGrouper.Fields.parentId.getValue();
		String parentJsonField = JnEntityGrouper.Fields.parentJson.getValue();
		String childField = JnEntityGrouper.Fields.child.getValue();
		CcpQueryExecutorDecorator groupsOfTheGrouper = groupsByDdd.selectFrom(JnEntityGrouper.ENTITY);
		groupsOfTheGrouper.consumeQueryResult(scrollTime, PAGE_SIZE, groups::add, parentIdField, parentJsonField, childField);
		return groups;
	}
}
