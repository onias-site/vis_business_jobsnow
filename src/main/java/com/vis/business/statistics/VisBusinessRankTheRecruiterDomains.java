package com.vis.business.statistics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.query.CcpQueryExecutorDecorator;
import com.ccp.especifications.db.query.CcpQueryOptions;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.entities.JnEntityGrouper;
import com.jn.db.bulk.JnExecuteBulkOperation;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityVirtualRecruiterDomainCounter;
import com.vis.entities.VisEntityVirtualRecruiterDomainRanking;
import com.vis.json.transformers.VisRecruiterDomainCounterKeys;

/**
 * Rewrites, every hour (a topic of the Cloud Run Job {@code jobsnow-reenvio-token-login}, since 2026-12-04), the group of
 * {@link VisEntityVirtualRecruiterDomainRanking}: the {@value #TOP_DOMAINS} domains with the most active recruiters
 * ({@code freelancer} among them, the non-professional ones) and the sum of the others under {@code others}, read from the
 * groups of {@link VisEntityVirtualRecruiterDomainCounter} (one per domain) by a query, which an online request can not
 * run (OQL). The screen Curiosities reads the result by id. With no group of domains, nothing is written.
 */
public class VisBusinessRankTheRecruiterDomains implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public static final VisBusinessRankTheRecruiterDomains INSTANCE = new VisBusinessRankTheRecruiterDomains();

	private VisBusinessRankTheRecruiterDomains() {}

	/** How many domains get a slice of their own; the pie of the screen shows at most 8 slices, "others" included. */
	public static final int TOP_DOMAINS = 7;

	/** How many groups each page of the scroll brings. */
	private static final int PAGE_SIZE = 1000;

	/** The keys of this class. */
	public static enum Fields implements CcpJsonFieldName {
		/** The slice of the sum of the domains out of the top ones. */
		others,
		/** How long each scroll context stays open. */
		SCROLL_TIME { public String getValue() { return "1m"; } },
	}

	/**
	 * Runs the business described in the class documentation.
	 * @param json not used
	 * @return the input
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		Map<String, Long> recruitersByDomain = getRecruitersByDomain();
		boolean noDomain = recruitersByDomain.isEmpty();

		if(noDomain) {
			return json;
		}

		CcpJsonRepresentation ranking = getRanking(recruitersByDomain);
		String rankingText = ranking.asUgglyJson();
		CcpJsonRepresentation combination = VisEntityVirtualRecruiterDomainRanking.getCombination();
		String parentId = VisEntityVirtualRecruiterDomainRanking.ENTITY.calculateId(combination);
		CcpEntityMetaData parentDetails = VisEntityVirtualRecruiterDomainRanking.ENTITY.getEntityMetaData();
		CcpEntityMetaData childDetails = VisEntityRecruiter.ENTITY.getEntityMetaData();
		Map<String, CcpJsonRepresentation> parents = Map.of(parentId, combination);
		Map<String, List<String>> children = Map.of(parentId, List.of(rankingText));
		List<CcpBulkItem> items = JnGroupers.getItemsToCreateGroups(parentDetails.entityName, childDetails.entityName, parents, children);
		JnExecuteBulkOperation.INSTANCE.executeBulk(items, JnDeleteKeysFromCache.INSTANCE);
		return json;
	}

	/**
	 * The top domains and the sum of the others.
	 * @param recruitersByDomain how many active recruiters each domain has
	 * @return {@code {"<domain>": n, ..., "others": n}}, {@code others} only when some domain is left out
	 */
	static CcpJsonRepresentation getRanking(Map<String, Long> recruitersByDomain) {
		List<Map.Entry<String, Long>> domains = new ArrayList<>(recruitersByDomain.entrySet());
		Comparator<Map.Entry<String, Long>> byRecruiters = Map.Entry.comparingByValue();
		Comparator<Map.Entry<String, Long>> mostRecruitersFirst = byRecruiters.reversed().thenComparing(Map.Entry.comparingByKey());
		domains.sort(mostRecruitersFirst);
		Map<String, Object> ranking = new LinkedHashMap<>();
		long others = 0;
		int position = 0;
		for (Map.Entry<String, Long> domain : domains) {
			position++;
			Long recruiters = domain.getValue();
			boolean outOfTheTop = position > TOP_DOMAINS;
			if(outOfTheTop) {
				others += recruiters;
				continue;
			}
			String domainName = domain.getKey();
			ranking.put(domainName, recruiters);
		}
		CcpJsonRepresentation topDomains = new CcpJsonRepresentation(ranking);
		boolean noOthers = others == 0;

		if(noOthers) {
			return topDomains;
		}

		CcpJsonRepresentation rankingWithOthers = topDomains.put(Fields.others, others);
		return rankingWithOthers;
	}

	/**
	 * How many active recruiters each domain has, from the groups of the domains.
	 * @return the counter of each domain
	 */
	private static Map<String, Long> getRecruitersByDomain() {
		CcpEntityMetaData parentDetails = VisEntityVirtualRecruiterDomainCounter.ENTITY.getEntityMetaData();
		CcpEntityMetaData childDetails = VisEntityRecruiter.ENTITY.getEntityMetaData();
		CcpQueryOptions groupsOfTheDomains = CcpQueryOptions.INSTANCE
				.startQuery()
					.startBool()
						.startMust()
							.term(JnEntityGrouper.Fields.parentName, parentDetails.entityName)
							.term(JnEntityGrouper.Fields.childName, childDetails.entityName)
						.endMustAndBackToBool()
					.endBoolAndBackToQuery()
				.endQueryAndBackToRequest();
		List<CcpJsonRepresentation> groups = new ArrayList<>();
		String scrollTime = Fields.SCROLL_TIME.getValue();
		String parentJsonField = JnEntityGrouper.Fields.parentJson.getValue();
		String childField = JnEntityGrouper.Fields.child.getValue();
		CcpQueryExecutorDecorator groupsOfTheGrouper = groupsOfTheDomains.selectFrom(JnEntityGrouper.ENTITY);
		groupsOfTheGrouper.consumeQueryResult(scrollTime, PAGE_SIZE, groups::add, parentJsonField, childField);

		Map<String, Long> recruitersByDomain = new LinkedHashMap<>();
		CcpFieldName recruitersKey = new CcpFieldName(VisRecruiterDomainCounterKeys.Keys.recruiters.getValue());
		for (CcpJsonRepresentation group : groups) {
			List<String> children = group.getAsStringList(JnEntityGrouper.Fields.child);
			boolean noCounter = children.isEmpty();
			if(noCounter) {
				continue;
			}
			String countersText = children.get(0);
			CcpJsonRepresentation counters = new CcpJsonRepresentation(countersText);
			boolean noRecruiters = false == counters.containsAllFields(recruitersKey);
			if(noRecruiters) {
				continue;
			}
			CcpJsonRepresentation parentJson = group.getInnerJson(JnEntityGrouper.Fields.parentJson);
			String domain = parentJson.getAsString(VisEntityVirtualRecruiterDomainCounter.Fields.domain);
			Long recruiters = counters.getAsLongNumber(recruitersKey);
			recruitersByDomain.put(domain, recruiters);
		}
		return recruitersByDomain;
	}
}
