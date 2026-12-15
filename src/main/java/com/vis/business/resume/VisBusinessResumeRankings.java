package com.vis.business.resume;

import com.vis.json.fields.validation.VisJsonFieldsResumeKey;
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
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.jn.entities.JnEntityGrouper;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityAllowLinkedinViewing;
import com.vis.entities.VisEntityResume;

/**
 * The rankings of the screen "Meus dados > Rankings" ("Rankings deste mês"), only for a logged-in user: the active
 * counters of the two groups of totals of the resumes of the current month ({@link VisResumeTotalsGroup}), the views and the job postings of {@code /salvarVaga} that found each resume,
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
		/** Output: where the resume of the logged-in user is in each ranking. */
		mine,
		/** Output, in {@code mine}: the position of the resume in a ranking, from 1 (0 when it is not there). */
		position,
		/** Output, in {@code mine}: whether the LinkedIn address of the resume is shown in the rankings. */
		linkedinAllowed,
		/** Output, in {@code mine}: whether the user has an active resume. */
		active,
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessResumeRankings INSTANCE = new VisBusinessResumeRankings();

	private VisBusinessResumeRankings() {}

	/**
	 * The validation of the input: the e-mail of the user, which the session puts in the request.
	 * @return the key of the resume
	 */
	public Class<?> getJsonValidationClass() {
		return VisJsonFieldsResumeKey.class;
	}

	/**
	 * Reads the two rankings.
	 * @param json nothing
	 * @return {views: [{key, total, linkedin}], jobPostings: [...]}, each list from the greatest total to the smallest
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		// the groups of the current month, read once, so that the turn of the month does not split the rankings
		String currentMonth = VisResumeTotalsGroup.getCurrentMonth();
		VisResumeTotalsGroup[] groups = VisResumeTotalsGroup.values();
		List<CcpJsonRepresentation> groupKeys = new ArrayList<>();
		for (VisResumeTotalsGroup group : groups) {
			CcpJsonRepresentation groupKey = getGroupKey(group, currentMonth);
			groupKeys.add(groupKey);
		}
		CcpEntity grouper = JnGroupers.getGrouper(false);
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpUnionAllExecutor unionAllExecutor = crud.getUnionAllExecutor();
		CcpSelectUnionAll foundGroups = unionAllExecutor.unionAll(groupKeys, grouper);
		CcpEntityMetaData grouperDetails = grouper.getEntityMetaData();
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON;
		for (VisResumeTotalsGroup group : groups) {
			CcpJsonRepresentation groupKey = getGroupKey(group, currentMonth);
			String groupId = JnEntityGrouper.ENTITY.calculateId(groupKey);
			CcpJsonRepresentation foundGroup = foundGroups.getEntityRow(grouperDetails.entityName, groupId);
			List<CcpJsonRepresentation> ranking = getRanking(foundGroup);
			String groupName = group.name();
			CcpFieldName groupField = new CcpFieldName(groupName);
			response = response.put(groupField, ranking);
		}
		boolean noUser = false == json.containsAllFields(JnJsonCommonsFields.email);

		if(noUser) {
			return response;
		}

		CcpJsonRepresentation mine = getMine(json, response);
		CcpJsonRepresentation responseWithMine = response.put(Fields.mine, mine);
		return responseWithMine;
	}

	/**
	 * Where the resume of the logged-in user is in each ranking, and whether its LinkedIn address is shown in them. The
	 * active resume is read by id (FSED); the address shown ({@code vis_allow_linkedin_viewing}) is read by the address of
	 * the resume, a check that depends on the read record and so stays outside the chain.
	 * @param json the session of the user, with their e-mail
	 * @param rankings the two rankings
	 * @return {linkedinAddress, linkedinAllowed, active, views: {position, total}, jobPostings: {position, total}}; the
	 * position is 0 when the resume is not in the ranking
	 */
	private CcpJsonRepresentation getMine(CcpJsonRepresentation json, CcpJsonRepresentation rankings) {
		String email = json.getAsString(JnJsonCommonsFields.email);
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, email);
		CcpJsonRepresentation resultingData = new CcpGetEntityId(resumeKey)
		.toBeginProcedureAnd()
			.loadThisIdFromEntity(VisEntityResume.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation storedRecords = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation resume = storedRecords.getInnerJson(VisEntityResume.ENTITY);
		boolean active = false == resume.isEmpty();
		String linkedinAddress = resume.getAsString(VisEntityResume.Fields.linkedinAddress);
		boolean linkedinAllowed = isAllowed(linkedinAddress);
		CcpJsonRepresentation handledResumeKey = VisEntityResume.ENTITY.getJsonWithHandledPrimaryKey(resumeKey);
		String hashedEmail = handledResumeKey.getAsString(VisEntityResume.Fields.email);
		String resumeId = VisResumeTotals.getResumeId(hashedEmail);
		String keyOfTheUser = linkedinAllowed ? linkedinAddress : resumeId;
		CcpJsonRepresentation mine = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityAllowLinkedinViewing.Fields.linkedinAddress, linkedinAddress)
				.put(Fields.linkedinAllowed, linkedinAllowed)
				.put(Fields.active, active);
		VisResumeTotalsGroup[] groups = VisResumeTotalsGroup.values();
		for (VisResumeTotalsGroup group : groups) {
			String groupName = group.name();
			CcpFieldName groupField = new CcpFieldName(groupName);
			List<CcpJsonRepresentation> ranking = rankings.getAsJsonList(groupField);
			CcpJsonRepresentation place = getPlace(ranking, keyOfTheUser, active);
			mine = mine.put(groupField, place);
		}
		return mine;
	}

	/**
	 * Whether the LinkedIn address is shown in the rankings ({@code vis_allow_linkedin_viewing}).
	 * @param linkedinAddress the address of the resume, empty when there is no active resume
	 * @return whether it is in {@code vis_allow_linkedin_viewing}
	 */
	private static boolean isAllowed(String linkedinAddress) {
		boolean noAddress = linkedinAddress.isEmpty();

		if(noAddress) {
			return false;
		}

		CcpJsonRepresentation allowKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityAllowLinkedinViewing.Fields.linkedinAddress, linkedinAddress);
		boolean allowed = VisEntityAllowLinkedinViewing.ENTITY.exists(allowKey);
		return allowed;
	}

	/**
	 * The position (from 1) and the total of a key in a ranking.
	 * @param ranking the rows, from the greatest total to the smallest
	 * @param keyOfTheUser the key of the resume of the user
	 * @param active whether the user has an active resume (an inactive or missing one has no place)
	 * @return {position, total}, position 0 and total 0 when the key is not in the ranking
	 */
	private static CcpJsonRepresentation getPlace(List<CcpJsonRepresentation> ranking, String keyOfTheUser, boolean active) {
		CcpJsonRepresentation noPlace = CcpOtherConstants.EMPTY_JSON.put(Fields.position, 0).put(Fields.total, 0);

		if(false == active) {
			return noPlace;
		}

		int position = 0;
		for (CcpJsonRepresentation row : ranking) {
			position++;
			String key = row.getAsString(Fields.key);
			boolean found = key.equals(keyOfTheUser);
			if(false == found) {
				continue;
			}
			Long total = row.getAsLongNumber(Fields.total);
			CcpJsonRepresentation place = CcpOtherConstants.EMPTY_JSON.put(Fields.position, position).put(Fields.total, total);
			return place;
		}
		return noPlace;
	}

	/**
	 * The key of the group of a kind of total in a month.
	 * @param group the kind of total
	 * @param monthYear the month, as {@code yyyyMM}
	 * @return the key of the group in jn_grouper
	 */
	private static CcpJsonRepresentation getGroupKey(VisResumeTotalsGroup group, String monthYear) {
		String parentName = group.getParentName();
		String childName = group.getChildName();
		String parentId = group.getParentId(monthYear);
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
