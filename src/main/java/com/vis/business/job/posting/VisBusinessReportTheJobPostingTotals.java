package com.vis.business.job.posting;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpFieldName;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.jn.business.messages.JnMessageSenderExceptionHandler;
import com.jn.business.messages.JnMessageType;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.messages.JnSendMessageToUser;
import com.jn.utils.JnGroupers;
import com.jn.utils.JnLanguage;
import com.vis.business.job.posting.VisBusinessCountTheJobPostingTotals.Totals;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualInsertionDayCounter;
import com.vis.entities.VisEntityVirtualInsertionMonthCounter;
import com.vis.messages.VisMessages;

/**
 * The daily report of the totals of the job postings of {@code /salvarVaga} (since 2026-12-03, every day at 20:00, the
 * Cloud Run Job {@code jobsnow-relatorio-das-vagas}): an e-mail to each line of
 * {@link VisJobPostingReportSystemParameters#recipients} with the job postings saved, the recruiters registered from the
 * e-mails of their texts and the e-mails of resumes sent to those recruiters, of the day and of the month of the run, as
 * the counters of {@code vis_job_posting} in {@link VisEntityVirtualInsertionDayCounter} and
 * {@link VisEntityVirtualInsertionMonthCounter} keep them (read by id, both groups in one call).
 * <p>
 * Input: nothing. Output: the values of the e-mail (the day, the month and the six totals).
 */
