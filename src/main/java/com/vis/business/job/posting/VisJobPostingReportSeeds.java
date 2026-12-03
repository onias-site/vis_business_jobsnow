package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.List;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkEntityOperationType;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.entities.JnEntityEmailParametersToSend;
import com.jn.entities.JnEntityEmailTemplateMessage;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnLanguage;
import com.vis.messages.VisMessages;

/**
 * The seeds of the daily report of the totals of the job postings ({@link VisBusinessReportTheJobPostingTotals}, since
 * 2026-12-03): the template of the e-mail (Portuguese and English), its sending parameters and the parameter of its
 * recipients. Seeded by {@code VisEntityJobPosting}.
 */
public class VisJobPostingReportSeeds {

	private VisJobPostingReportSeeds() {}

	/** The texts of the e-mail; the placeholders are the items of {@link VisBusinessReportTheJobPostingTotals.Fields}. */
	enum Texts implements CcpJsonFieldName {
		SENDER { public String getValue() { return "curriculos@onias.site"; } },
		SUBJECT_PORTUGUESE { public String getValue() { return "Relatório das vagas do /salvarVaga em {day}"; } },
		SUBJECT_ENGLISH { public String getValue() { return "Report of the job postings of /salvarVaga on {day}"; } },
		MESSAGE_PORTUGUESE { public String getValue() { return "<html><body style=\"font-family: 'Trebuchet MS', Arial, Helvetica, sans-serif;\">"
				+ "<p>Totais das vagas do /salvarVaga até as 20h de {day}.</p>"
				+ "<table style=\"border-collapse: collapse;\">"
				+ "<tr><th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\"></th>"
				+ "<th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\">Dia {day}</th>"
				+ "<th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\">Mês {month}</th></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">Vagas salvas</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayJobPostings}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthJobPostings}</td></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">Recrutadores adicionados</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayRecruiters}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthRecruiters}</td></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">E-mails de currículos enviados</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayEmails}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthEmails}</td></tr>"
				+ "</table></body></html>"; } },
		MESSAGE_ENGLISH { public String getValue() { return "<html><body style=\"font-family: 'Trebuchet MS', Arial, Helvetica, sans-serif;\">"
				+ "<p>Totals of the job postings of /salvarVaga until 8 p.m. of {day}.</p>"
				+ "<table style=\"border-collapse: collapse;\">"
				+ "<tr><th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\"></th>"
				+ "<th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\">Day {day}</th>"
				+ "<th style=\"border: 1px solid #ddd; padding: 8px; background-color: #7FBCEC; color: white;\">Month {month}</th></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">Job postings saved</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayJobPostings}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthJobPostings}</td></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">Recruiters added</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayRecruiters}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthRecruiters}</td></tr>"
				+ "<tr><td style=\"border: 1px solid #ddd; padding: 8px;\">E-mails of resumes sent</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{dayEmails}</td>"
				+ "<td style=\"border: 1px solid #ddd; padding: 8px; text-align: right;\">{monthEmails}</td></tr>"
				+ "</table></body></html>"; } },
	}

	/**
	 * The template, the sending parameters and the recipients of the report.
	 * @return the seed records
	 */
	public static List<CcpBulkItem> getSeeds() {
		String templateId = VisMessages.VisReportTheJobPostingTotals.class.getName();
		String portugueseSubject = Texts.SUBJECT_PORTUGUESE.getValue();
		String englishSubject = Texts.SUBJECT_ENGLISH.getValue();
		String portugueseMessage = Texts.MESSAGE_PORTUGUESE.getValue();
		String englishMessage = Texts.MESSAGE_ENGLISH.getValue();
		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.subject, portugueseSubject)
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese)
				.put(JnJsonCommonsFields.message, portugueseMessage);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.subject, englishSubject)
				.put(JnJsonCommonsFields.language, JnLanguage.english)
				.put(JnJsonCommonsFields.message, englishMessage);

		String sender = Texts.SENDER.getValue();
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, sender)
				.put(JnJsonCommonsFields.subjectType, templateId)
				.put(JnJsonCommonsFields.templateId, templateId);

		List<CcpBulkItem> portugueseItems = JnEntityEmailTemplateMessage.ENTITY.toBulkItems(portugueseTemplate, CcpBulkEntityOperationType.create);
		List<CcpBulkItem> englishItems = JnEntityEmailTemplateMessage.ENTITY.toBulkItems(englishTemplate, CcpBulkEntityOperationType.create);
		List<CcpBulkItem> parametersItems = JnEntityEmailParametersToSend.ENTITY.toBulkItems(parameters, CcpBulkEntityOperationType.create);
		List<CcpBulkItem> recipientsItems = VisJobPostingReportSystemParameters.getSeeds();
		List<CcpBulkItem> seeds = new ArrayList<>(portugueseItems);
		seeds.addAll(englishItems);
		seeds.addAll(parametersItems);
		seeds.addAll(recipientsItems);
		return seeds;
	}
}
