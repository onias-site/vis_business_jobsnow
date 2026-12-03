package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.ccp.especifications.db.crud.CcpUnionAllExecutor;
import com.jn.business.messages.JnMessageType;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnSystemProperties;
import com.vis.business.position.VisBusinessInstantMessageGroupsOfThePosition;
import com.vis.business.position.VisBusinessResumesOfTheFilters;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityPositionInstantMessageGroup;
import com.vis.json.transformers.VisSeniorityType;

/**
 * The publishing of job postings of {@code /saveJobPosting} in the groups of technology of the user bot
 * ({@link VisBusinessPublishJobPostingsOfTheMinute}): the records of {@code vis_job_posting} read by the ids kept in the
 * children of their groups, and the message of each one ({@link VisBusinessJobPostingPublishingMessage}) sent to every
 * group of technology: the chats of {@code vis_position_instant_message_group} of {@code resumeType} 1 with every ddd and
 * every seniority, read by id with the groups of {@code vis_instant_message_group} (MGIE), each chat once
 * ({@link VisBusinessInstantMessageGroupsOfThePosition}). Each group gets its messages in a thread of its own,
 * {@value VisJobPostingsToAGroup#SECONDS_BETWEEN_MESSAGES} seconds apart ({@link VisJobPostingsToAGroup}).
 */
final class VisJobPostingsPublishing {

	/** The counters of a publishing. */
	enum Fields implements CcpJsonFieldName {
		/** How many groups of technology received the job postings. */
		groups,
		/** How many messages went, and how many failed. */
		messagesSent,
		failures,
	}

	/** The area of the groups: technology. */
	static final int TECHNOLOGY = 1;

	private VisJobPostingsPublishing() {}

	/**
	 * The records of the job postings whose children are given; a record already discarded stays out.
	 * @param childTexts the children of the groups, JSON texts with the id of the record
	 * @return the records
	 */
	static List<CcpJsonRepresentation> getRecords(List<String> childTexts) {
		boolean noChild = childTexts.isEmpty();

		if(noChild) {
			return List.of();
		}

		// the record is read by the id kept in the child, the id it was saved with: calculated again from the text, the id
		// of a disposable record depends on the period of now (since 2026-12-03)
		List<String> ids = new ArrayList<>();
		for (String childText : childTexts) {
			CcpJsonRepresentation child = new CcpJsonRepresentation(childText);
			String id = child.getAsString(JnJsonCommonsFields.id);
			ids.add(id);
		}
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpUnionAllExecutor unionAllExecutor = crud.getUnionAllExecutor();
		CcpSelectUnionAll found = unionAllExecutor.unionAllByIds(ids, VisEntityJobPosting.ENTITY);
		List<CcpJsonRepresentation> rows = found.getEntityRows(VisEntityJobPosting.ENTITY);
		// a document not found still comes as a row, with no field of the record: it is not published, never as a message
		// without the text
		List<CcpJsonRepresentation> records = new ArrayList<>();
		for (CcpJsonRepresentation row : rows) {
			boolean notFound = false == row.containsAllFields(VisEntityJobPosting.Fields.description);
			if(notFound) {
				continue;
			}
			records.add(row);
		}
		return records;
	}

	/**
	 * Sends the job postings to every group of technology.
	 * @param jobPostings the records
	 * @return the counters: groups, messages sent and failures
	 */
	static CcpJsonRepresentation publish(List<CcpJsonRepresentation> jobPostings) {
		boolean noJobPosting = jobPostings.isEmpty();

		if(noJobPosting) {
			return CcpOtherConstants.EMPTY_JSON.put(Fields.groups, 0).put(Fields.messagesSent, 0).put(Fields.failures, 0);
		}

		List<Long> chatIds = getTechnologyChats();
		List<List<String>> messages = new ArrayList<>();
		for (CcpJsonRepresentation jobPosting : jobPostings) {
			CcpJsonRepresentation message = VisBusinessJobPostingPublishingMessage.INSTANCE.execute(jobPosting);
			List<String> pieces = message.getAsStringList(VisBusinessJobPostingPublishingMessage.Fields.pieces);
			messages.add(pieces);
		}
		List<CcpJsonRepresentation> countersOfTheGroups = sendToTheGroups(chatIds, messages);
		int messagesSent = sum(countersOfTheGroups, VisJobPostingsToAGroup.Fields.messagesSent);
		int failures = sum(countersOfTheGroups, VisJobPostingsToAGroup.Fields.failures);
		CcpJsonRepresentation counters = CcpOtherConstants.EMPTY_JSON
				.put(Fields.groups, chatIds.size())
				.put(Fields.messagesSent, messagesSent)
				.put(Fields.failures, failures);
		return counters;
	}

