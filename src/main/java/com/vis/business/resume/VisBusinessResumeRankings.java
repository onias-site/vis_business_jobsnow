package com.vis.business.resume;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.ccp.especifications.db.crud.CcpUnionAllExecutor;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.entities.JnEntityGrouper;
import com.jn.utils.JnGroupers;

/**
 * The rankings of the screen "Meus dados > Rankings", only for a logged-in user: the active counters of the two single groups of totals of the
 * resumes ({@link VisResumeTotalsGroup}), the views and the job postings of {@code /salvarVaga} that found each resume,
 * read by id in a single round trip (OQL), each one from the greatest total to the smallest. The key of a row is the
 * readable LinkedIn address, when its viewing is allowed ({@code vis_allow_linkedin_viewing}), otherwise the id of the
 * resume, which reveals nothing of its owner. The inactive resumes are not in the rankings.
 */
public class VisBusinessResumeRankings implements CcpBusiness {

	/** The input (none) and the output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** Output, in each row: the readable LinkedIn address or the id of the resume. */
		key,
		/** Output, in each row: the total of the key. */
		total,
		/** Output, in each row: whether the key is a LinkedIn address (otherwise it is the id of a resume). */
		linkedin,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessResumeRankings INSTANCE = new VisBusinessResumeRankings();

	private VisBusinessResumeRankings() {}

	/**
	 * The validation of the input: nothing comes in.
	 * @return the validation class
	 */
	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Reads the two rankings.
	 * @param json nothing
	 * @return {views: [{key, total, linkedin}], jobPostings: [...]}, each list from the greatest total to the smallest
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		VisResumeTotalsGroup[] groups = VisResumeTotalsGroup.values();
		List<CcpJsonRepresentation> groupKeys = new ArrayList<>();
		for (VisResumeTotalsGroup group : groups) {
			CcpJsonRepresentation groupKey = getGroupKey(group);
			groupKeys.add(groupKey);
		}
		CcpEntity grouper = JnGroupers.getGrouper(false);
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpUnionAllExecutor unionAllExecutor = crud.getUnionAllExecutor();
		CcpSelectUnionAll foundGroups = unionAllExecutor.unionAll(groupKeys, grouper);
		CcpEntityMetaData grouperDetails = grouper.getEntityMetaData();
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON;
		for (VisResumeTotalsGroup group : groups) {
			CcpJsonRepresentation groupKey = getGroupKey(group);
			String groupId = JnEntityGrouper.ENTITY.calculateId(groupKey);
			CcpJsonRepresentation foundGroup = foundGroups.getEntityRow(grouperDetails.entityName, groupId);
			List<CcpJsonRepresentation> ranking = getRanking(foundGroup);
			String groupName = group.name();
			CcpFieldName groupField = new CcpFieldName(groupName);
			response = response.put(groupField, ranking);
		}
		return response;
	}

	/**
	 * The key of the single group of a kind of total.
	 * @param group the kind of total
	 * @return the key of the group in jn_grouper
	 */
	private static CcpJsonRepresentation getGroupKey(VisResumeTotalsGroup group) {
		String parentName = group.getParentName();
		String childName = group.getChildName();
		String parentId = group.getParentId();
		CcpJsonRepresentation groupKey = JnGroupers.getGroupKey(parentName, childName, parentId);
		return groupKey;
	}

	/**
	 * The rows of the active counters of a group (its first child), from the greatest total to the smallest.
	 * @param foundGroup the group, empty when it does not exist
	 * @return the rows
	 */
	private static List<CcpJsonRepresentation> getRanking(CcpJsonRepresentation foundGroup) {
		List<String> children = foundGroup.getAsStringList(JnEntityGrouper.Fields.child);
		List<CcpJsonRepresentation> ranking = new ArrayList<>();
		boolean noGroup = children.isEmpty();

		if(noGroup) {
			return ranking;
		}

		String activeCountersText = children.get(0);
		CcpJsonRepresentation activeCounters = new CcpJsonRepresentation(activeCountersText);
		Set<String> keys = activeCounters.fieldSet();
		for (String key : keys) {
			CcpFieldName keyField = new CcpFieldName(key);
			Long total = activeCounters.getAsLongNumber(keyField);
			boolean linkedin = key.contains(VisResumeRankingsTexts.LINKEDIN_HOST.getValue());
			CcpJsonRepresentation row = CcpOtherConstants.EMPTY_JSON
					.put(Fields.key, key)
					.put(Fields.total, total)
					.put(Fields.linkedin, linkedin);
			ranking.add(row);
		}
		ranking.sort(Comparator.comparingLong((CcpJsonRepresentation row) -> row.getAsLongNumber(Fields.total)).reversed());
		return ranking;
	}

	/** The fixed texts of this business. */
	enum VisResumeRankingsTexts implements CcpJsonFieldName {
		/** What every LinkedIn address has and an id of a resume does not. */
		LINKEDIN_HOST {
			public String getValue() {
				return "linkedin.com/";
			}
		}
	}
}
