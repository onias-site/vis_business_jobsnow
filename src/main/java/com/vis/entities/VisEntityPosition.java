package com.vis.entities;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChild;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildCounter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperParentCombinations;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityInsertionDate;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityTwin;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionablePurge;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpStoredParentIdsField;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterSaveFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpBeforeSaveFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldTransformer;
import com.ccp.json.defaultvalues.annotations.CcpJsonFieldDefaultValue;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumberInteger;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeBoolean;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNestedJson;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.ccp.json.validations.global.annotations.CcpJsonGlobalValidations;
import com.ccp.json.validations.global.annotations.CcpJsonValidationFieldList;
import com.jn.db.bulk.JnExecuteBulkOperation;
import com.jn.entities.JnEntityLoginEmail;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.decorators.engine.JnGrouperChildCurrentCounterEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityAfterWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnInsertionDateEntity;
import com.jn.entities.decorators.engine.JnVersionableEntity;
import com.jn.entities.decorators.engine.JnVersionablePurgeEntity;
import com.jn.entities.fields.counters.JnInsertionDayCounterKeys;
import com.jn.entities.fields.counters.JnInsertionYearMonthCounterKeys;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.business.position.VisBusinessPutPositionDefaultValues;
import com.vis.business.position.VisBusinessPutPositionPublishingHourDefault;
import com.vis.business.position.VisBusinessReactivateRecruiterWhoSavedAPosition;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.fields.validation.VisJsonFieldsExpirationRange;
import com.vis.json.fields.validation.VisJsonFieldsPositionContact;
import com.vis.json.fields.validation.VisJsonValidatorPositionContactWhenInGroups;
import com.vis.json.fields.validation.VisJsonValidatorPositionUselessWithoutGroupsAndResumes;
import com.vis.json.fields.validation.VisJsonFieldsPositionSkills;
import com.vis.json.fields.validation.VisJsonFieldsPositionSort;
import com.vis.json.fields.validation.VisJsonFieldsSalaryRange;
import com.vis.json.fields.validation.VisJsonSkillStatisticsFields;
import com.vis.json.fields.validation.VisPositionFrequencyTypes;
import com.vis.json.transformers.VisDddCounterCombinations;
import com.vis.json.transformers.VisDddCounterKeys;
import com.vis.json.transformers.VisInsertionDayCounterCombinations;
import com.vis.json.transformers.VisInsertionMonthCounterCombinations;
import com.vis.json.transformers.VisJsonTransformerPositionRecruiterDomain;
import com.vis.json.transformers.VisJsonTransformerRecruiterHash;
import com.vis.json.transformers.VisJsonTransformerSpokenLanguageWithoutId;
import com.vis.json.transformers.VisPositionHashCombinations;
import com.vis.json.transformers.VisPositionRecruiterLoginEmailCombinations;
import com.vis.json.transformers.VisPositionSalaryChildField;
import com.vis.json.transformers.VisPositionPublishingBotChildField;
import com.vis.json.transformers.VisPositionPublishingDayCombinations;
import com.vis.json.transformers.VisResumeDddCombinations;
import com.vis.json.transformers.VisResumeSkillsFromResumeChildField;
import com.vis.json.transformers.VisSeniorityType;

