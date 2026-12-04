package com.vis.business.recruiter;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityVirtualRecruiterDomainCounter;
import com.vis.json.transformers.VisRecruiterDomainCounterKeys;
import com.vis.json.transformers.VisViewedResumeRecruiterDomain;

/**
 * The counters of the recruiters by domain ({@link VisEntityVirtualRecruiterDomainCounter}) for recruiters written by
 * bulk, which the decorator of {@code @CcpEntityGrouperChildCounter} of {@link VisEntityRecruiter} does not see: the seed
 * creates the groups whole, the later loads add their recruiters to the counters already there.
 */
public class VisRecruiterDomainCounts {

	/** How many recruiters of each domain ({@code freelancer} for the non-professional ones). */
	private final Map<String, Long> totalsByDomain;

	/**
	 * Counts the recruiters by domain.
	 * @param recruiters the recruiters, with their {@code email}
	 */
	public VisRecruiterDomainCounts(Collection<CcpJsonRepresentation> recruiters) {
		Map<String, Long> totalsByDomain = new LinkedHashMap<>();
		for (CcpJsonRepresentation recruiter : recruiters) {
			String domain = VisViewedResumeRecruiterDomain.INSTANCE.apply(recruiter);
			totalsByDomain.merge(domain, 1L, Long::sum);
		}
		this.totalsByDomain = totalsByDomain;
	}

	/**
	 * The bulk items that create the groups whole, on the main side of the grouper, replacing the groups already there:
	 * for the seed, which has every recruiter.
	 * @return one bulk item per domain, none when there is no recruiter
	 */
	public List<CcpBulkItem> getItemsToCreateGroups() {
		Map<String, CcpJsonRepresentation> parents = this.getParents();
		Map<String, List<String>> children = new LinkedHashMap<>();
		Map<String, CcpJsonRepresentation> countersByParentId = this.getCountersByParentId();
		Set<String> parentIds = countersByParentId.keySet();
		for (String parentId : parentIds) {
			CcpJsonRepresentation counters = countersByParentId.get(parentId);
			String countersText = counters.asUgglyJson();
			children.put(parentId, List.of(countersText));
		}
		String parentName = getParentName();
		String childName = getChildName();
		List<CcpBulkItem> items = JnGroupers.getItemsToCreateGroups(parentName, childName, parents, children);
		return items;
	}

	/** Adds the recruiters to the counters of their domains on the main side of the grouper. */
	public void addToTheCounters() {
		boolean noRecruiter = this.totalsByDomain.isEmpty();

		if(noRecruiter) {
			return;
		}

		String parentName = getParentName();
		String childName = getChildName();
		Map<String, CcpJsonRepresentation> parents = this.getParents();
		Map<String, CcpJsonRepresentation> deltas = this.getCountersByParentId();
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.addToCounters(grouper, parentName, childName, deltas, parents);
	}

	/**
	 * The combination of each domain counted, by the id of its group.
	 * @return the combinations by parent id
	 */
	private Map<String, CcpJsonRepresentation> getParents() {
		Map<String, CcpJsonRepresentation> parents = new LinkedHashMap<>();
		Set<String> domains = this.totalsByDomain.keySet();
		for (String domain : domains) {
			CcpJsonRepresentation combination = VisEntityVirtualRecruiterDomainCounter.getCombination(domain);
			String parentId = VisEntityVirtualRecruiterDomainCounter.ENTITY.calculateId(combination);
			parents.put(parentId, combination);
		}
		return parents;
	}

	/**
	 * The child of each group, {@code {"recruiters": n}}, by the id of the group.
	 * @return the counters by parent id
	 */
	private Map<String, CcpJsonRepresentation> getCountersByParentId() {
		Map<String, CcpJsonRepresentation> countersByParentId = new LinkedHashMap<>();
		Set<String> domains = this.totalsByDomain.keySet();
		for (String domain : domains) {
			CcpJsonRepresentation combination = VisEntityVirtualRecruiterDomainCounter.getCombination(domain);
			String parentId = VisEntityVirtualRecruiterDomainCounter.ENTITY.calculateId(combination);
			Long total = this.totalsByDomain.get(domain);
			CcpJsonRepresentation counters = CcpOtherConstants.EMPTY_JSON.put(VisRecruiterDomainCounterKeys.Keys.recruiters, total);
			countersByParentId.put(parentId, counters);
		}
		return countersByParentId;
	}

	private static String getParentName() {
		CcpEntityMetaData metaData = VisEntityVirtualRecruiterDomainCounter.ENTITY.getEntityMetaData();
		String parentName = metaData.entityName;
		return parentName;
	}

	private static String getChildName() {
		CcpEntityMetaData metaData = VisEntityRecruiter.ENTITY.getEntityMetaData();
		String childName = metaData.entityName;
		return childName;
	}
}
