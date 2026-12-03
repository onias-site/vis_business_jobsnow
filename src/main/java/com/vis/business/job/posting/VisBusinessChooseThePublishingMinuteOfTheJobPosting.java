package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingMinute;
import com.vis.json.transformers.VisJobPostingMinuteCombinations;

/**
 * Chooses the minute in which the job posting of {@code /saveJobPosting} is published in the groups of technology
 * (since 2026-12-03; an hour until then): the last business before its save, so a refused job posting takes no place.
 * The minute is not predictable, to engage the users of Telegram more than a publishing on the hour:
 * <ol>
 * <li>{@code M} is the minute of the day of the saving ({@code hour * 60 + minute}, from 0 to 1439) and the distance is
 * {@code |timestamp % 1440 - M|}: the minute is {@code M + distance};</li>
 * <li>the minute is always at least {@value #FEWEST_MINUTES_AHEAD} minutes ahead of the saving, so that a busy machine
 * still finds it in the groups before it comes: a shorter distance becomes {@value #FEWEST_MINUTES_AHEAD};</li>
 * <li>a minute past 23:59 goes to one of the first {@value #FIRST_MINUTES_OF_THE_NEXT_DAY} minutes of the next day
 * (00:00 to 00:09, by {@code (M + distance - 1440) % 10}), never less than {@value #FEWEST_MINUTES_AHEAD} minutes after
 * the saving: saved at 23:58, 00:08 or 00:09;</li>
 * <li>a group has at most {@value #MOST_JOB_POSTINGS_A_MINUTE} job postings: a full minute passes the job posting on to
 * the next one, as many times as needed. The groups are read {@value #MINUTES_READ_AT_A_TIME} at a time, by id in one
 * round trip.</li>
 * </ol>
 * The day and the minute go to the record ({@code publishingDay}, {@code publishingMinute}), which gives its group
 * ({@link VisJobPostingMinuteCombinations}): the stored record gives the same group again, whatever the groups hold then.
 * A record without {@code timestamp} gets no minute and no group. Two job postings saved at the same time by the two
 * threads of the queue may both take the last place of a minute, which then has 11.
 */
