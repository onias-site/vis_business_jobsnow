package com.vis.business.resume;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityViewedResume;
import com.vis.entities.VisEntityVirtualResumeViewsTotals;

/**
 * The keys of the group of the totals of views of the resumes ({@link VisEntityVirtualResumeViewsTotals}): a LinkedIn
 * address stands for the ids in {@code vis_resume} of the resumes that use it (the e-mails of
 * {@code vis_resume_linkedin}). Putting the address in the group or taking it out are atomic scripts of the database
 * ({@link JnGroupers#replaceCounterKeys}), run one after the other with the counting of the views.
 */
public class VisResumeViewsTotals {

	private VisResumeViewsTotals() {}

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
			// the e-mail is already the hash, the primary key of vis_resume as stored
			CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, hashedEmail);
			String resumeId = VisEntityResume.ENTITY.calculateId(resumeKey);
			resumeIds.add(resumeId);
		}
		return resumeIds;
	}

	/**
	 * Puts the address in the group in place of the resumes that use it, with the greatest of their counters (0 when they
	 * have none): from now on, their views are counted under the address.
	 * @param linkedinAddress the address, as it came
	 */
	public static void putTheAddress(String linkedinAddress) {
		List<String> resumeIds = getResumeIds(linkedinAddress);
		List<String> address = Arrays.asList(linkedinAddress);
		replaceKeys(resumeIds, address, true);
	}

	/**
	 * Takes the address out of the group and puts back the resumes that use it, each one with the counter of the address
	 * (when greater than its own): from now on, their views are counted under their ids. Nothing changes when the address
	 * is not in the group.
	 * @param linkedinAddress the address, as it came
	 */
	public static void takeTheAddressOut(String linkedinAddress) {
		List<String> resumeIds = getResumeIds(linkedinAddress);
		List<String> address = Arrays.asList(linkedinAddress);
		replaceKeys(address, resumeIds, false);
	}

	/**
	 * Replaces keys in the single group.
	 * @param fromKeys the keys that leave
	 * @param toKeys the keys that take their place
	 * @param keepZero whether the keys of {@code toKeys} enter at 0 and the group is created
	 */
	private static void replaceKeys(List<String> fromKeys, List<String> toKeys, boolean keepZero) {
		CcpEntityMetaData totalsDetails = VisEntityVirtualResumeViewsTotals.ENTITY.getEntityMetaData();
		CcpEntityMetaData viewDetails = VisEntityViewedResume.ENTITY.getEntityMetaData();
		CcpJsonRepresentation combination = VisEntityVirtualResumeViewsTotals.getCombination();
		String parentId = VisEntityVirtualResumeViewsTotals.ENTITY.calculateId(combination);
		Map<String, CcpJsonRepresentation> parents = new LinkedHashMap<>();
		parents.put(parentId, combination);
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.replaceCounterKeys(grouper, totalsDetails.entityName, viewDetails.entityName, fromKeys, toKeys, keepZero, parents);
	}
}