public class VisBusinessReportTheJobPostingTotals implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public static final VisBusinessReportTheJobPostingTotals INSTANCE = new VisBusinessReportTheJobPostingTotals();

	private VisBusinessReportTheJobPostingTotals() {}

	/** The language of the report. */
	static final JnLanguage LANGUAGE = JnLanguage.portuguese;

	/** The values of the e-mail, the placeholders of its template. */
	public static enum Fields implements CcpJsonFieldName {
		/** The day of the run, {@code dd/MM/yyyy}. */
		day,
		/** The month of the run, {@code MM/yyyy}. */
		month,
		/** The job postings saved in the day. */
		dayJobPostings,
		/** The recruiters registered in the day. */
		dayRecruiters,
		/** The e-mails of resumes sent in the day. */
		dayEmails,
		/** The job postings saved in the month. */
		monthJobPostings,
		/** The recruiters registered in the month. */
		monthRecruiters,
		/** The e-mails of resumes sent in the month. */
		monthEmails,
	}

	/** The texts of this class. */
	enum Formats implements CcpJsonFieldName {
		YEAR_MONTH_DAY { public String getValue() { return "yyyyMMdd"; } },
		YEAR_MONTH { public String getValue() { return "yyyyMM"; } },
		DAY_SHOWN { public String getValue() { return "dd/MM/yyyy"; } },
		MONTH_SHOWN { public String getValue() { return "MM/yyyy"; } },
		KEY { public String getValue() { return "%s-%s"; } },
	}

	/**
	 * Reads the counters of the day and of the month and sends the report to each recipient.
	 * @param json not used
	 * @return the values of the e-mail
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpTimeDecorator now = new CcpTimeDecorator();
		String dayFormat = Formats.YEAR_MONTH_DAY.getValue();
		String monthFormat = Formats.YEAR_MONTH.getValue();
		String day = now.getFormattedDateTime(dayFormat);
		String month = now.getFormattedDateTime(monthFormat);

		CcpJsonRepresentation dayCombination = VisEntityVirtualInsertionDayCounter.getCombination();
		CcpJsonRepresentation monthCombination = VisEntityVirtualInsertionMonthCounter.getCombination();
		CcpJsonRepresentation dayGroupKey = getGroupKey(VisEntityVirtualInsertionDayCounter.ENTITY, dayCombination);
		CcpJsonRepresentation monthGroupKey = getGroupKey(VisEntityVirtualInsertionMonthCounter.ENTITY, monthCombination);
		List<CcpJsonRepresentation> groupKeys = List.of(dayGroupKey, monthGroupKey);
		List<List<String>> childrenOfEachGroup = JnGroupers.getChildrenOfEachGroup(groupKeys);
		List<String> dayChildren = childrenOfEachGroup.get(0);
		List<String> monthChildren = childrenOfEachGroup.get(1);
		CcpJsonRepresentation dayCounters = getCounters(dayChildren);
		CcpJsonRepresentation monthCounters = getCounters(monthChildren);

		String dayShownFormat = Formats.DAY_SHOWN.getValue();
		String monthShownFormat = Formats.MONTH_SHOWN.getValue();
		String dayShown = now.getFormattedDateTime(dayShownFormat);
		String monthShown = now.getFormattedDateTime(monthShownFormat);
		String dayRecruitersKey = getTotalKey(day, Totals.recruiters);
		String dayEmailsKey = getTotalKey(day, Totals.emails);
		String monthRecruitersKey = getTotalKey(month, Totals.recruiters);
		String monthEmailsKey = getTotalKey(month, Totals.emails);
		long dayJobPostings = getCount(dayCounters, day);
		long dayRecruiters = getCount(dayCounters, dayRecruitersKey);
		long dayEmails = getCount(dayCounters, dayEmailsKey);
		long monthJobPostings = getCount(monthCounters, month);
		long monthRecruiters = getCount(monthCounters, monthRecruitersKey);
		long monthEmails = getCount(monthCounters, monthEmailsKey);
		CcpJsonRepresentation report = CcpOtherConstants.EMPTY_JSON
				.put(Fields.day, dayShown)
				.put(Fields.month, monthShown)
				.put(Fields.dayJobPostings, dayJobPostings)
				.put(Fields.dayRecruiters, dayRecruiters)
				.put(Fields.dayEmails, dayEmails)
				.put(Fields.monthJobPostings, monthJobPostings)
				.put(Fields.monthRecruiters, monthRecruiters)
				.put(Fields.monthEmails, monthEmails);

		List<String> recipients = VisJobPostingReportSystemParameters.recipients.getValues();
		String topic = VisMessages.VisReportTheJobPostingTotals.class.getName();
		JnMessageType[] messageTypes = {JnMessageType.email};
		JnSendMessageToUser sender = new JnSendMessageToUser();
		for (String recipient : recipients) {
			String email = recipient.trim();
			boolean blankLine = email.isEmpty();
			if(blankLine) {
				continue;
			}
			CcpJsonRepresentation message = report
					.put(JnJsonCommonsFields.email, email)
					.put(JnJsonCommonsFields.language, LANGUAGE);
			sender.sendAllMessages(message, topic, messageTypes, JnMessageSenderExceptionHandler.THROWS);
		}
		return report;
	}

	/**
	 * The key of the group of {@code vis_job_posting} in a counter by day or by month.
	 * @param parentEntity the counter
	 * @param combination the combination of its only group
	 * @return the key of the group
	 */
	private static CcpJsonRepresentation getGroupKey(CcpEntity parentEntity, CcpJsonRepresentation combination) {
		CcpEntityMetaData parentDetails = parentEntity.getEntityMetaData();
		CcpEntityMetaData childDetails = VisEntityJobPosting.ENTITY.getEntityMetaData();
		String parentId = parentEntity.calculateId(combination);
		CcpJsonRepresentation groupKey = JnGroupers.getGroupKey(parentDetails.entityName, childDetails.entityName, parentId);
		return groupKey;
	}

	/**
	 * The counters of the group: its only child, a JSON of counters; empty when nothing was counted yet.
	 * @param children the children of the group
	 * @return the counters
	 */
	private static CcpJsonRepresentation getCounters(List<String> children) {
		boolean nothingCounted = children.isEmpty();
		if(nothingCounted) {
			return CcpOtherConstants.EMPTY_JSON;
		}
		String firstChild = children.get(0);
		CcpJsonRepresentation counters = new CcpJsonRepresentation(firstChild);
		return counters;
	}

	/**
	 * The key of a total of the flow of the job postings, as {@link VisBusinessCountTheJobPostingTotals} writes it.
	 * @param period the day or the month
	 * @param total the total
	 * @return {@code <period>-<total>}
	 */
	private static String getTotalKey(String period, Totals total) {
		String keyPattern = Formats.KEY.getValue();
		String totalName = total.name();
		String key = String.format(keyPattern, period, totalName);
		return key;
	}

	/**
	 * The value of a counter, 0 when absent.
	 * @param counters the counters of the group
	 * @param key the key of the counter
	 * @return the value
	 */
	private static long getCount(CcpJsonRepresentation counters, String key) {
		CcpFieldName keyField = new CcpFieldName(key);
		boolean absent = false == counters.containsAllFields(keyField);
		if(absent) {
			return 0L;
		}
		Long count = counters.getAsLongNumber(keyField);
		return count;
	}
}
