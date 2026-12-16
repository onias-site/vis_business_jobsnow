package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * children of their groups, and the message of each one ({@link VisBusinessJobPostingPublishingMessage}) sent to the
 * groups of technology of its seniorities: the chats of {@code vis_position_instant_message_group} of {@code resumeType} 1
 * with every ddd, read by id, seniority by seniority, with the groups of {@code vis_instant_message_group} (MGIE)
 * ({@link VisBusinessInstantMessageGroupsOfThePosition}). Since 2026-12-15 a job posting with seniorities
 * ({@code seniority}, given by the endpoint of the engine of {@code /salvarVaga}) goes to the groups of any of them; one
 * without them is for every seniority and goes only to the groups of every seniority (a group of juniors and interns gets
 * only the job postings told to be for them). Since 2026-12-16 a job posting of another area than technology
 * ({@code technology} false, {@link VisBusinessClassifyTheAreaOfTheJobPosting}) goes only to the groups that are in every
 * other area, every seniority and every ddd. Each group gets its messages in a thread of its own,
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

	/**
	 * The other areas ({@code resumeType} of {@code VisJsonCommonsFields}): a job posting that is not of technology
	 * (since 2026-12-16) goes to the groups that are in every one of them, every seniority and every ddd.
	 */
	static final List<Integer> OTHER_AREAS = List.of(2, 3, 4);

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
	 * Sends each job posting to the groups of technology of its seniorities.
	 * @param jobPostings the records
	 * @return the counters: groups, messages sent and failures
	 */
	static CcpJsonRepresentation publish(List<CcpJsonRepresentation> jobPostings) {
		boolean noJobPosting = jobPostings.isEmpty();

		if(noJobPosting) {
			return CcpOtherConstants.EMPTY_JSON.put(Fields.groups, 0).put(Fields.messagesSent, 0).put(Fields.failures, 0);
		}

		Map<String, Set<Long>> chatsBySeniority = getChatsBySeniority(TECHNOLOGY);
		Set<Long> chatsOfEveryOtherArea = getChatsOfEveryOtherArea();
		Map<Long, List<List<String>>> messagesByChat = new LinkedHashMap<>();
		for (CcpJsonRepresentation jobPosting : jobPostings) {
			CcpJsonRepresentation message = VisBusinessJobPostingPublishingMessage.INSTANCE.execute(jobPosting);
			List<String> pieces = message.getAsStringList(VisBusinessJobPostingPublishingMessage.Fields.pieces);
			Set<Long> chatsOfTheJobPosting = getChatsOfTheJobPosting(jobPosting, chatsBySeniority, chatsOfEveryOtherArea);
			for (Long chatId : chatsOfTheJobPosting) {
				List<List<String>> messagesOfTheChat = messagesByChat.computeIfAbsent(chatId, newChatId -> new ArrayList<>());
				messagesOfTheChat.add(pieces);
			}
		}
		List<CcpJsonRepresentation> countersOfTheGroups = sendToTheGroups(messagesByChat);
		int messagesSent = sum(countersOfTheGroups, VisJobPostingsToAGroup.Fields.messagesSent);
		int failures = sum(countersOfTheGroups, VisJobPostingsToAGroup.Fields.failures);
		CcpJsonRepresentation counters = CcpOtherConstants.EMPTY_JSON
				.put(Fields.groups, messagesByChat.size())
				.put(Fields.messagesSent, messagesSent)
				.put(Fields.failures, failures);
		return counters;
	}

	/**
	 * The groups of technology a job posting goes to: the groups of any of its seniorities or, when it has none (it is for
	 * every seniority), only the groups that are in every seniority.
	 * @param jobPosting the record
	 * A job posting of another area than technology (since 2026-12-16) goes only to the groups of every other area.
	 * @param chatsBySeniority the groups of technology of each seniority
	 * @param chatsOfEveryOtherArea the groups that are in every other area, every seniority
	 * @return the chats
	 */
	static Set<Long> getChatsOfTheJobPosting(CcpJsonRepresentation jobPosting, Map<String, Set<Long>> chatsBySeniority, Set<Long> chatsOfEveryOtherArea) {
		boolean anotherArea = false == VisBusinessClassifyTheAreaOfTheJobPosting.isOfTechnology(jobPosting);

		if(anotherArea) {
			return chatsOfEveryOtherArea;
		}

		boolean forEverySeniority = false == jobPosting.containsAllFields(VisEntityJobPosting.Fields.seniority);

		if(forEverySeniority) {
			Set<Long> chatsOfEverySeniority = getChatsOfEverySeniority(chatsBySeniority);
			return chatsOfEverySeniority;
		}

		List<String> seniorities = jobPosting.getAsStringList(VisEntityJobPosting.Fields.seniority);
		Set<Long> chats = new LinkedHashSet<>();
		for (String seniority : seniorities) {
			Set<Long> chatsOfTheSeniority = chatsBySeniority.getOrDefault(seniority, Set.of());
			chats.addAll(chatsOfTheSeniority);
		}
		return chats;
	}

	/**
	 * The groups of technology that are in every seniority.
	 * @param chatsBySeniority the groups of technology of each seniority
	 * @return the chats
	 */
	private static Set<Long> getChatsOfEverySeniority(Map<String, Set<Long>> chatsBySeniority) {
		Set<Long> chats = new LinkedHashSet<>();
		Collection<Set<Long>> chatsOfEachSeniority = chatsBySeniority.values();
		for (Set<Long> chatsOfTheSeniority : chatsOfEachSeniority) {
			chats.addAll(chatsOfTheSeniority);
		}
		for (Set<Long> chatsOfTheSeniority : chatsOfEachSeniority) {
			chats.retainAll(chatsOfTheSeniority);
		}
		return chats;
	}

	/**
	 * The groups that are in every area but technology, in every seniority of each one.
	 * @return the chats
	 */
	private static Set<Long> getChatsOfEveryOtherArea() {
		Set<Long> chats = new LinkedHashSet<>();
		List<Set<Long>> chatsOfEachArea = new ArrayList<>();
		for (Integer area : OTHER_AREAS) {
			Map<String, Set<Long>> chatsBySeniority = getChatsBySeniority(area);
			Set<Long> chatsOfTheArea = getChatsOfEverySeniority(chatsBySeniority);
			chatsOfEachArea.add(chatsOfTheArea);
			chats.addAll(chatsOfTheArea);
		}
		for (Set<Long> chatsOfTheArea : chatsOfEachArea) {
			chats.retainAll(chatsOfTheArea);
		}
		return chats;
	}

	/**
	 * The groups of an area for each seniority: every ddd of the {@code resumeType}.
	 * @param resumeType the area
	 * @return the chats of each seniority, by its name
	 */
	private static Map<String, Set<Long>> getChatsBySeniority(int resumeType) {
		Map<String, Set<Long>> chatsBySeniority = new LinkedHashMap<>();
		VisSeniorityType[] seniorityTypes = VisSeniorityType.values();
		for (VisSeniorityType seniorityType : seniorityTypes) {
			String seniority = seniorityType.name();
			List<Long> chatsOfTheSeniority = getChats(resumeType, seniority);
			Set<Long> chatsOfTheSenioritySet = new LinkedHashSet<>(chatsOfTheSeniority);
			chatsBySeniority.put(seniority, chatsOfTheSenioritySet);
		}
		return chatsBySeniority;
	}

	/**
	 * The chats of the groups of an area and a seniority: every ddd of the {@code resumeType}, each chat once.
	 * @param resumeType the area
	 * @param seniority the seniority
	 * @return the chats
	 */
	private static List<Long> getChats(int resumeType, String seniority) {
		List<Integer> ddds = VisBusinessResumesOfTheFilters.getAllDdds();
		List<String> seniorities = List.of(seniority);
		CcpJsonRepresentation groupsInput = CcpOtherConstants.EMPTY_JSON
				.put(VisBusinessInstantMessageGroupsOfThePosition.Fields.resumeType, resumeType)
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
	 * Sends the messages of each group, one thread per group, and waits for all of them.
	 * @param messagesByChat the pieces of each job posting of each group
	 * @return the counters of each group
	 */
	private static List<CcpJsonRepresentation> sendToTheGroups(Map<Long, List<List<String>>> messagesByChat) {
		Set<Long> chatIds = messagesByChat.keySet();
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
			List<List<String>> messages = messagesByChat.get(chatId);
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
