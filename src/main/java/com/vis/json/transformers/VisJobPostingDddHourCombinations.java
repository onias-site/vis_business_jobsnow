package com.vis.json.transformers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingDddHour;

/**
 * Produces the groups of {@code VisEntityVirtualJobPostingDddHour} a job posting is a child of (since 2026-12-17): one per
 * ddd of the job posting, all of them in the day and the hour of its saving ({@code timestamp}). Both fields are stored,
 * so the stored record gives the same groups again; none when the record has no ddd or no {@code timestamp}.
 */
public class VisJobPostingDddHourCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingDddHourCombinations INSTANCE = new VisJobPostingDddHourCombinations();

	private VisJobPostingDddHourCombinations() {}

	/** The texts of this class. */
	public enum Constants implements CcpJsonFieldName {
		/** The format of the day. */
		DAY_PATTERN { public String getValue() { return "yyyyMMdd"; } },
		/** The format of the hour, from 00 to 23. */
		HOUR_PATTERN { public String getValue() { return "HH"; } },
		/** The format of the day and the hour together, the start of the hour. */
		DAY_AND_HOUR_PATTERN { public String getValue() { return "yyyyMMddHH"; } },
	}

	/**
	 * The group of each ddd of the job posting, in the hour of the saving.
	 * @param json the job posting
	 * @return one combination per ddd, {@code {"day": <yyyyMMdd>, "hour": <0 to 23>, "ddd": <ddd>}}, or none
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		boolean noTimestamp = false == json.containsAllFields(JnJsonCommonsFields.timestamp);

		if(noTimestamp) {
			return List.of();
		}

		Long timestamp = json.getAsLongNumber(JnJsonCommonsFields.timestamp);
		List<Object> ddds = json.getAsObjectList(VisEntityJobPosting.Fields.ddd);
		List<CcpJsonRepresentation> combinations = new ArrayList<>();
		for (Object ddd : ddds) {
			// the json that crossed the queue keeps the numbers as decimals (10.0)
			CcpJsonRepresentation rawDdd = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPosting.Fields.ddd, ddd);
			Integer dddAsInteger = rawDdd.getAsIntegerNumber(VisEntityJobPosting.Fields.ddd);
			CcpJsonRepresentation combination = getGroupOfTheHour(dddAsInteger, timestamp);
			combinations.add(combination);
		}
		return combinations;
	}

	/**
	 * The key of the group of a ddd in the hour of a moment.
	 * @param ddd the region, 10 for the home office
	 * @param moment a millisecond of the hour
	 * @return {@code {"day": <yyyyMMdd>, "hour": <0 to 23>, "ddd": <ddd>}}
	 */
	public static CcpJsonRepresentation getGroupOfTheHour(int ddd, long moment) {
		CcpTimeDecorator time = new CcpTimeDecorator(moment);
		String dayPattern = Constants.DAY_PATTERN.getValue();
		String day = time.getFormattedDateTime(dayPattern);
		String hourPattern = Constants.HOUR_PATTERN.getValue();
		String hourText = time.getFormattedDateTime(hourPattern);
		int hour = Integer.parseInt(hourText);
		CcpJsonRepresentation group = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityVirtualJobPostingDddHour.Fields.day, day)
				.put(VisEntityVirtualJobPostingDddHour.Fields.hour, hour)
				.put(VisEntityVirtualJobPostingDddHour.Fields.ddd, ddd);
		return group;
	}
}
