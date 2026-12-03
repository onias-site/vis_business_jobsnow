package com.vis.business.job.posting;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.entities.decorators.engine.JnEntityGrouperParents;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualInsertionDayCounter;
import com.vis.entities.VisEntityVirtualInsertionMonthCounter;

/**
 * Adds to the counters by day and by month of the job postings of {@code /salvarVaga} (since 2026-12-04, the groups of
 * {@code vis_job_posting} of {@link VisEntityVirtualInsertionDayCounter} and {@link VisEntityVirtualInsertionMonthCounter},
 * where the job postings saved are counted under {@code yyyyMMdd} and {@code yyyyMM}) a total of the flow of the job
 * posting: the recruiters it registered ({@code yyyyMMdd-recruiters}, {@code yyyyMM-recruiters}) or the e-mails of
 * resumes it sent ({@code yyyyMMdd-emails}, {@code yyyyMM-emails}). The day is the one of the {@code timestamp} of the job
 * posting, as the count of the job postings; the moment of now when it has none.
 * <p>
 * The businesses before the save of the job posting also run before the save of the job postings of the groups of
 * Telegram ({@code vis_instant_message_position_reply}): only a job posting of {@code /salvarVaga}, the record with a
 * {@code postId}, is counted.
 * <p>
 * Input: the record of the job posting, with {@link Fields#total} and {@link Fields#amount}. Output: the same record,
 * without the two fields.
 */
public class VisBusinessCountTheJobPostingTotals implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public static final VisBusinessCountTheJobPostingTotals INSTANCE = new VisBusinessCountTheJobPostingTotals();

	private VisBusinessCountTheJobPostingTotals() {}

	/** The input of this business besides the record. */
	public static enum Fields implements CcpJsonFieldName {
		/** Which total: an item of {@link Totals}. */
		total,
		/** How much is added to it. */
		amount,
	}

	/** The totals of the flow of a job posting, the suffix of their keys. */
	public static enum Totals implements CcpJsonFieldName {
		/** The recruiters registered from the e-mails of the text. */
		recruiters,
		/** The e-mails of resumes sent to the recruiters of the text. */
		emails,
	}

	/** The texts of this class. */
	enum Formats implements CcpJsonFieldName {
		YEAR_MONTH_DAY { public String getValue() { return "yyyyMMdd"; } },
		YEAR_MONTH { public String getValue() { return "yyyyMM"; } },
		KEY { public String getValue() { return "%s-%s"; } },
	}

	/**
	 * Adds the amount to the total of the day and of the month of the job posting.
	 * @param json the record of the job posting, with {@code total} and {@code amount}
	 * @return the record without {@code total} and {@code amount}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation record = json.removeFields(Fields.total, Fields.amount);
		Integer amount = json.getAsIntegerNumber(Fields.amount);
		boolean nothingToAdd = amount <= 0;

		if(nothingToAdd) {
			return record;
		}

		boolean notAJobPostingOfTheCommand = false == json.containsAllFields(VisEntityJobPosting.Fields.postId);

		if(notAJobPostingOfTheCommand) {
			return record;
		}

		String total = json.getAsString(Fields.total);
		CcpTimeDecorator moment = getMoment(json);
		String dayFormat = Formats.YEAR_MONTH_DAY.getValue();
		String monthFormat = Formats.YEAR_MONTH.getValue();
		addToTheTotal(VisEntityVirtualInsertionDayCounter.class, moment, dayFormat, total, amount);
		addToTheTotal(VisEntityVirtualInsertionMonthCounter.class, moment, monthFormat, total, amount);
		return record;
	}

	/**
	 * The moment of the saving of the job posting, or now when it has none.
	 * @param json the record of the job posting
	 * @return the moment
	 */
	private static CcpTimeDecorator getMoment(CcpJsonRepresentation json) {
		boolean noTimestamp = false == json.containsAllFields(JnJsonCommonsFields.timestamp);

		if(noTimestamp) {
			return new CcpTimeDecorator();
		}

		Long timestamp = json.getAsLongNumber(JnJsonCommonsFields.timestamp);
		CcpTimeDecorator moment = new CcpTimeDecorator(timestamp);
		return moment;
	}

	/**
	 * Adds the amount to the key of the total in the group of counters of the parent, the same group where the job postings
	 * are counted ({@code @CcpEntityGrouperChildCounter} of {@link VisEntityJobPosting}).
	 * @param parentClass the counter by day or by month
	 * @param moment the moment of the job posting
	 * @param format the format of the day or of the month
	 * @param total the name of the total
	 * @param amount how much is added
	 */
	private static void addToTheTotal(Class<?> parentClass, CcpTimeDecorator moment, String format, String total, Integer amount) {
		JnEntityGrouperParents parents = new JnEntityGrouperParents(parentClass, VisEntityJobPosting.class);
		Map<String, CcpJsonRepresentation> parentJsonByParentId = parents.getParents(CcpOtherConstants.EMPTY_JSON);
		String period = moment.getFormattedDateTime(format);
		String keyPattern = Formats.KEY.getValue();
		String key = String.format(keyPattern, period, total);
		CcpFieldName keyField = new CcpFieldName(key);
		CcpJsonRepresentation deltas = CcpOtherConstants.EMPTY_JSON.put(keyField, amount);
		Map<String, CcpJsonRepresentation> deltasByParentId = new LinkedHashMap<>();
		Set<String> parentIds = parentJsonByParentId.keySet();
		for (String parentId : parentIds) {
			deltasByParentId.put(parentId, deltas);
		}
		String parentName = parents.getParentName();
		CcpEntityMetaData jobPostingDetails = VisEntityJobPosting.ENTITY.getEntityMetaData();
		CcpEntity grouper = JnGroupers.getGrouper(false);
		JnGroupers.addToCounters(grouper, parentName, jobPostingDetails.entityName, deltasByParentId, parentJsonByParentId);
	}
}
