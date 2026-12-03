package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * The key of the counter of the job postings of {@code /salvarVaga} by day (since 2026-12-04; {@code counterKeyClass} of a
 * {@code @CcpEntityGrouperChildCounter} counted by {@code JnGrouperChildCurrentCounterEntityBeforeWrite}): the day
 * ({@code yyyyMMdd}) of the {@code timestamp} of the stored job posting, the millisecond of its saving, in the time zone
 * of {@code CcpTimeDecorator} (as the group of its minute, {@link VisJobPostingMinuteCombinations}); no key when it has none.
 */
public class VisJobPostingDayCounterKeys implements Function<CcpJsonRepresentation, List<String>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingDayCounterKeys INSTANCE = new VisJobPostingDayCounterKeys();

	private VisJobPostingDayCounterKeys() {}

	/** The texts of this class. */
	enum Formats implements CcpJsonFieldName{
		YEAR_MONTH_DAY { public String getValue() { return "yyyyMMdd"; } },
	}

	/**
	 * The day of the saving of the job posting.
	 * @param json the job posting as stored
	 * @return the only key, {@code yyyyMMdd}, or none
	 */
	public List<String> apply(CcpJsonRepresentation json) {
		String format = Formats.YEAR_MONTH_DAY.getValue();
		List<String> keys = getKeys(json, format);
		return keys;
	}

	/**
	 * The moment of the saving of the job posting in the given format.
	 * @param json the job posting as stored
	 * @param format the format of the key
	 * @return the only key, or none when the job posting has no {@code timestamp}
	 */
	static List<String> getKeys(CcpJsonRepresentation json, String format) {
		boolean noTimestamp = false == json.containsAllFields(JnJsonCommonsFields.timestamp);

		if(noTimestamp) {
			return List.of();
		}

		Long timestamp = json.getAsLongNumber(JnJsonCommonsFields.timestamp);
		CcpTimeDecorator savingTime = new CcpTimeDecorator(timestamp);
		String key = savingTime.getFormattedDateTime(format);
		return List.of(key);
	}
}