/**
 * Represents the Position entity: a position published by a recruiter, identified by the SHA-1 hash of the e-mail of
 * the recruiter who owns it and by its title. Stores the title, the description, the area (resumeType), the seniority, the regions (DDD), the availability,
 * the skills (required and desired), the spoken languages, the salary ranges (CLT and PJ, at least one of them), the
 * expiration, the order of the resumes found, the contacts and how the resumes are sent (frequency, groups, resumes).
 * The save fills the {@code hash} list with every search of the position ({@code VisPositionHashCombinations}) and
 * keeps the id of the position in the groups of those hashes, apart from the resumes (the {@code childName} of the
 * groups tells the entities apart). The statistics of the screen Supply X Demand read the active positions from the
 * same kinds of groups of the resumes and of their views: one group per ddd (the child is a JSON text with the fields
 * compared with the resumes, the salaries as the middle of each range) and the counters by ddd, by day and by month of
 * insertion. The logged-in user sees the positions they registered (the {@code recruiter} is their e-mail) in the
 * group of their e-mail ({@code jn_login_email}): the active ones in {@code jn_grouper}, the inactive ones in
 * {@code jn_inactive_grouper}, read by id. Uses the Twin Entity pattern to control inactive positions
 * ({@code vis_inactive_position}), asynchronous writing, versioning and a 1-hour cache.
 */
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityVersionable(JnVersionableEntity.class)
@CcpEntityVersionablePurge(JnVersionablePurgeEntity.class)
@CcpEntityFieldsValidator(VisEntityPosition.Fields.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityTwin(
		twinEntityName = "vis_inactive_position",
		bulkExecutorClass = JnExecuteBulkOperation.class,
		functionToDeleteKeysInTheCacheClass = JnDeleteKeysFromCache.class
		)
// the default values of the fields (mustSendInGroups, frequencyType) go into the record before it is saved
@CcpBeforeSaveFromMainEntity(execute = {VisBusinessPutPositionDefaultValues.class}, operationHandlers = {})
// the recruiter who saves a position wants resumes again: they leave the unsubscribed ones (since 2026-11-28)
@CcpAfterSaveFromMainEntity(execute = {VisBusinessReactivateRecruiterWhoSavedAPosition.class}, operationHandlers = {})
// one group per hash (each search of the position): the combinations and the list where the save keeps their ids come
// from the field hash
@CcpEntityGrouperChild(value = {VisEntityVirtualHashGrouper.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class)
// one group per ddd of the position (statistics of the region): the child is a JSON text with these fields of the position,
// as stored, the skills of the main list, the middle of each salary range and its id; it follows the position between the
// main and the twin groups as the groups of the hashes do
@CcpEntityGrouperChild(value = {VisEntityVirtualPositionDddGrouper.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"disponibility", "spokenLanguage", "negotiableClaim", "pcd", "resumeType", "seniority", "temporallyJobTime", "travel"},
		childFieldsProducers = {VisResumeSkillsFromResumeChildField.class, VisPositionSalaryChildField.class})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualPositionDddGrouper.class, value = VisResumeDddCombinations.class)
// the positions of the logged-in user who registered them (the recruiter is their e-mail): one group per user, the child a
// JSON text with what the user filled in and the id; the deactivation moves it to the same group of jn_inactive_grouper
@CcpEntityGrouperChild(value = {JnEntityLoginEmail.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"title", "yearMonth", "description", "resumeType", "seniority", "ddd", "clt", "pj", "disponibility", "temporallyJobTime", "spokenLanguage", "skill",
				"negotiableClaim", "pcd", "travel", "expiration", "sort", "contact", "mustSendInGroups", "frequencyType", "resumesEmail", "insertionDate"})
@CcpEntityGrouperParentCombinations(parent = JnEntityLoginEmail.class, value = VisPositionRecruiterLoginEmailCombinations.class)
// the moment of the insertion of the record, kept in insertionDate across the saves and the moves between the sides
@CcpEntityInsertionDate(JnInsertionDateEntity.class)
// the active positions by month (yyyyMM) and by day (yyyyMMdd) of insertion: the line chart of the screen Supply X Demand
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionMonthCounter.class}, counterKeyClass = JnInsertionYearMonthCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionMonthCounter.class, value = VisInsertionMonthCounterCombinations.class)
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionDayCounter.class}, counterKeyClass = JnInsertionDayCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionDayCounter.class, value = VisInsertionDayCounterCombinations.class)
// how many active positions list each ddd now: the totals of the folders of the screen Supply X Demand
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualDddCounter.class}, counterKeyClass = VisDddCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualDddCounter.class, value = VisDddCounterCombinations.class)
// one group per day of publishing in the groups of instant messages (since 2026-11-24): every day of the validity of a
// position with mustSendInGroups; the child is the title, the recruiter and the month of creation (the primary key that
// reads the position back) and the bot that publishes it, read by the process of every hour in the group of the day
@CcpEntityGrouperChild(value = {VisEntityVirtualPositionPublishingDay.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"title", "recruiter", "yearMonth"},
		childFieldsProducers = {VisPositionPublishingBotChildField.class})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualPositionPublishingDay.class, value = VisPositionPublishingDayCombinations.class)public class VisEntityPosition implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityPosition INSTANCE = new VisEntityPosition();

	private VisEntityPosition() {}

	/** The entity {@code vis_position}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityPosition.class).entityInstance;

	/** The salary ranges of the position; it needs at least one of them. */
	public static enum SalaryType {
		/** The value range as a contractor (PJ). */
		pj,
		/** The salary range as an employee (CLT). */
		clt
	}

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}). The default values are put before the save by
	 * {@code VisBusinessPutPositionDefaultValues}.
	 */
	@CcpJsonGlobalValidations(requiresAtLeastOne = {
			@CcpJsonValidationFieldList(SalaryType.class)
	}, customJsonValidators = {VisJsonValidatorPositionContactWhenInGroups.class, VisJsonValidatorPositionUselessWithoutGroupsAndResumes.class})
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code clt} field: the salary range as an employee, {@code {min, max}} from 1,000 to 100,000. */
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsSalaryRange.class, allowsEmptyJson = false)
		clt,

		/** The {@code disponibility} field: required, validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		disponibility,

		/** The {@code ddd} field: required, list of up to 68 (every ddd plus the home office, the simplified position since 2026-11-24), validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldValidatorArray(minSize = 1, maxSize = 68)
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,

		/**
		 * The {@code recruiter} field: part of the primary key, the e-mail of the recruiter who owns the position, validated as in
		 * {@code VisJsonCommonsFields}; stored as its SHA-1 hash ({@code VisJsonTransformerRecruiterHash}).
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		@CcpEntityFieldTransformer(VisJsonTransformerRecruiterHash.class)
		recruiter,

		/** The {@code resumeType} field: required, the area of the position, validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		resumeType,

		/**
		 * The {@code seniority} field: required, the seniorities the position accepts, each one of {@code VisSeniorityType}
		 * (a list since 2026-11-23; the positions saved before keep a single text, read as a list of one).
		 */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldValidatorArray(minSize = 1, maxSize = 6)
		@CcpJsonFieldTypeString(allowedValuesEnum = VisSeniorityType.class)
		seniority,

		/**
		 * The {@code hash} field: list, validated as in {@code VisJsonCommonsFields}; filled on every save by the decorator
		 * of {@code @CcpEntityGrouperChild}, it holds the id of every search of the position, one per combination of
		 * {@code VisPositionHashCombinations}.
		 */
		@CcpJsonFieldValidatorArray
		@CcpStoredParentIdsField(value = VisPositionHashCombinations.class, parent = VisEntityVirtualHashGrouper.class)
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		hash,

		/** The {@code skill} field: list, nested JSON validated by {@code VisJsonFieldsPositionSkills}. */
		@CcpJsonFieldValidatorArray
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsPositionSkills.class)
		skill,

		/**
		 * The {@code spokenLanguage} field: list, validated as in {@code VisJsonCommonsFields}; transformed by
		 * {@code VisJsonTransformerSpokenLanguageWithoutId}, which drops the {@code id} of each language.
		 */
		@CcpJsonFieldValidatorArray
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		@CcpEntityFieldTransformer(VisJsonTransformerSpokenLanguageWithoutId.class)
		spokenLanguage,

		/** The {@code negotiableClaim} field: validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		negotiableClaim,

		/** The {@code pcd} field: validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		pcd,

		/** The {@code pj} field: the value range as a contractor, {@code {min, max}} from 1,000 to 100,000. */
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsSalaryRange.class, allowsEmptyJson = false)
		pj,

		/** The {@code temporallyJobTime} field: required, validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		temporallyJobTime,

		/** The {@code travel} field: validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		travel,

		/** The {@code title} field: part of the primary key, the title of the position, text of 10 to 100 characters. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 10, maxLength = 100)
		title,

		/**
		 * The {@code yearMonth} field: part of the primary key (since 2026-11-24), the month of the creation of the position,
		 * {@code yyyyMM}, set by the creation and kept by every edition, renaming and move between the sides. The same
		 * recruiter can repeat a title in another month, never in the same one.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonSkillStatisticsFields.class)
		yearMonth,

		/**
		 * The {@code expiration} field: required, {@code {min, max}} timestamps, neither before the current date, the max
		 * not before the min ({@code VisJsonFieldsExpirationRange}).
		 */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsExpirationRange.class, allowsEmptyJson = false)
		expiration,

		/** The {@code description} field: required, the description of the position, text of 100 to 5,000 characters. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 100, maxLength = 5_000)
		description,

		/**
		 * The {@code sort} field: required, list, the preference of order of the resumes found for the position, each item
		 * validated by {@code VisJsonFieldsPositionSort}.
		 */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldValidatorArray(minSize = 1)
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsPositionSort.class, allowsEmptyJson = false)
		sort,

		/** The {@code mustSendInGroups} field: boolean, {@code true} by default. */
		@CcpJsonFieldTypeBoolean
		@CcpJsonFieldDefaultValue(defaultStrings = "true")
		mustSendInGroups,

		/**
		 * The {@code frequencyType} field: one of {@code VisPositionFrequencyTypes}, {@code daily} by default; how the recruiter
		 * receives the matching resumes (since 2026-11-23 it also replaces the former {@code visibleToCandidates}: with
		 * {@code byTheCandidates} the candidates see the position and send their resumes themselves).
		 */
		@CcpJsonFieldTypeString(allowedValuesEnum = VisPositionFrequencyTypes.class)
		@CcpJsonFieldDefaultValue(defaultStrings = "daily")
		frequencyType,

		/**
		 * The {@code publishingHour} field (since 2026-12-02): the hour of the day, from 0 to 23 (America/Sao_Paulo), at
		 * which the position is published in the groups of instant messages when {@code mustSendInGroups} is checked;
		 * {@value VisBusinessPutPositionPublishingHourDefault#DEFAULT_PUBLISHING_HOUR} by default, as an integer, and the
		 * positions saved before it keep that hour ({@code VisBusinessPublishPositionsInTheGroups}).
		 */
		@CcpJsonFieldTypeNumberInteger(minValue = 0, maxValue = 23)
		@CcpJsonFieldDefaultValue(jsonProducer = VisBusinessPutPositionPublishingHourDefault.class)
		publishingHour,

		/**
		 * The {@code resumesEmail} field: the e-mail that receives the resumes found for the position, in the frequency of
		 * {@code frequencyType} (the screen fills it with the e-mail of the logged recruiter); validated as the e-mail of
		 * {@code JnJsonCommonsFields}. Required by the screen unless the frequency is {@code none}
		 * ({@code VisJsonValidatorPositionResumesEmailRequired}).
		 */
		@CcpJsonFieldTypeString(regexValidation = CcpEmailDecorator.EMAIL_REGEX, minLength = 7, maxLength = 100)
		resumesEmail,

		/**
		 * The {@code contact} field: list, where the candidates reach the recruiter, each item validated by
		 * {@code VisJsonFieldsPositionContact} (the value according to its type); shown only in the publishing in the
		 * groups, so required only with {@code mustSendInGroups} (since 2026-11-25,
		 * {@code VisJsonValidatorPositionContactWhenInGroups}).
		 */
		@CcpJsonFieldValidatorArray(minSize = 1)
		@CcpJsonFieldTypeNestedJson(jsonValidation = VisJsonFieldsPositionContact.class, allowsEmptyJson = false)
		contact,

		/**
		 * The {@code insertionDate} field: the moment the record was inserted, kept by {@code @CcpEntityInsertionDate}
		 * (the value of the input is ignored), validated as in {@code JnJsonCommonsFields}.
		 */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		insertionDate,

		/**
		 * The {@code recruiterDomain} field (since 2026-11-24): the domain of the e-mail of the recruiter who owns the
		 * position, calculated on every write from the e-mail of the session ({@code VisJsonTransformerPositionRecruiterDomain},
		 * the value of the input is ignored) and absent for a non-professional domain (gmail and the like). The
		 * {@code recruiter} keeps only the SHA-1 of the e-mail, and the companies a resume forbids
		 * ({@code notAllowedCompany}) are compared with this domain, so the candidates never see nor send their resume to
		 * a position of a company they forbid.
		 */
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 100)
		@CcpEntityFieldTransformer(VisJsonTransformerPositionRecruiterDomain.class)
		recruiterDomain,
		;
	}
}
