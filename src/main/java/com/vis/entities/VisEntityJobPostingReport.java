package com.vis.entities;

import java.util.ArrayList;
import java.util.List;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.annotations.messages.write.CcpAfterInsertFromMainEntitySendAnInstantMessageAndIfFailsSaveAWarning;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.business.messages.JnInstantMessageType;
import com.jn.business.messages.JnMessageType;
import com.jn.entities.JnEntityInstantMessengerParametersToSend;
import com.jn.entities.JnEntityInstantMessengerTemplateMessage;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.VisSupportBotCommands;
import com.vis.business.bots.job.report.VisSupportVerifyFakeJobPostingBotConfiguration;
import com.vis.business.bots.job.report.VisSupportVerifyFakeJobPostingFields;
import com.vis.business.job.posting.VisJobPostingReportType;
import com.vis.messages.VisNotifySupportAboutFakeJobPostingTicket;

/**
 * The job postings reported by the users as fake, on the tab of the job postings of the resume (since 2026-12-10): who
 * reported ({@code email}, kept as SHA-1), the job posting ({@code postId}, as in {@code vis_job_posting}), why
 * ({@code type}: posted more than 24 hours after it was opened, or a link that is not a real job posting) and the link
 * reported ({@code contactLink}). One open report per user and job posting: reporting it again while it waits changes
 * nothing.
 * <p>
 * Inserting a report sends the support bot operator {@code /verifyFakeJobPostingReport <postId> <reporterEmail> <type>},
 * a ticket of {@code /pendingTickets} ({@link VisNotifySupportAboutFakeJobPostingTicket}); the decision of the operator
 * deletes the report. Asynchronous, as every entity with a message. Seeds the template of the ticket and the command
 * ({@link VisSupportVerifyFakeJobPostingBotConfiguration}).
 */
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityJobPostingReport.Fields.class)
@CcpAfterInsertFromMainEntitySendAnInstantMessageAndIfFailsSaveAWarning(VisNotifySupportAboutFakeJobPostingTicket.class)
public class VisEntityJobPostingReport implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityJobPostingReport INSTANCE = new VisEntityJobPostingReport();

	private VisEntityJobPostingReport() {}

	/** The entity {@code vis_job_posting_report}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityJobPostingReport.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code email} field: who reported, part of the primary key (kept as SHA-1 hash), validated as in {@code JnJsonCommonsFields}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,

		/** The {@code postId} field: part of the primary key, the {@code postId} of the job posting in {@code vis_job_posting}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		postId,

		/** The {@code type} field: required, why the job posting was reported. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingReportType.class)
		type,

		/** The {@code contactLink} field: required, the link of the job posting reported. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 2000)
		contactLink,
		;
	}

	/**
	 * Seeds the template and the parameters of the ticket to the support operator and the command
	 * {@code /verifyFakeJobPostingReport}.
	 */
	public List<CcpBulkItem> getFirstRecordsToInsert() {
		// the command is the same in every language
		String templateId = VisNotifySupportAboutFakeJobPostingTicket.class.getName();
		String commandName = VisSupportBotCommands.verifyFakeJobPostingReport.name();
		String ticketCommand = "/" + commandName + " {" + Fields.postId + "} {" + VisSupportVerifyFakeJobPostingFields.reporterEmail + "} {" + Fields.type + "}";
		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.message, ticketCommand)
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.message, ticketCommand)
				.put(JnJsonCommonsFields.language, JnLanguage.english);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonInstantMessengerFields.instantMessageType, JnInstantMessageType.text)
				.put(JnJsonCommonsFields.templateId, templateId)
				.addToItem(JnJsonCommonsFields.moreParameters, JnJsonCommonsFields.maxTriesToSendMessage, 10)
				.addToItem(JnJsonCommonsFields.moreParameters, JnJsonCommonsFields.sleepToSendMessage, 3000)
				.put(JnJsonInstantMessengerFields.botName, JnMessageType.JnBotType.support)
				.put(JnJsonInstantMessengerFields.chatId, VisEntityResumeMessage.OPERATOR_CHAT_ID);
		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityInstantMessengerTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityInstantMessengerParametersToSend.ENTITY, parameters);
		List<CcpBulkItem> commandItems = VisSupportVerifyFakeJobPostingBotConfiguration.getSeeds();
		List<CcpBulkItem> items = new ArrayList<>(templateItems);
		items.addAll(parametersItems);
		items.addAll(commandItems);
		return items;
	}
}
