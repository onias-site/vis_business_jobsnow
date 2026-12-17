package com.vis.entities;

import java.util.ArrayList;
import java.util.List;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpExceptionFlow;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityDisposable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChild;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildCounter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildTotal;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperParentCombinations;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpBeforeSaveFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldTransformer;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.global.annotations.CcpJsonGlobalValidations;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.defaultvalues.annotations.CcpJsonFieldDefaultValue;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumber;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumberUnsigned;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeBoolean;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.decorators.engine.JnDisposableEntity;
import com.jn.entities.decorators.engine.JnGrouperChildTotalEntity;
import com.jn.entities.decorators.engine.JnGrouperChildCurrentCounterEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityAfterWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityBeforeWrite;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.vis.business.bots.job.posting.VisSupportSaveJobPostingBotConfiguration;
import com.vis.business.job.posting.VisBusinessChooseThePublishingMinuteOfTheJobPosting;
import com.vis.business.job.posting.VisBusinessCountTheJobPostingInTheResumeTotals;
import com.vis.business.job.posting.VisBusinessUncountTheJobPostingInTheResumeTotals;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterDeleteFromMainEntity;
import com.vis.business.resume.VisBusinessTellTheOwnersAboutTheJobPosting;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterInsertFromMainEntity;
import com.vis.business.job.posting.VisBusinessFindTheMostCoveredSkills;
import com.vis.business.job.posting.VisBusinessFindTheSkillsOfTheJobPosting;
import com.vis.business.job.posting.VisBusinessClassifyTheAreaOfTheJobPosting;
import com.vis.business.job.posting.VisJobPostingSource;
import com.vis.business.job.posting.VisBusinessLogTheRefusedJobPosting;
import com.vis.business.job.posting.VisBusinessPutJobPostingDefaultValues;
import com.vis.business.job.posting.VisBusinessRegisterTheRecruitersOfTheJobPosting;
import com.vis.business.job.posting.VisBusinessSaveTheDescriptionOfTheJobPosting;
import com.vis.business.job.posting.VisBusinessSaveTheResumeFilterOfTheJobPosting;
import com.vis.business.job.posting.VisBusinessSendTheResumesOfTheJobPosting;
import com.vis.business.job.posting.VisErrorJobPostingDescriptionNotSaved;
import com.vis.business.job.posting.VisErrorJobPostingWithoutSkills;
import com.vis.business.job.posting.VisJobPostingPublishingTexts;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.fields.validation.VisJsonValidatorHomeOfficeAlone;
import com.vis.business.job.posting.VisBusinessPutTheEmptyDddOfTheJobPosting;
import com.vis.json.transformers.VisJobPostingDddHourCombinations;
import com.vis.json.transformers.VisJobPostingWhatsAppTextChildField;
import com.vis.json.transformers.VisInsertionDayCounterCombinations;
import com.vis.json.transformers.VisInsertionMonthCounterCombinations;
import com.vis.json.transformers.VisJobPostingDayCounterKeys;
import com.vis.json.transformers.VisJobPostingMinuteCombinations;
import com.vis.json.transformers.VisJobPostingMonthCounterKeys;
import com.vis.json.transformers.VisJobPostingResumeWeekCombinations;
import com.vis.json.transformers.VisJobPostingSkillWeekCombinations;
import com.vis.json.transformers.VisJsonTransformerJobPostingId;
import com.vis.json.transformers.VisSeniorityType;

