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
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChild;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildCounter;
import com.jn.entities.decorators.engine.JnGrouperChildCounterEntityBeforeWrite;
import com.vis.json.transformers.VisTicketKindCounterCombinations;
import com.vis.json.transformers.VisSkillPendingTicketKindKeys;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperParentCombinations;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionablePurge;
import com.ccp.especifications.db.utils.entity.decorators.annotations.messages.transfer.CcpAfterTransferDataFromMainEntitySendAnEmailMessageAndIfFailsThrowAnError;
import com.ccp.especifications.db.utils.entity.decorators.annotations.messages.write.CcpAfterInsertFromMainEntitySendAnEmailMessageAndInstantMessageAndIfFailsThrowAnError;
import com.ccp.especifications.db.utils.entity.decorators.annotations.transfers.CcpAfterTransferDataFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.business.messages.JnInstantMessageType;
import com.jn.business.messages.JnMessageType;
import com.jn.entities.JnEntityEmailParametersToSend;
import com.jn.entities.JnEntityEmailTemplateMessage;
import com.jn.entities.JnEntityInstantMessengerParametersToSend;
import com.jn.entities.JnEntityInstantMessengerTemplateMessage;
import com.jn.entities.JnEntityLoginEmail;
import com.jn.entities.decorators.engine.JnGrouperChildAsJsonEntityAfterWrite;
import com.jn.entities.decorators.engine.JnGrouperChildAsJsonOnBothSidesEntityBeforeWrite;
import com.jn.json.transformers.JnLoginEmailParentCombinations;
import com.jn.entities.JnEntityCommandNotAllowedToUser;
import com.jn.entities.JnEntityWriteEventSubscribers;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityDecoratorOperationType;
import com.vis.business.skill.VisBusinessDiscardPendingRequestsOfIgnoredUser;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.decorators.engine.JnVersionableEntity;
import com.jn.entities.decorators.engine.JnVersionablePurgeEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.utils.JnLanguage;
import com.vis.business.bots.skill.suggestion.VisSupportSkillSuggestionBotConfiguration;
import com.vis.business.skill.VisBusinessSkillSuggestionApply;
import com.vis.business.bots.skill.save.VisSupportSaveSkillBotConfiguration;
import com.vis.business.skill.VisBusinessSkillSuggestionShareApproval;
import com.vis.business.skill.VisBusinessSkillSuggestionShareRejection;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.messages.VisEmailHtmlFields;
import com.vis.messages.VisMessages;
import com.vis.messages.VisMessages.VisNotifyUserAboutAprovedSkill;
import com.vis.messages.VisMessages.VisNotifyUserAboutRejectedSkill;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterDeleteAnyWhereFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterDeleteFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterInsertFromMainEntity;
import com.vis.business.skill.VisBusinessCountSkillSuggestionApproved;
import com.vis.business.skill.VisBusinessCountSkillSuggestionDeleted;
import com.vis.business.skill.VisBusinessCountSkillSuggestionInserted;
import com.vis.business.skill.VisBusinessCountSkillSuggestionRejected;

/**
 * Skills suggested by candidates that are not in {@link VisEntitySkill} yet, waiting for the review of the support
 * bot operator: the candidate ({@code email}) suggests a {@code skill} that is in the text of their resume and that
 * was not listed, its synonyms ({@code synonym}) and why ({@code description}). One suggestion per candidate and
 * skill. Inserting a suggestion emails the candidate and sends the operator the
 * {@code /reviewSkillSuggestion <email> <skill>} command. The review transfers the suggestion to
 * {@link VisEntitySkillApproved} or to {@link VisEntitySkillRejected}, with the operator's justification
 * ({@code explanation}), which emails the candidate the result; the approval also puts the skill in
 * {@link VisEntitySkill} ({@code VisBusinessSkillSuggestionApply}). Both decisions are also recorded per skill in
 * {@link VisEntitySkillReviewed}, which every candidate who suggests the same skill afterwards gets instead of a new
 * review.
 * Each request is a ticket of the user in the group of the e-mail ({@code jn_login_email}) of {@code jn_grouper}, as a
 * JSON text, while it waits for the support; the review moves it to the same group of {@code jn_inactive_grouper},
 * with the decision, and giving it up takes it out ({@link JnGrouperChildAsJsonOnBothSidesEntityBeforeWrite}): the
 * screen of the tickets of the user reads both by id. Since 2026-10-23.
 * Versionable, with asynchronous writing and a 1-hour cache.
 */
