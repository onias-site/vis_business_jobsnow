package com.vis.business.resume;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityResume;

/**
 * The keys of the single groups with one counter per resume ({@link VisResumeTotalsGroup}: the views and the job
 * postings of each resume): a LinkedIn address stands for the ids in {@code vis_resume} of the resumes that use it (the
 * e-mails of {@code vis_resume_linkedin}) while it is in {@code vis_allow_linkedin_viewing}. Putting the address in the
 * groups, taking it out and counting a record are atomic scripts of the database ({@link JnGroupers#replaceCounterKeys},
 * {@link JnGroupers#incrementPreferredCounters}): the group itself chooses the key of each counting, so they never cross.
 */
public class VisResumeTotals {

	private VisResumeTotals() {}

	/**
	 * The id in {@code vis_resume} of the resume of an e-mail.
	 * @param hashedEmail the SHA-1 of the e-mail, the primary key of {@code vis_resume} as stored
	 * @return the id of the resume
	 */
	public static String getResumeId(String hashedEmail) {
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, hashedEmail);
		String resumeId = VisEntityResume.ENTITY.calculateId(resumeKey);
		return resumeId;
	}

	/**
	 * The ids in {@code vis_resume} of the resumes that use the address, read by id in {@code vis_resume_linkedin}.
	 * @param linkedinAddress the address, as it came
	 * @return the ids, empty when no resume uses the address
	 */
	public static List<String> getResumeIds(String linkedinAddress) {
		CcpJsonRepresentation addressKey = VisResumeLinkedinEmails.getAddressKey(linkedinAddress);
		List<String> hashedEmails = VisResumeLinkedinEmails.getEmails(addressKey);
		List<String> resumeIds = new ArrayList<>();
		for (String hashedEmail : hashedEmails) {
			String resumeId = getResumeId(hashedEmail);
			resumeIds.add(resumeId);
		}
		return resumeIds;
	}

	/**
	 * Puts the address in every group in place of the resumes that use it, with the greatest of their counters (0 when
	 * they have none): from now on, their records are counted under the address.
	 * @param linkedinAddress the address, as it came
	 */
	public static void putTheAddress(String linkedinAddress) {
		List<String> resumeIds = getResumeIds(linkedinAddress);
		List<String> address = Arrays.asList(linkedinAddress);
		replaceKeys(resumeIds, address, true);
	}

	/**
	 * Takes the address out of every group and puts back the resumes that use it, each one with the counter of the address
	 * (when greater than its own): from now on, their records are counted under their ids. A group without the address is
	 * left as it is.
	 * @param linkedinAddress the address, as it came
	 */
	public static void takeTheAddressOut(String linkedinAddress) {
		List<String> resumeIds = getResumeIds(linkedinAddress);
		List<String> address = Arrays.asList(linkedinAddress);
		replaceKeys(address, resumeIds, false);
	}

	/**
	 * Counts a job posting once for each resume it found, in a single script over the group of the job postings: the
	 * resumes of the same LinkedIn address count once under the address, when it is a key of the group, otherwise each
	 * one under its id. The resumes are read in one go (union all by id); a resume no longer active counts under its id.
	 * @param hashedEmails the SHA-1 of the e-mails of the resumes found ({@code resumeIds} of the job posting)
	 */
	public static void countTheJobPosting(List<String> hashedEmails) {
		boolean noResume = hashedEmails.isEmpty();

		if(noResume) {
			return;
		}

		List<CcpJsonRepresentation> resumeKeys = new ArrayList<>();
		for (String hashedEmail : hashedEmails) {
			CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, hashedEmail);
			resumeKeys.add(resumeKey);
		}
		int keysCount = resumeKeys.size();
		CcpJsonRepresentation[] resumeKeysArray = resumeKeys.toArray(new CcpJsonRepresentation[keysCount]);
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpSelectUnionAll resumesById = crud.unionAll(resumeKeysArray, JnDeleteKeysFromCache.INSTANCE, VisEntityResume.ENTITY);
		Map<String, List<String>> resumeIdsByPreferredKey = new LinkedHashMap<>();
		for (CcpJsonRepresentation resumeKey : resumeKeys) {
			String hashedEmail = resumeKey.getAsString(VisEntityResume.Fields.email);
			String resumeId = getResumeId(hashedEmail);
			String preferredKey = getPreferredKey(resumesById, resumeKey, resumeId);
			List<String> resumeIdsOfTheKey = resumeIdsByPreferredKey.computeIfAbsent(preferredKey, key -> new ArrayList<>());
			resumeIdsOfTheKey.add(resumeId);
		}
		List<CcpJsonRepresentation> keyGroups = new ArrayList<>();
		Set<Map.Entry<String, List<String>>> entries = resumeIdsByPreferredKey.entrySet();
		for (Map.Entry<String, List<String>> entry : entries) {
			String preferredKey = entry.getKey();
			List<String> resumeIds = entry.getValue();
			CcpJsonRepresentation keyGroup = JnGroupers.getKeyGroup(preferredKey, resumeIds);
			keyGroups.add(keyGroup);
		}
		VisResumeTotalsGroup group = VisResumeTotalsGroup.jobPostings;
		String parentName = group.getParentName();
		String childName = group.getChildName();
		Map<String, CcpJsonRepresentation> parents = group.getParents();
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.incrementPreferredCounters(grouper, parentName, childName, keyGroups, parents);
	}

	/**
	 * The key that stands for a resume when its viewing is allowed: its LinkedIn address, or its own id when the resume is
	 * no longer active or has no address.
	 * @param resumesById the active resumes read
	 * @param resumeKey the key of the resume
	 * @param resumeId the id of the resume
	 * @return the preferred key
	 */
	private static String getPreferredKey(CcpSelectUnionAll resumesById, CcpJsonRepresentation resumeKey, String resumeId) {
		boolean inactive = false == VisEntityResume.ENTITY.isPresentInThisUnionAll(resumesById, resumeKey);

		if(inactive) {
			return resumeId;
		}

		Supplier<CcpJsonRepresentation> resumeKeySupplier = resumeKey.getJsonSupplier();
		CcpJsonRepresentation resume = VisEntityResume.ENTITY.getRecordFromUnionAll(resumesById, resumeKeySupplier);
		String linkedinAddress = resume.getOrDefault(VisEntityResume.Fields.linkedinAddress, () -> resumeId);
		return linkedinAddress;
	}

	/**
	 * Replaces keys in every single group.
	 * @param fromKeys the keys that leave
	 * @param toKeys the keys that take their place
	 * @param keepZero whether the keys of {@code toKeys} enter at 0 and the groups are created
	 */
	private static void replaceKeys(List<String> fromKeys, List<String> toKeys, boolean keepZero) {
		CcpEntity grouper = JnGroupers.getGrouper(false);
		VisResumeTotalsGroup[] groups = VisResumeTotalsGroup.values();
		for (VisResumeTotalsGroup group : groups) {
			String parentName = group.getParentName();
			String childName = group.getChildName();
			Map<String, CcpJsonRepresentation> parents = group.getParents();
			JnGroupers.replaceCounterKeys(grouper, parentName, childName, fromKeys, toKeys, keepZero, parents);
		}
	}
}