/**
 * The text of a job posting saved by the support operator with {@code /saveJobPosting} (since 2026-11-26), with the
 * resumes that best answer it. The writing is asynchronous: the command of the bot only publishes the text, and the
 * queue of the entity runs, before the save, the businesses that find the resumes:
 * <ol>
 * <li>first (since 2026-11-27), the valid e-mails of the text registered as recruiters, when they are not recruiters yet
 * nor inactive ones, even when the job posting is refused next ({@link VisBusinessRegisterTheRecruitersOfTheJobPosting});</li>
 * <li>the skills of the text ({@code skills/fromText}), the main ones and their parents
 * ({@link VisBusinessFindTheSkillsOfTheJobPosting}); no skill, the job posting is refused
 * ({@link VisErrorJobPostingWithoutSkills});</li>
 * <li>the groups of those skills in {@code jn_grouper} ({@code vis_virtual_skill_grouper}, one read by id of each), crossed
 * to find the largest set of them that some resume has ({@link VisBusinessFindTheMostCoveredSkills});</li>
 * <li>the search of resumes of the screen {@code curriculos/buscar} with those skills as required, and its count and
 * averages kept in the record ({@link VisBusinessSaveTheResumeFilterOfTheJobPosting});</li>
 * <li>the text shared with the filters of that search under the e-mail {@code curriculos@onias.site}, in
 * {@code vis_resume_filter_description}; when the save does not insert the record (the filters already had a text, or
 * there are no filters), the job posting is refused ({@link VisBusinessSaveTheDescriptionOfTheJobPosting},
 * {@link VisErrorJobPostingDescriptionNotSaved});</li>
 * <li>last, the usual e-mail of resumes to each of those recruiters with the resumes found, at most one e-mail of resumes
 * a day per recruiter ({@link VisBusinessSendTheResumesOfTheJobPosting});</li>
 * <li>last of all (since 2026-12-03), the minute of its publishing in the groups of technology
 * ({@link VisBusinessChooseThePublishingMinuteOfTheJobPosting}).</li>
 * </ol>
 * A refusal is handled by {@link VisBusinessLogTheRefusedJobPosting}, which only logs it, and cancels the save: the
 * job posting is not written, not grouped by minute and not published. The records are discarded week by week (day by
 * day until 2026-12-02). Each one is also the child (its text and its id) of the group of
 * {@link VisEntityVirtualJobPostingMinute} of the minute of its publishing ({@link Fields#publishingDay},
 * {@link Fields#publishingMinute}), at most 10 job postings a minute, published by
 * {@code VisBusinessPublishJobPostingsOfTheMinute} (since 2026-12-03; until then, the group of an hour still to come in
 * the day of the saving, published hour by hour).
 * <p>
 * Since 2026-12-01 the record keeps the ids of the resumes its search found ({@link Fields#resumeIds}) and is also the
 * child (its text, the millisecond of its saving and its id) of the group of {@link VisEntityVirtualResumeJobPostingWeek}
 * of each of those resumes in the week of the saving: the job postings that found a resume, week by week, outlive the
 * job postings themselves.
 * <p>
 * Since 2026-12-02 the record also keeps the skills of its text, each one found and its parents ({@link Fields#skills}),
 * and is the child (the millisecond of its saving and its id) of the group of {@link VisEntityVirtualSkillJobPostingWeek}
 * of each of those skills in the week of the saving. It also keeps the skills its search of resumes required
 * ({@link Fields#requiredSkills}): the tab of the job postings of a resume reads the groups of the skills of the resume
 * and shows the job postings of the week whose required skills the resume has, even when the resume was registered after
 * them; for that the records last the week.
 * <p>
 * Since 2026-12-03 the owners of the resumes found ({@link Fields#resumeIds}) with a chat in the user bot are told about
 * each job posting inserted, with its whole text and the moment it was posted
 * ({@link VisBusinessTellTheOwnersAboutTheJobPosting}).
 * <p>
 * Since 2026-12-04 the job postings saved are counted by the day ({@link VisEntityVirtualInsertionDayCounter}) and by the
 * month ({@link VisEntityVirtualInsertionMonthCounter}) of their saving, in the groups of {@code vis_job_posting} of those
 * counters: the refused ones are not counted, and the counts outlive the purge of the records.
 * <p>
 * Since 2026-12-10 each job posting inserted is counted once for each resume found ({@link Fields#resumeIds}) in the
 * group of the month of {@link VisEntityVirtualResumeJobPostingTotals}: which resumes the job postings found the most
 * ({@link VisBusinessCountTheJobPostingInTheResumeTotals}).
 * <p>
 * Since 2026-12-17 each job posting may have the regions it is for ({@link Fields#ddd}, 10 alone for a home office one,
 * empty when not informed) and is the child (its text ready for a WhatsApp group, the millisecond of its saving and its
 * id) of the group of {@link VisEntityVirtualJobPostingDddHour} of each of them in the hour of the saving, read for 24
 * hours by {@code VisBusinessJobPostingsOfTheDdd}.
 */
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityDisposable(value = JnDisposableEntity.class, timeOption = CcpEntityExpurgableOptions.weekly)
// how many job postings there are now (since 2026-12-15): the child {"total": n} of the group of jn_virtual_records_total in
// jn_grouper, corrected on every write and by the hourly purge of the expired weeks; told by /sair of /salvarVaga
@CcpEntityGrouperChildTotal(JnGrouperChildTotalEntity.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityJobPosting.Fields.class)
// the recruiters of the e-mails of the text (registered even when the job posting is refused), the skills of the text,
// the largest set of them that some resume has, the search of resumes over that set, the text shared with the filters of
// that search and, last, the e-mail of the resumes found to the recruiters. A text without skills, or whose text did not
// become a new description of the filters, is refused: the handled exception only logs and cancels the save. Since
// 2026-12-16 the second business tells whether the job posting is of technology (more than one skill of vis_skill): one of
// another area skips the search and the description and is published only in the groups of every other area
// since 2026-12-16 the default values (seniority pleno, senior and especialista) go first into the record
@CcpBeforeSaveFromMainEntity(execute = {VisBusinessPutJobPostingDefaultValues.class, VisBusinessRegisterTheRecruitersOfTheJobPosting.class, VisBusinessClassifyTheAreaOfTheJobPosting.class, VisBusinessFindTheSkillsOfTheJobPosting.class, VisBusinessFindTheMostCoveredSkills.class,
		VisBusinessSaveTheResumeFilterOfTheJobPosting.class, VisBusinessSaveTheDescriptionOfTheJobPosting.class, VisBusinessSendTheResumesOfTheJobPosting.class,
		VisBusinessChooseThePublishingMinuteOfTheJobPosting.class},
		operationHandlers = {@CcpExceptionFlow(whenThrowing = VisErrorJobPostingWithoutSkills.class, thenExecute = {VisBusinessLogTheRefusedJobPosting.class}),
				@CcpExceptionFlow(whenThrowing = VisErrorJobPostingDescriptionNotSaved.class, thenExecute = {VisBusinessLogTheRefusedJobPosting.class})})
