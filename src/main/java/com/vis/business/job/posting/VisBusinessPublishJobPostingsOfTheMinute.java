package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingMinute;
import com.vis.json.transformers.VisJobPostingMinuteCombinations;

/**
 * The publishing, minute by minute, of the job postings of {@code /saveJobPosting} in the groups of technology of the user
 * bot (since 2026-12-03; hour by hour until then, by the Cloud Run Job {@code jobsnow-vagas-do-bot-por-hora}): the Cloud
 * Scheduler publishes every minute in the queue of this class, read by the consumers of the VM.
 * <p>
 * Each run reads, in one round trip, the groups of {@code vis_virtual_job_posting_minute} of the current minute and of
 * the {@value #MINUTES_READ} minutes before it, publishes their job postings ({@link VisJobPostingsPublishing}) and then
 * takes the children published out of their groups, so that:
 * <ul>
 * <li>a minute whose run did not happen (the consumers restarting, a deploy) is published by the next run;</li>
 * <li>the messages of the minutes kept in the queue while the consumers were down, delivered one after another when they
 * come back, publish each job posting only once: the first one publishes everything, the others find nothing.</li>
 * </ul>
 * A failure before the children leave the groups gives the message back to the queue, and the next delivery publishes
 * again the job postings of the groups.
 */
public class VisBusinessPublishJobPostingsOfTheMinute implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** How many minutes read had job postings to publish. */
		minutes,
		/** How many job postings the groups had, and how many were found. */
		children,
		jobPostings,
		/** How many groups of technology received them. */
		groups,
		messagesSent,
		failures,
	}

	/** How many minutes before the current one are read too. */
	static final int MINUTES_READ = 60;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPublishJobPostingsOfTheMinute INSTANCE = new VisBusinessPublishJobPostingsOfTheMinute();

	private VisBusinessPublishJobPostingsOfTheMinute() {}

	/**
	 * Publishes the job postings of the current minute and of the minutes before it not published yet.
	 * @param json the message of the queue
	 * @return the message with the counters
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		long now = System.currentTimeMillis();
		long currentMinute = now - now % VisJobPostingMinuteCombinations.ONE_MINUTE;
		// the oldest minute first: the job postings go in the order of their minutes
		List<String> parentIds = new ArrayList<>();
		for (int minutesBefore = MINUTES_READ; minutesBefore >= 0; minutesBefore--) {
			long minute = currentMinute - minutesBefore * VisJobPostingMinuteCombinations.ONE_MINUTE;
			String parentId = VisJobPostingMinuteCombinations.getParentIdOfTheMinute(minute);
			parentIds.add(parentId);
		}
		String parentName = VisEntityVirtualJobPostingMinute.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		Map<String, List<String>> childrenByParentId = JnGroupers.getChildrenOfGroups(parentName, childName, parentIds);
		List<String> childTexts = new ArrayList<>();
		Collection<List<String>> childrenOfEachMinute = childrenByParentId.values();
		for (List<String> children : childrenOfEachMinute) {
			childTexts.addAll(children);
		}
		List<CcpJsonRepresentation> jobPostings = VisJobPostingsPublishing.getRecords(childTexts);
		CcpJsonRepresentation counters = VisJobPostingsPublishing.publish(jobPostings);
		boolean noChild = childTexts.isEmpty();

		if(noChild) {
			return json.mergeWithAnotherJson(counters).put(Fields.minutes, 0).put(Fields.children, 0).put(Fields.jobPostings, 0);
		}

		// the children leave by an atomic script: one that entered a group after it was read stays there
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.removeChildren(grouper, parentName, childName, childrenByParentId);
		CcpJsonRepresentation response = json
				.mergeWithAnotherJson(counters)
				.put(Fields.minutes, childrenByParentId.size())
				.put(Fields.children, childTexts.size())
				.put(Fields.jobPostings, jobPostings.size());
		return response;
	}
}
