package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingMinute;

/**
 * Produces the group of {@code VisEntityVirtualJobPostingMinute} a job posting is a child of (since 2026-12-03; by the
 * hour until then): the day and the minute of the publishing kept in the record ({@code publishingDay},
 * {@code publishingMinute}), chosen before the save by {@code VisBusinessChooseThePublishingMinuteOfTheJobPosting}. The
 * stored record gives the same group again; none when the record has no minute of publishing.
 */
public class VisJobPostingMinuteCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingMinuteCombinations INSTANCE = new VisJobPostingMinuteCombinations();

	private VisJobPostingMinuteCombinations() {}

	/** The texts of this class. */
	public enum Constants implements CcpJsonFieldName {
		/** The format of the day. */
		DAY_PATTERN { public String getValue() { return "yyyyMMdd"; } },
		/** The format of the hour, from 00 to 23. */
		HOUR_PATTERN { public String getValue() { return "HH"; } },
		/** The format of the minute of the hour, from 00 to 59. */
		MINUTE_PATTERN { public String getValue() { return "mm"; } },
	}

	/** One minute, in milliseconds. */
	public static final long ONE_MINUTE = 60_000L;

	/** The minutes of one hour. */
	private static final int MINUTES_OF_AN_HOUR = 60;

	/**
	 * The group of the minute of publishing of the record.
	 * @param json the job posting
	 * @return the combination, {@code {"day": <yyyyMMdd>, "minute": <0 to 1439>}}, or none
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		boolean noMinute = false == json.containsAllFields(VisEntityJobPosting.Fields.publishingDay, VisEntityJobPosting.Fields.publishingMinute);

		if(noMinute) {
			return List.of();
		}

		String day = json.getAsString(VisEntityJobPosting.Fields.publishingDay);
		Integer minute = json.getAsIntegerNumber(VisEntityJobPosting.Fields.publishingMinute);
		CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityVirtualJobPostingMinute.Fields.day, day)
				.put(VisEntityVirtualJobPostingMinute.Fields.minute, minute);
		return List.of(combination);
	}

	/**
	 * The minute of the day of a moment, {@code hour * 60 + minute}, in the time zone of {@code CcpTimeDecorator}.
	 * @param time the moment
	 * @return from 0 to 1439
	 */
	public static int getMinuteOfTheDay(CcpTimeDecorator time) {
		String hourPattern = Constants.HOUR_PATTERN.getValue();
		String hourText = time.getFormattedDateTime(hourPattern);
		String minutePattern = Constants.MINUTE_PATTERN.getValue();
		String minuteText = time.getFormattedDateTime(minutePattern);
		int hour = Integer.parseInt(hourText);
		int minuteOfTheHour = Integer.parseInt(minuteText);
		int minuteOfTheDay = hour * MINUTES_OF_AN_HOUR + minuteOfTheHour;
		return minuteOfTheDay;
	}

	/**
	 * The key of the group of the minute of a moment: its day and its minute of the day.
	 * @param moment a millisecond of the minute
	 * @return {@code {"day": <yyyyMMdd>, "minute": <0 to 1439>}}
	 */
	public static CcpJsonRepresentation getGroupOfTheMinute(long moment) {
		CcpTimeDecorator time = new CcpTimeDecorator(moment);
		String dayPattern = Constants.DAY_PATTERN.getValue();
		String day = time.getFormattedDateTime(dayPattern);
		int minute = getMinuteOfTheDay(time);
		CcpJsonRepresentation group = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityVirtualJobPostingMinute.Fields.day, day)
				.put(VisEntityVirtualJobPostingMinute.Fields.minute, minute);
		return group;
	}

	/**
	 * The id of the group of the minute of a moment.
	 * @param moment a millisecond of the minute
	 * @return the parent id of the group
	 */
	public static String getParentIdOfTheMinute(long moment) {
		CcpJsonRepresentation group = getGroupOfTheMinute(moment);
		String parentId = VisEntityVirtualJobPostingMinute.ENTITY.calculateId(group);
		return parentId;
	}
}
