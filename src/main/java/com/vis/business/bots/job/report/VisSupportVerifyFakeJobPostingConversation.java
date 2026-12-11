package com.vis.business.bots.job.report;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.ccp.decorators.CcpTimeDecorator;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.utils.JnLanguage;
import com.vis.business.job.posting.VisJobPostingContactLink;
import com.vis.business.job.posting.VisJobPostingReportType;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingReport;

/**
 * What the steps of the {@code verifyFakeJobPostingReport} command share: the language of the session, the replies to the
 * operator, the job posting of the report and the closing of the report.
 */
final class VisSupportVerifyFakeJobPostingConversation {

	/** The texts of the conversation. */
	enum Constants implements CcpJsonFieldName {
		/** How the moment of the posting is shown. */
		POSTED_AT_FORMAT { public String getValue() { return "dd/MM/yyyy HH:mm"; } },
	}

	/** Utility class; not instantiable. */
	private VisSupportVerifyFakeJobPostingConversation() {}

	/**
	 * Returns the language of the session, Portuguese by default.
	 * @param json the session
	 * @return the language
	 */
	static JnLanguage getLanguage(CcpJsonRepresentation json) {
		String languageName = json.getAsString(JnJsonCommonsFields.language);
		boolean noLanguage = languageName.isEmpty();
		JnLanguage language = noLanguage ? JnLanguage.portuguese : JnLanguage.valueOf(languageName);
		return language;
	}

	/**
	 * Puts in the session the text of the item, filled with the parameters of the command, as the reply to the operator.
	 * @param json the session
	 * @param message the text
	 * @return the session with the reply
	 */
	static CcpJsonRepresentation reply(CcpJsonRepresentation json, VisSupportVerifyFakeJobPostingMessages message) {
		JnLanguage language = getLanguage(json);
		CcpJsonRepresentation parameters = json.getJsonPiece(VisEntityJobPostingReport.Fields.postId, VisSupportVerifyFakeJobPostingFields.reporterEmail);
		String text = message.getMessage(language, parameters);
		CcpJsonRepresentation jsonWithReply = json.put(JnJsonInstantMessengerFields.botReply, text);
		return jsonWithReply;
	}

	/**
	 * Puts in the session the report and the job posting, with the options of the operator, as the reply.
	 * @param json the session
	 * @param message the text that shows the options
	 * @param jobPosting the job posting, as stored
	 * @return the session with the reply
	 */
	static CcpJsonRepresentation replyWithTheOptions(CcpJsonRepresentation json, VisSupportVerifyFakeJobPostingMessages message, CcpJsonRepresentation jobPosting) {
		JnLanguage language = getLanguage(json);
		String options = VisSupportVerifyFakeJobPostingMessages.options.getMessage(language);
		String type = json.getAsString(VisEntityJobPostingReport.Fields.type);
		VisJobPostingReportType reportType = VisJobPostingReportType.valueOf(type);
		VisSupportVerifyFakeJobPostingMessages reasonMessage = VisSupportVerifyFakeJobPostingMessages.valueOf(reportType.name());
		String reason = reasonMessage.getMessage(language);
		String description = jobPosting.getAsString(VisEntityJobPosting.Fields.description);
		String contactLink = VisJobPostingContactLink.find(description);
		Long timestamp = jobPosting.getAsLongNumber(VisEntityJobPosting.Fields.timestamp);
		CcpTimeDecorator postingTime = new CcpTimeDecorator(timestamp);
		String postedAtFormat = Constants.POSTED_AT_FORMAT.getValue();
		String postedAt = postingTime.getFormattedDateTime(postedAtFormat);
		CcpJsonRepresentation parameters = json.getJsonPiece(VisEntityJobPostingReport.Fields.postId, VisSupportVerifyFakeJobPostingFields.reporterEmail)
				.put(VisSupportVerifyFakeJobPostingFields.reason, reason)
				.put(VisSupportVerifyFakeJobPostingFields.postedAt, postedAt)
				.put(VisSupportVerifyFakeJobPostingFields.contactLink, contactLink)
				.put(VisSupportVerifyFakeJobPostingFields.description, description)
				.put(VisSupportVerifyFakeJobPostingFields.options, options);
		String text = message.getMessage(language, parameters);
		CcpJsonRepresentation jsonWithReply = json.put(JnJsonInstantMessengerFields.botReply, text);
		return jsonWithReply;
	}

	/**
	 * Puts in the session, as the reply, that the answer was not understood, with the options of the operator.
	 * @param json the session
	 * @return the session with the reply
	 */
	static CcpJsonRepresentation replyAskingAgain(CcpJsonRepresentation json) {
		JnLanguage language = getLanguage(json);
		String options = VisSupportVerifyFakeJobPostingMessages.options.getMessage(language);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON.put(VisSupportVerifyFakeJobPostingFields.options, options);
		String text = VisSupportVerifyFakeJobPostingMessages.notUnderstood.getMessage(language, parameters);
		CcpJsonRepresentation jsonWithReply = json.put(JnJsonInstantMessengerFields.botReply, text);
		return jsonWithReply;
	}

	/**
	 * The job posting of the report, read by its {@code postId}.
	 * @param json the session, with the parameters of the command
	 * @param context who reads
	 * @return the job posting as stored, or an empty json when it no longer exists
	 */
	static CcpJsonRepresentation getJobPosting(CcpJsonRepresentation json, CcpBusiness context) {
		String postId = json.getAsString(VisEntityJobPostingReport.Fields.postId);
		CcpJsonRepresentation jobPostingKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPosting.Fields.postId, postId);
		CcpJsonRepresentation resultingData = new CcpGetEntityId(jobPostingKey)
		.toBeginProcedureAnd()
			.loadThisIdFromEntity(VisEntityJobPosting.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(context, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation storedRecords = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation jobPosting = storedRecords.getInnerJson(VisEntityJobPosting.ENTITY);
		return jobPosting;
	}

	/**
	 * Deletes the report: the decision of the operator closes it.
	 * @param json the session, with the parameters of the command
	 */
	static void closeTheReport(CcpJsonRepresentation json) {
		String reporterEmail = json.getAsString(VisSupportVerifyFakeJobPostingFields.reporterEmail);
		String postId = json.getAsString(VisEntityJobPostingReport.Fields.postId);
		CcpJsonRepresentation reportKey = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPostingReport.Fields.email, reporterEmail)
				.put(VisEntityJobPostingReport.Fields.postId, postId);
		VisEntityJobPostingReport.ENTITY.delete(reportKey);
	}

	/**
	 * The answer without spaces around, accents and capitals.
	 * @param typedValue the answer as typed
	 * @return the answer to compare
	 */
	static String normalize(String typedValue) {
		String trimmed = typedValue.trim();
		CcpStringDecorator answerDecorator = new CcpStringDecorator(trimmed);
		CcpTextDecorator answerText = answerDecorator.text();
		CcpTextDecorator withoutAccents = answerText.stripAccents();
		String answer = withoutAccents.content.toLowerCase();
		return answer;
	}
}