@CcpEntityGrouperChild(value = {JnEntityLoginEmail.class}, beforeDecoratorClass = JnGrouperChildAsJsonOnBothSidesEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildAsJsonEntityAfterWrite.class)
@CcpEntityGrouperParentCombinations(parent = JnEntityLoginEmail.class, value = JnLoginEmailParentCombinations.class)
// 2026-11-17: the tickets ever opened, by kind (a history: the answer does not subtract): the chart of tickets of the screen Curiosities
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualTicketKindCounter.class}, counterKeyClass = VisSkillPendingTicketKindKeys.class, beforeDecoratorClass = JnGrouperChildCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualTicketKindCounter.class, value = VisTicketKindCounterCombinations.class)
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityVersionable(JnVersionableEntity.class)
@CcpEntityVersionablePurge(JnVersionablePurgeEntity.class)
@CcpEntityFieldsValidator(VisEntitySkillPending.Fields.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpAfterInsertFromMainEntitySendAnEmailMessageAndInstantMessageAndIfFailsThrowAnError(VisMessages.VisNotifySupportAndUserAboutPendingSkillRequest.class)
@CcpAfterTransferDataFromMainEntity(targetEntity = VisEntitySkillRejected.class, execute = {VisBusinessSkillSuggestionShareRejection.class, VisBusinessCountSkillSuggestionRejected.class}, transferHandlers = {})
@CcpAfterTransferDataFromMainEntitySendAnEmailMessageAndIfFailsThrowAnError(messageTemplate = VisNotifyUserAboutAprovedSkill.class, targetEntity = VisEntitySkillApproved.class)
@CcpAfterTransferDataFromMainEntitySendAnEmailMessageAndIfFailsThrowAnError(messageTemplate = VisNotifyUserAboutRejectedSkill.class, targetEntity = VisEntitySkillRejected.class)
@CcpAfterTransferDataFromMainEntity(targetEntity = VisEntitySkillApproved.class, execute = {VisBusinessSkillSuggestionApply.class, VisBusinessSkillSuggestionShareApproval.class, VisBusinessCountSkillSuggestionApproved.class}, transferHandlers = {})
// the suggestions by status (pending, approved, rejected): the chart of the suggestions of new skills of the screen
// Curiosities (since 2026-11-20); the transfers of the review go in bulk, so each change is counted by a side effect
@CcpAfterInsertFromMainEntity(execute = {VisBusinessCountSkillSuggestionInserted.class}, operationHandlers = {})
@CcpAfterDeleteFromMainEntity(execute = {VisBusinessCountSkillSuggestionDeleted.class}, operationHandlers = {})
@CcpAfterDeleteAnyWhereFromMainEntity(execute = {VisBusinessCountSkillSuggestionDeleted.class}, operationHandlers = {})
public class VisEntitySkillPending implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntitySkillPending INSTANCE = new VisEntitySkillPending();

	private VisEntitySkillPending() {}

	/** The entity {@code vis_skill_pending}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntitySkillPending.class).entityInstance;

	/**
	 * Seeds the messages of the skill suggestion: the instant message to the support bot operator with the
	 * {@code reviewSkillSuggestion} command (one template per language, with the same text, because it is a bot
	 * command) and its sending parameters, the email to the candidate telling that the suggestion is being reviewed,
	 * and the emails of the approval and of the rejection (Portuguese and English), with their sending parameters.
	 */
	public List<CcpBulkItem> getFirstRecordsToInsert() {
		String templateId = VisMessages.VisNotifySupportAndUserAboutPendingSkillRequest.class.getName();

		// the skill goes last because it may have spaces: the last parameter of a bot command takes the rest of the text
		String commandToTheOperator = "/reviewSkillSuggestion {" + Fields.email + "} {" + Fields.skill + "}";
		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation templateWithMessage = templateWithTemplateId
				.put(JnJsonCommonsFields.message, commandToTheOperator);
		CcpJsonRepresentation portugueseTemplate = templateWithMessage
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese);
		CcpJsonRepresentation englishTemplate = templateWithMessage
				.put(JnJsonCommonsFields.language, JnLanguage.english);

		CcpJsonRepresentation parametersWithInstantMessageType = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonInstantMessengerFields.instantMessageType, JnInstantMessageType.text);
		CcpJsonRepresentation parametersWithTemplateId = parametersWithInstantMessageType
				.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation parametersWithMaxTries = parametersWithTemplateId
				.addToItem(JnJsonCommonsFields.moreParameters, JnJsonCommonsFields.maxTriesToSendMessage, 10);
		CcpJsonRepresentation parametersWithSleepTime = parametersWithMaxTries
				.addToItem(JnJsonCommonsFields.moreParameters, JnJsonCommonsFields.sleepToSendMessage, 3000);
		CcpJsonRepresentation parametersWithBotName = parametersWithSleepTime
				.put(JnJsonInstantMessengerFields.botName, JnMessageType.JnBotType.support);
		CcpJsonRepresentation parametersToTheOperator = parametersWithBotName
				.put(JnJsonInstantMessengerFields.chatId, 751717896L);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityInstantMessengerTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityInstantMessengerParametersToSend.ENTITY, parametersToTheOperator);

		String skillPlaceholder = "{" + Fields.skill + "}";
		String synonymNamesPlaceholder = "{" + VisMessages.VisNotifySupportAndUserAboutPendingSkillRequest.JsonFieldNames.synonymNames + "}";
		String explanationPlaceholder = "{" + JnJsonCommonsFields.explanation + "}";
		// the candidate's own justification goes in every email of the suggestion (pending, approved and rejected)
		String escapedDescriptionPlaceholder = "{" + VisEmailHtmlFields.escapedDescription + "}";
		String portugueseOwnJustification = "<p>Sua justificativa: " + escapedDescriptionPlaceholder + "</p>";
		String englishOwnJustification = "<p>Your justification: " + escapedDescriptionPlaceholder + "</p>";

		String portuguesePendingMessage = "<html><body><p>Olá, você sugeriu a habilidade " + skillPlaceholder
				+ " (sinônimos: " + synonymNamesPlaceholder + "). Nosso time está avaliando e te responderá o quanto antes.</p>"
				+ portugueseOwnJustification + "</body></html>";
		String englishPendingMessage = "<html><body><p>Hello, you suggested the skill " + skillPlaceholder
				+ " (synonyms: " + synonymNamesPlaceholder + "). Our team is reviewing it and will get back to you as soon as possible.</p>"
				+ englishOwnJustification + "</body></html>";
		List<CcpBulkItem> pendingEmailItems = this.getEmailTemplateAndParameters(templateId
				, "Recebemos a sua sugestão de habilidade", portuguesePendingMessage
				, "We received your skill suggestion", englishPendingMessage);

		String approvedTemplateId = VisMessages.VisNotifyUserAboutAprovedSkill.class.getName();
		String portugueseApprovedMessage = "<html><body><p>Olá, a habilidade " + skillPlaceholder
				+ " que você sugeriu foi aprovada pelo nosso time e passa a ser reconhecida nos currículos.</p>" + portugueseOwnJustification
				+ "<p>Justificativa do suporte: " + explanationPlaceholder + "</p></body></html>";
		String englishApprovedMessage = "<html><body><p>Hello, the skill " + skillPlaceholder
				+ " you suggested was approved by our team and is now recognized in the resumes.</p>" + englishOwnJustification
				+ "<p>Support justification: " + explanationPlaceholder + "</p></body></html>";
		List<CcpBulkItem> approvedEmailItems = this.getEmailTemplateAndParameters(approvedTemplateId
				, "A sua sugestão de habilidade foi aprovada", portugueseApprovedMessage
				, "Your skill suggestion was approved", englishApprovedMessage);

		String rejectedTemplateId = VisMessages.VisNotifyUserAboutRejectedSkill.class.getName();
		String portugueseRejectedMessage = "<html><body><p>Olá, a habilidade " + skillPlaceholder
				+ " que você sugeriu não foi aprovada pelo nosso time.</p>" + portugueseOwnJustification
				+ "<p>Justificativa do suporte: " + explanationPlaceholder + "</p></body></html>";
		String englishRejectedMessage = "<html><body><p>Hello, the skill " + skillPlaceholder
				+ " you suggested was not approved by our team.</p>" + englishOwnJustification
				+ "<p>Support justification: " + explanationPlaceholder + "</p></body></html>";
		List<CcpBulkItem> rejectedEmailItems = this.getEmailTemplateAndParameters(rejectedTemplateId
				, "A sua sugestão de habilidade não foi aprovada", portugueseRejectedMessage
				, "Your skill suggestion was not approved", englishRejectedMessage);

		List<CcpBulkItem> firstRecords = new ArrayList<>(templateItems);
		firstRecords.addAll(parametersItems);
		firstRecords.addAll(pendingEmailItems);
		firstRecords.addAll(approvedEmailItems);
		firstRecords.addAll(rejectedEmailItems);
		// the command of the support bot that reviews these suggestions: since 2026-10-15 vis seeds it, and not jb
		List<CcpBulkItem> reviewCommandItems = VisSupportSkillSuggestionBotConfiguration.getSeeds();
		firstRecords.addAll(reviewCommandItems);
		// its version in which the operator provides the skill and the synonyms, without a suggestion (since 2026-12-04)
		List<CcpBulkItem> saveSkillCommandItems = VisSupportSaveSkillBotConfiguration.getSeeds();
		firstRecords.addAll(saveSkillCommandItems);
		// the user ignored by the support (jn) discards the pending requests of vis, through the messaging
		List<CcpBulkItem> ignoredUserSubscription = JnEntityWriteEventSubscribers.getSeeds(JnEntityCommandNotAllowedToUser.ENTITY, CcpEntityDecoratorOperationType.save, VisBusinessDiscardPendingRequestsOfIgnoredUser.class);
		firstRecords.addAll(ignoredUserSubscription);
		return firstRecords;
	}

	/**
	 * Email template (Portuguese and English) and sending parameters of the given template id.
	 */
	private List<CcpBulkItem> getEmailTemplateAndParameters(String templateId, String portugueseSubject, String portugueseMessage, String englishSubject, String englishMessage) {

		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId);

		CcpJsonRepresentation portugueseTemplateWithLanguage = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese);
		CcpJsonRepresentation portugueseTemplateWithSubject = portugueseTemplateWithLanguage
				.put(JnJsonCommonsFields.subject, portugueseSubject);
		CcpJsonRepresentation portugueseTemplate = portugueseTemplateWithSubject
				.put(JnJsonCommonsFields.message, portugueseMessage);

		CcpJsonRepresentation englishTemplateWithLanguage = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.english);
		CcpJsonRepresentation englishTemplateWithSubject = englishTemplateWithLanguage
				.put(JnJsonCommonsFields.subject, englishSubject);
		CcpJsonRepresentation englishTemplate = englishTemplateWithSubject
				.put(JnJsonCommonsFields.message, englishMessage);

		CcpJsonRepresentation parametersWithSender = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, "curriculos@onias.site");
		CcpJsonRepresentation parametersWithSubjectType = parametersWithSender
				.put(JnJsonCommonsFields.subjectType, templateId);
		CcpJsonRepresentation parameters = parametersWithSubjectType
				.put(JnJsonCommonsFields.templateId, templateId);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailParametersToSend.ENTITY, parameters);

		List<CcpBulkItem> templateAndParameters = new ArrayList<>(templateItems);
		templateAndParameters.addAll(parametersItems);
		return templateAndParameters;
	}

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}). {@link VisEntitySkillApproved} and {@link VisEntitySkillRejected} have
	 * the same fields plus the operator's {@code explanation}.
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code email} field: part of the primary key, validated as in {@code JnJsonCommonsFields}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,

		/** The {@code skill} field: part of the primary key, validated as in {@code VisJsonCommonsFields}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		skill,

		/** The {@code synonym} field: validated as in {@code VisJsonCommonsFields}, list. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		@CcpJsonFieldValidatorArray
		synonym,

		/** The {@code description} field: why the candidate suggests the skill, validated as in {@code JnJsonCommonsFields}, required. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		description,

		/**
		 * The {@code date} field: text, the date and time of the last save ({@code dd/MM/yyyy HH:mm:ss}), filled by the
		 * decorator of {@code @CcpEntityGrouperChild}; it goes with the suggestion to the tickets of the user. Since 2026-10-23.
		 */
		@CcpJsonFieldTypeString(exactLength = 19)
		date,
		;
	}
}