	/**
	 * The chats of the groups of technology: every ddd and every seniority of {@code resumeType} 1, each chat once.
	 * @return the chats
	 */
	private static List<Long> getTechnologyChats() {
		List<Integer> ddds = VisBusinessResumesOfTheFilters.getAllDdds();
		List<String> seniorities = new ArrayList<>();
		VisSeniorityType[] seniorityTypes = VisSeniorityType.values();
		for (VisSeniorityType seniorityType : seniorityTypes) {
			seniorities.add(seniorityType.name());
		}
		CcpJsonRepresentation groupsInput = CcpOtherConstants.EMPTY_JSON
				.put(VisBusinessInstantMessageGroupsOfThePosition.Fields.resumeType, TECHNOLOGY)
				.put(VisBusinessInstantMessageGroupsOfThePosition.Fields.seniority, seniorities)
				.put(VisBusinessInstantMessageGroupsOfThePosition.Fields.ddd, ddds);
		CcpJsonRepresentation groupsOutput = VisBusinessInstantMessageGroupsOfThePosition.INSTANCE.execute(groupsInput);
		boolean noGroup = false == groupsOutput.containsAllFields(VisEntityPositionInstantMessageGroup.Fields.chatId);

		if(noGroup) {
			return List.of();
		}

		List<Object> chats = groupsOutput.getAsObjectList(VisEntityPositionInstantMessageGroup.Fields.chatId);
		List<Long> chatIds = new ArrayList<>();
		for (Object chat : chats) {
			CcpJsonRepresentation chatJson = CcpOtherConstants.EMPTY_JSON.put(VisEntityPositionInstantMessageGroup.Fields.chatId, chat);
			Long chatId = chatJson.getAsLongNumber(VisEntityPositionInstantMessageGroup.Fields.chatId);
			chatIds.add(chatId);
		}
		return chatIds;
	}

	/**
	 * Sends the messages to every group, one thread per group, and waits for all of them.
	 * @param chatIds the groups
	 * @param messages the pieces of each job posting
	 * @return the counters of each group
	 */
	private static List<CcpJsonRepresentation> sendToTheGroups(List<Long> chatIds, List<List<String>> messages) {
		boolean noGroup = chatIds.isEmpty();

		if(noGroup) {
			return List.of();
		}

		String botType = JnMessageType.JnBotType.user.name();
		CcpStringDecorator botTypeDecorator = new CcpStringDecorator(botType);
		CcpJsonFieldName botName = botTypeDecorator.jsonFieldName();
		String botToken = JnSystemProperties.INSTANCE.getSystemInnerProperty(JnMessageType.InstantMessengerApiFields.bots, botName);
		List<VisJobPostingsToAGroup> tasks = new ArrayList<>();
		for (Long chatId : chatIds) {
			VisJobPostingsToAGroup task = new VisJobPostingsToAGroup(botName, botToken, chatId, messages);
			tasks.add(task);
		}
		ExecutorService pool = Executors.newFixedThreadPool(chatIds.size());
		try {
			List<Future<CcpJsonRepresentation>> futures = pool.invokeAll(tasks);
			List<CcpJsonRepresentation> results = new ArrayList<>();
			for (Future<CcpJsonRepresentation> future : futures) {
				CcpJsonRepresentation result = future.get();
				results.add(result);
			}
			return results;
		} catch (InterruptedException | ExecutionException e) {
			throw new PublishingInterrupted(e);
		} finally {
			pool.shutdown();
		}
	}

	/**
	 * The sum of a counter of every group.
	 * @param countersOfTheGroups the counters
	 * @param counter the counter
	 * @return the sum
	 */
	private static int sum(List<CcpJsonRepresentation> countersOfTheGroups, CcpJsonFieldName counter) {
		int total = 0;
		for (CcpJsonRepresentation counters : countersOfTheGroups) {
			Integer value = counters.getAsIntegerNumber(counter);
			total += value;
		}
		return total;
	}

	/** The threads of the groups did not end. */
	@SuppressWarnings("serial")
	static class PublishingInterrupted extends RuntimeException {
		PublishingInterrupted(Exception cause) {
			super(cause);
		}
	}
}