public class VisBusinessChooseThePublishingMinuteOfTheJobPosting implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisBusinessChooseThePublishingMinuteOfTheJobPosting INSTANCE = new VisBusinessChooseThePublishingMinuteOfTheJobPosting();

	private VisBusinessChooseThePublishingMinuteOfTheJobPosting() {}

	/** The most job postings published in the same minute. */
	public static final int MOST_JOB_POSTINGS_A_MINUTE = 10;

	/** The fewest minutes between the saving and the publishing. */
	public static final int FEWEST_MINUTES_AHEAD = 10;

	/** How many of the first minutes of the next day take the job postings whose minute passes the end of the day. */
	static final int FIRST_MINUTES_OF_THE_NEXT_DAY = 10;

	/** The minutes of a day. */
	static final int MINUTES_OF_A_DAY = 1440;

	/** How many minutes have their groups read at a time. */
	static final int MINUTES_READ_AT_A_TIME = 60;

	/**
	 * Writes the minute of the publishing in the job posting.
	 * @param json the job posting, with {@code timestamp}
	 * @return the job posting with {@code publishingDay} and {@code publishingMinute}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		boolean noTimestamp = false == json.containsAllFields(VisEntityJobPosting.Fields.timestamp);

		if(noTimestamp) {
			return json;
		}

		Long timestamp = json.getAsLongNumber(VisEntityJobPosting.Fields.timestamp);
		long drawnMinute = getDrawnMinute(timestamp);
		long minuteWithRoom = getFirstMinuteWithRoom(drawnMinute);
		CcpJsonRepresentation group = VisJobPostingMinuteCombinations.getGroupOfTheMinute(minuteWithRoom);
		String day = group.getAsString(VisEntityVirtualJobPostingMinute.Fields.day);
		Integer minute = group.getAsIntegerNumber(VisEntityVirtualJobPostingMinute.Fields.minute);
		CcpJsonRepresentation withTheMinute = json
				.put(VisEntityJobPosting.Fields.publishingDay, day)
				.put(VisEntityJobPosting.Fields.publishingMinute, minute);
		return withTheMinute;
	}

	/**
	 * The minute drawn for the job posting, before the groups are read: {@code (M + |timestamp % 1440 - M|) % 1440}, at
	 * least {@value #FEWEST_MINUTES_AHEAD} minutes ahead of the saving.
	 * @param timestamp the millisecond of the saving
	 * @return the first millisecond of the minute drawn
	 */
	static long getDrawnMinute(long timestamp) {
		CcpTimeDecorator savingTime = new CcpTimeDecorator(timestamp);
		int minuteOfTheSaving = VisJobPostingMinuteCombinations.getMinuteOfTheDay(savingTime);
		long remainder = timestamp % MINUTES_OF_A_DAY;
		long distance = Math.abs(remainder - minuteOfTheSaving);
		long minutesAhead = Math.max(distance, FEWEST_MINUTES_AHEAD);
		// the time zones in use differ from UTC by whole minutes: the minute starts at a multiple of one minute
		long startOfTheMinuteOfTheSaving = timestamp - timestamp % VisJobPostingMinuteCombinations.ONE_MINUTE;
		long minuteOfThePublishing = minuteOfTheSaving + minutesAhead;
		boolean sameDay = minuteOfThePublishing < MINUTES_OF_A_DAY;

		if(sameDay) {
			return startOfTheMinuteOfTheSaving + minutesAhead * VisJobPostingMinuteCombinations.ONE_MINUTE;
		}

		// past the end of the day: one of the first minutes of the next day, never less than 10 minutes after the saving
		long earliestOfTheNextDay = Math.max(0, minuteOfTheSaving + FEWEST_MINUTES_AHEAD - MINUTES_OF_A_DAY);
		long overflow = minuteOfThePublishing - MINUTES_OF_A_DAY;
		long minuteOfTheNextDay = earliestOfTheNextDay + overflow % (FIRST_MINUTES_OF_THE_NEXT_DAY - earliestOfTheNextDay);
		long minutesUntilTheNextDay = MINUTES_OF_A_DAY - minuteOfTheSaving;
		long startOfTheNextDay = startOfTheMinuteOfTheSaving + minutesUntilTheNextDay * VisJobPostingMinuteCombinations.ONE_MINUTE;
		long drawnMinute = startOfTheNextDay + minuteOfTheNextDay * VisJobPostingMinuteCombinations.ONE_MINUTE;
		return drawnMinute;
	}

	/**
	 * The first minute, from the one drawn on, whose group has room for one more job posting; when a whole day of minutes
	 * is full, the minute drawn.
	 * @param drawnMinute the first millisecond of the minute drawn
	 * @return the first millisecond of the minute with room
	 */
	private static long getFirstMinuteWithRoom(long drawnMinute) {
		String parentName = VisEntityVirtualJobPostingMinute.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		for (int firstOfTheBatch = 0; firstOfTheBatch < MINUTES_OF_A_DAY; firstOfTheBatch += MINUTES_READ_AT_A_TIME) {
			List<Long> minutes = new ArrayList<>();
			List<String> parentIds = new ArrayList<>();
			for (int position = 0; position < MINUTES_READ_AT_A_TIME; position++) {
				long minute = drawnMinute + (firstOfTheBatch + position) * VisJobPostingMinuteCombinations.ONE_MINUTE;
				String parentId = VisJobPostingMinuteCombinations.getParentIdOfTheMinute(minute);
				minutes.add(minute);
				parentIds.add(parentId);
			}
			Map<String, List<String>> childrenByParentId = JnGroupers.getChildrenOfGroups(parentName, childName, parentIds);
			for (int position = 0; position < MINUTES_READ_AT_A_TIME; position++) {
				String parentId = parentIds.get(position);
				List<String> children = childrenByParentId.getOrDefault(parentId, List.of());
				boolean hasRoom = children.size() < MOST_JOB_POSTINGS_A_MINUTE;

				if(hasRoom) {
					return minutes.get(position);
				}
			}
		}
		return drawnMinute;
	}
}