// since 2026-12-03 the owners of the resumes found (resumeIds) are told, through the user bot, about the job posting
// inserted: its whole text and the moment it was posted; since 2026-12-10 the job posting is also counted once for each
// resume found in the group of the month of the job postings of each resume (by the id of the resume, or by its LinkedIn while
// it is in vis_allow_linkedin_viewing): only on the insert, so the refused job postings do not count
@CcpAfterInsertFromMainEntity(execute = {VisBusinessTellTheOwnersAboutTheJobPosting.class, VisBusinessCountTheJobPostingInTheResumeTotals.class}, operationHandlers = {})
// since 2026-12-10 the delete of a job posting (a report of a fake job posting accepted by the support operator) takes it
// out of every group: the decorators of the groups take it out of the groups of the minute, of the resumes and of the
// skills and correct the counters of the day and of the month; this business takes its counts out of the group of the
// month of the job postings of each resume found
@CcpAfterDeleteFromMainEntity(execute = {VisBusinessUncountTheJobPostingInTheResumeTotals.class}, operationHandlers = {})
// one group per minute of publishing (since 2026-12-03; per hour until then), chosen before the save and kept in the
// record: the child is a JSON text with the text of the job posting and its id
@CcpEntityGrouperChild(value = {VisEntityVirtualJobPostingMinute.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"description"})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualJobPostingMinute.class, value = VisJobPostingMinuteCombinations.class)
// one group per resume found by the search and week of the saving: the child is a JSON text with the text of the job
// posting, the millisecond of its saving and its id
@CcpEntityGrouperChild(value = {VisEntityVirtualResumeJobPostingWeek.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"description", "timestamp"})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualResumeJobPostingWeek.class, value = VisJobPostingResumeWeekCombinations.class)
// one group per skill of the text (each one found and its parents) and week of the saving: the child is a JSON text with the
// millisecond of the saving of the job posting and its id
@CcpEntityGrouperChild(value = {VisEntityVirtualSkillJobPostingWeek.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"timestamp"})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualSkillJobPostingWeek.class, value = VisJobPostingSkillWeekCombinations.class)
// one group per ddd (10 is the home office) and hour of the saving, since 2026-12-17: the child is a JSON text with the text
// of the job posting with the header and the footer of the publishing, plain, ready for a WhatsApp group, the millisecond
// of the saving and its id; read for 24 hours, then deleted by VisBusinessPurgeTheJobPostingsOfTheDdds
@CcpEntityGrouperChild(value = {VisEntityVirtualJobPostingDddHour.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"timestamp"}, childFieldsProducers = {VisJobPostingWhatsAppTextChildField.class})
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualJobPostingDddHour.class, value = VisJobPostingDddHourCombinations.class)
// how many job postings were saved each day and each month (since 2026-12-04), by the millisecond of the saving. The
// counter of the current state reads the stored record before and after the write, so a refused job posting (not written)
// counts nothing; the weekly purge deletes the expired records by a query, outside the entity, so the counts stay
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionDayCounter.class}, counterKeyClass = VisJobPostingDayCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionDayCounter.class, value = VisInsertionDayCounterCombinations.class)
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionMonthCounter.class}, counterKeyClass = VisJobPostingMonthCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionMonthCounter.class, value = VisInsertionMonthCounterCombinations.class)
public class VisEntityJobPosting implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityJobPosting INSTANCE = new VisEntityJobPosting();

	private VisEntityJobPosting() {}

	/** The entity {@code vis_job_posting}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityJobPosting.class).entityInstance;

	/** Seeds the configuration of {@code /saveJobPosting} in the bot entities of jn and the texts of its hourly publishing in the groups. */
	public List<CcpBulkItem> getFirstRecordsToInsert() {
		List<CcpBulkItem> botSeeds = VisSupportSaveJobPostingBotConfiguration.getSeeds();
		List<CcpBulkItem> publishingTexts = VisJobPostingPublishingTexts.getSeeds();
		List<CcpBulkItem> seeds = new ArrayList<>(botSeeds);
		seeds.addAll(publishingTexts);
		return seeds;
	}

	/** The fields of the entity, with their validation rules: the home office (ddd 10) is chosen alone, as in the resume. */
	@CcpJsonGlobalValidations(customJsonValidators = {VisJsonValidatorHomeOfficeAlone.class})
	public static enum Fields implements CcpJsonFieldName{
		/**
		 * The {@code postId} field: the primary key, the SHA-1 of the text without the spaces around it and in upper case
		 * ({@code VisJsonTransformerJobPostingId}); up to 40 hexadecimal characters, with the sign of the hash of the Java
		 * when negative ({@code CcpHashDecorator}: 41 characters).
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		@CcpEntityFieldTransformer(VisJsonTransformerJobPostingId.class)
		postId,

		/** The {@code description} field: required, the text of the job posting, from 100 to 5,000 characters. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 100, maxLength = 5000)
		description,

		/**
		 * The {@code linkToShowResumes} field: the address of the screen {@code curriculos/buscar} with the filters of the
		 * resumes found and the text of the job posting; absent when no resume has any skill of the text.
		 */
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 500)
		linkToShowResumes,

		/** The {@code resumesCount} field: how many resumes the search of the filters found. */
		@CcpJsonFieldTypeNumberUnsigned
		resumesCount,

		/** The {@code avgExperience} field: the average years of experience of the resumes found that informed it. */
		@CcpJsonFieldTypeNumber
		avgExperience,

		/** The {@code avgClt} field: the average CLT claim of the resumes found that informed it. */
		@CcpJsonFieldTypeNumber
		avgClt,

		/** The {@code avgPj} field: the average PJ claim of the resumes found that informed it. */
		@CcpJsonFieldTypeNumber
		avgPj,

		/**
		 * The {@code timestamp} field: the millisecond of the saving, set by the command of the bot; it gives the minute of
		 * the publishing ({@code VisBusinessChooseThePublishingMinuteOfTheJobPosting}). A number, not the unsigned integer of
		 * {@code JnJsonCommonsFields}: the record crosses the queue of the entity as JSON, where the millisecond becomes a
		 * double written in scientific notation ({@code 1.76E12}), which the unsigned integer refuses; a double holds it
		 * exactly, and the index keeps it as {@code long}.
		 */
		@CcpJsonFieldTypeNumber
		timestamp,

		/**
		 * The {@code resumeIds} field (since 2026-12-01): the ids of the resumes the search of the filters found (the
		 * SHA-1 of their e-mails), written by {@code VisBusinessSaveTheResumeFilterOfTheJobPosting}; they give the groups
		 * of the week of the record ({@code VisJobPostingResumeWeekCombinations}). Absent when no resume was found.
		 */
		@CcpJsonFieldValidatorArray
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		resumeIds,

		/**
		 * The {@code skills} field (since 2026-12-02): the skills of the text, each one found and its parents, written by
		 * {@code VisBusinessFindTheSkillsOfTheJobPosting}; they give the groups of the week of the record by skill
		 * ({@code VisJobPostingSkillWeekCombinations}).
		 */
		@CcpJsonFieldValidatorArray
		@CcpJsonFieldTypeString(minLength = 2, maxLength = 50)
		skills,

		/**
		 * The {@code requiredSkills} field (since 2026-12-02): the skills the search of resumes of the job posting required,
		 * the largest set of its skills that some resume has, written by {@code VisBusinessFindTheMostCoveredSkills}; a
		 * resume has each one when it has the skill or one below it in the hierarchy.
		 */
		@CcpJsonFieldValidatorArray
		@CcpJsonFieldTypeString(minLength = 2, maxLength = 50)
		requiredSkills,

		/**
		 * The {@code publishingDay} field (since 2026-12-03): the day ({@code yyyyMMdd}) of the publishing of the job
		 * posting in the groups of technology, written by {@code VisBusinessChooseThePublishingMinuteOfTheJobPosting}.
		 */
		@CcpJsonFieldTypeString(minLength = 8, maxLength = 8, regexValidation = "^[0-9]{8}$")
		publishingDay,

		/**
		 * The {@code publishingMinute} field (since 2026-12-03): the minute of the day of the publishing,
		 * {@code hour * 60 + minute}, from 0 to 1439, written by {@code VisBusinessChooseThePublishingMinuteOfTheJobPosting};
		 * with {@link #publishingDay} it gives the group of the record ({@code VisJobPostingMinuteCombinations}). A number,
		 * as {@link #timestamp}: the record may cross the queue as JSON.
		 */
		@CcpJsonFieldTypeNumber
		publishingMinute,

		/**
		 * The {@code posterEmail} field (since 2026-12-10): the SHA-1 of the e-mail of the user who posted the job posting on
		 * the screen of the rankings, absent in the job postings of {@code /salvarVaga}. A report of the job posting
		 * accepted by the support operator locks this user for the month in {@code vis_job_posting_locked}.
		 */
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		posterEmail,

		/**
		 * The {@code seniority} field (since 2026-12-15): the seniorities the job posting is for, each one of
		 * {@code VisSeniorityType}, given by the endpoint of the engine of {@code /salvarVaga}. Since 2026-12-16 (decision of
		 * the user) a job posting saved without them (the bot, the screen of the rankings, the endpoint called without them,
		 * the automation without the line) is for {@code pleno}, {@code senior} and {@code especialista}; until then it was
		 * absent, and the job postings saved before keep it absent. It chooses the groups of technology the job posting is
		 * published in: the groups of any of its seniorities, or, when absent, only the groups of every seniority.
		 */
		@CcpJsonFieldDefaultValue(defaultStrings = {"pleno", "senior", "especialista"})
		@CcpJsonFieldValidatorArray(minSize = 1, maxSize = 6)
		@CcpJsonFieldTypeString(allowedValuesEnum = VisSeniorityType.class)
		seniority,

		/**
		 * The {@code technology} field (since 2026-12-16): whether the job posting is of technology, four or more skills
		 * of {@code vis_skill} in its text (two or more until 2026-12-17), written by {@code VisBusinessClassifyTheAreaOfTheJobPosting}. A job posting of
		 * technology goes to the groups of technology of its seniorities; one of another area, only to the groups of every
		 * other area. Absent in the records saved before, all of them of technology.
		 */
		@CcpJsonFieldTypeBoolean
		technology,

		/**
		 * The {@code source} field (since 2026-12-16): where the job posting came from, one of
		 * {@code VisJobPostingSource}: the automation, the bot, the endpoint called by curl or the screen of the rankings;
		 * {@code none} in the job postings saved before the field existed.
		 */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingSource.class)
		source,

		/**
		 * The {@code ddd} field (since 2026-12-17): the regions of the job posting, as the ones of the resume (10 is the home
		 * office, always alone), but the list may be empty, which is its default: the region was not informed. They give the
		 * groups of the record by ddd ({@code VisJobPostingDddHourCombinations}).
		 */
		@CcpJsonFieldDefaultValue(jsonProducer = VisBusinessPutTheEmptyDddOfTheJobPosting.class)
		@CcpJsonFieldValidatorArray(minSize = 0, maxSize = 67)
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,
		;
	}
}
