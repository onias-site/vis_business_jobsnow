package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;

/**
 * The key of the counter of the job postings of {@code /salvarVaga} by month (since 2026-12-04; {@code counterKeyClass}
 * of a {@code @CcpEntityGrouperChildCounter} counted by {@code JnGrouperChildCurrentCounterEntityBeforeWrite}): the year
 * and month ({@code yyyyMM}) of the {@code timestamp} of the stored job posting, as the day of
 * {@link VisJobPostingDayCounterKeys}; no key when it has none.
 */
public class VisJobPostingMonthCounterKeys implements Function<CcpJsonRepresentation, List<String>>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingMonthCounterKeys INSTANCE = new VisJobPostingMonthCounterKeys();

	private VisJobPostingMonthCounterKeys() {}

	/** The texts of this class. */
	enum Formats implements CcpJsonFieldName{
		YEAR_MONTH { public String getValue() { return "yyyyMM"; } },
	}

	/**
	 * The month of the saving of the job posting.
	 * @param json the job posting as stored
	 * @return the only key, {@code yyyyMM}, or none
	 */
	public List<String> apply(CcpJsonRepresentation json) {
		String format = Formats.YEAR_MONTH.getValue();
		List<String> keys = VisJobPostingDayCounterKeys.getKeys(json, format);
		return keys;
	}
}
