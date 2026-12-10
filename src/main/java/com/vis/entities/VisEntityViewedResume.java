package com.vis.entities;

import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChild;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildCounter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperParentCombinations;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityTwin;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityVersionablePurge;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterInsertFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterSaveFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldTransformer;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.db.bulk.JnExecuteBulkOperation;
import com.jn.utils.JnDeleteKeysFromCache;
import com.jn.entities.decorators.engine.JnGrouperChildAsJsonEntityAfterWrite;
import com.jn.entities.decorators.engine.JnGrouperChildAsJsonEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnGrouperChildCounterOnBothSidesEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityAfterWrite;
import com.jn.entities.decorators.engine.JnGrouperChildEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnGrouperChildCurrentCounterEntityBeforeWrite;
import com.jn.entities.decorators.engine.JnInsertionDateEntity;
import com.jn.entities.fields.counters.JnInsertionYearMonthCounterKeys;
import com.vis.json.transformers.VisInsertionMonthCounterCombinations;
import com.vis.json.transformers.VisDddCounterCombinations;
import com.vis.json.transformers.VisInsertionDayCounterCombinations;
import com.jn.entities.fields.counters.JnInsertionDayCounterKeys;
import com.vis.json.transformers.VisDddCounterKeys;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityInsertionDate;
import com.jn.entities.decorators.engine.JnVersionableEntity;
import com.jn.entities.decorators.engine.JnVersionablePurgeEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.recruiter.VisBusinessReactivateRecruiterWhoViewed;
import com.vis.business.resume.VisBusinessTellTheOwnerAboutTheView;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.transformers.VisJsonTransformerLinkedinHash;
import com.vis.json.transformers.VisResumeDddCombinations;
import com.vis.json.transformers.VisResumeSkillsFromResumeChildField;
import com.vis.json.transformers.VisResumeViewsOfTheMonthCombinations;
import com.vis.json.transformers.VisViewedResumeMonthCombinations;
import com.vis.json.transformers.VisViewedResumeRecruiterCombinations;
import com.vis.json.transformers.VisViewedResumeRecruiterDomain;
import com.vis.json.transformers.VisViewerDomainCounterCombinations;
import com.vis.json.transformers.VisResumeViewsCounterCombinations;
import com.vis.json.transformers.VisResumeViewsCounterKeys;
import com.vis.json.transformers.VisResumeViewsTotalsCombinations;
import com.vis.json.transformers.VisResumeViewsTotalsKeys;
import com.jn.entities.decorators.engine.JnGrouperChildPreferredCounterOnBothSidesEntityBeforeWrite;

/**
 * The resumes viewed by each recruiter: one record per resume ({@code linkedin}) and recruiter ({@code email}). Both
 * keys are kept only as SHA-1 hashes (LGPD): this system avoids writing personal data in a readable form, so the
 * recruiter refers to the resume by an {@code alias} of their own choosing.
 * <p>
 * Every save also keeps the view in the group of the recruiter in the current month ({@code jn_grouper}, parent
 * {@code vis_viewed_resumes_of_the_month}): one JSON text per resume, with the {@code linkedin} as it came (readable),
 * the {@code alias} and the {@code date} of the save, in place of the earlier view of the same resume in that month; the
 * months before are kept. The deletes leave the groups as they are (they are a history). Since 2026-11-15 the same JSON
 * text also goes to the group of every view of the recruiter, whatever the month ({@code jn_grouper}, parent
 * {@code vis_viewed_resumes_of_the_recruiter}, the option "Listar todos" of the screen), one per resume as well; a view
 * moved to the twin moves its child to {@code jn_inactive_grouper} in both groups.
 * <p>
 * Every save also counts the view among the views of the month of the resume, for the screen "Quem me viu" of the
 * candidate ({@code jn_grouper}, parent {@code vis_resume_views_of_the_month}, one per e-mail that uses the LinkedIn
 * address): a single JSON with one counter per domain of recruiter, where each recruiter counts once per month (the
 * first save of the view in the month, even when the view went to the twin and came back, since 2026-11-14). The delete
 * everywhere of the resume deletes these groups.
 * <p>
 * Since 2026-11-21 every save also counts the view among all the views of the resume, whatever the month
 * ({@code jn_grouper}, parent {@code vis_virtual_resume_views_counter}, one group per e-mail that uses the LinkedIn
 * address, whose id is the id of the resume): {@code {"views": n}}, each recruiter counted once (a history). The delete
 * everywhere of the resume deletes this group too.
 * <p>
 * Both relationships are oneToMany (a view has one recruiter and one resume), so the parents are declared by
 * {@code @CcpEntityGrouperParentCombinations} and no field keeps their ids.
 * <p>
 * Every save also keeps the view in the group of each ddd of the viewed resume ({@code jn_grouper}, parent
 * {@code vis_virtual_viewed_resume_ddd_grouper}): a JSON text with btc, clt, disponibility, experience, spokenLanguage,
 * negotiableClaim (since 2026-11-14), pcd, pj, resumeType, temporallyJobTime and travel of the resume as it was at the view, and the id of the view. The
 * caller puts those values of the resume in the record being saved; only {@code ddd} is stored, so the next save knows
 * the groups the view leaves. A save again (a new view or a new alias) replaces the child.
 * <p>
 * A view makes an inactive recruiter active again ({@link VisBusinessReactivateRecruiterWhoViewed}).
 * <p>
 * Since 2026-11-12 the entity has the twin {@code vis_inactive_viewed_resume}: the delete moves the view there, and the
 * daily e-mail of resumes ({@code VisBusinessSendResumesToRecruiters}) no longer sends the recruiter a resume whose view
 * of theirs is in the twin. A new save of the view brings it back from the twin.
 * <p>
 * Since 2026-12-10 every save also counts the view in the group of the month of the totals of views of the resumes
 * ({@code jn_grouper}, parent {@code vis_virtual_resume_views_totals}, one group per month, the month of the {@code date}
 * of the view): one counter per resume, each recruiter once a month, under the id of the resume in {@code vis_resume} or, while the address is in
 * {@code vis_allow_linkedin_viewing}, under the LinkedIn address, readable.
 */
@CcpAfterSaveFromMainEntity(execute = {VisBusinessReactivateRecruiterWhoViewed.class}, operationHandlers = {})
@CcpAfterInsertFromMainEntity(execute = {VisBusinessTellTheOwnerAboutTheView.class}, operationHandlers = {})
@CcpEntityTwin(
		twinEntityName = "vis_inactive_viewed_resume",
		bulkExecutorClass = JnExecuteBulkOperation.class,
		functionToDeleteKeysInTheCacheClass = JnDeleteKeysFromCache.class
		)
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityVersionable(JnVersionableEntity.class)
@CcpEntityVersionablePurge(JnVersionablePurgeEntity.class)
@CcpEntityFieldsValidator(VisEntityViewedResume.Fields.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
// the views of the month of the recruiter, as JSON texts with the LinkedIn as it came, and the views of the month of the
// resume, counted by domain: both decorators stay before the field transformers, which store the LinkedIn and the
// e-mail of this entity as their SHA-1
// (the group of every view of the recruiter, whatever the month, is kept the same way: the option "Listar todos")
@CcpEntityGrouperChild(value = {VisEntityViewedResumesOfTheMonth.class, VisEntityViewedResumesOfTheRecruiter.class}, beforeDecoratorClass = JnGrouperChildAsJsonEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildAsJsonEntityAfterWrite.class)
// a view brought back from the twin finds its previous save there, so the recruiter is not counted again in the month
@CcpEntityGrouperChildCounter(value = {VisEntityResumeViewsOfTheMonth.class}, counterKeyClass = VisViewedResumeRecruiterDomain.class, beforeDecoratorClass = JnGrouperChildCounterOnBothSidesEntityBeforeWrite.class)
// a single group counts, for each domain of the recruiters, how many views they ever made (a history): the chart of the
// companies that view the most resumes in the screen Curiosities; a view brought back from the twin is not counted again
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualViewerDomainCounter.class}, counterKeyClass = VisViewedResumeRecruiterDomain.class, beforeDecoratorClass = JnGrouperChildCounterOnBothSidesEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualViewerDomainCounter.class, value = VisViewerDomainCounterCombinations.class)
// one group per resume (one per e-mail of the viewed LinkedIn address) counts how many views it ever had, each recruiter
// once (a history): {"views": n}; a view brought back from the twin is not counted again
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualResumeViewsCounter.class}, counterKeyClass = VisResumeViewsCounterKeys.class, beforeDecoratorClass = JnGrouperChildCounterOnBothSidesEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualResumeViewsCounter.class, value = VisResumeViewsCounterCombinations.class)
// 2026-12-10: the group of the month of the totals of views of every resume, each recruiter once a month; the key is
// the id of the resume or, while its viewing is allowed (vis_allow_linkedin_viewing), the LinkedIn address
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualResumeViewsTotals.class}, counterKeyClass = VisResumeViewsTotalsKeys.class, beforeDecoratorClass = JnGrouperChildPreferredCounterOnBothSidesEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualResumeViewsTotals.class, value = VisResumeViewsTotalsCombinations.class)
// the views of the resumes of each ddd: the child is a JSON text with these fields of the resume, as the caller of the
// save hands them over, and the id of the view
@CcpEntityGrouperChild(value = {VisEntityVirtualViewedResumeDddGrouper.class}, beforeDecoratorClass = JnGrouperChildEntityBeforeWrite.class, afterDecoratorClass = JnGrouperChildEntityAfterWrite.class,
		childFields = {"btc", "clt", "disponibility", "experience", "spokenLanguage", "negotiableClaim", "pcd", "pj", "resumeType", "temporallyJobTime", "travel"},
		childFieldsProducers = {VisResumeSkillsFromResumeChildField.class})
// the moment of the insertion of the record, kept in insertionDate across the saves and the moves between the sides
@CcpEntityInsertionDate(JnInsertionDateEntity.class)
// a single group (its childName tells the entity apart) counts, for each month of insertion (yyyyMM), how many records
// inserted in that month are active now: the insertion and the reactivation add 1, the deactivation and the delete subtract 1
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionMonthCounter.class}, counterKeyClass = JnInsertionYearMonthCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionMonthCounter.class, value = VisInsertionMonthCounterCombinations.class)
// the same counting by day of insertion (yyyyMMdd): the line chart by day of the screen Supply X Demand
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualInsertionDayCounter.class}, counterKeyClass = JnInsertionDayCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualInsertionDayCounter.class, value = VisInsertionDayCounterCombinations.class)
// a single group (its childName tells the entity apart) counts, for each ddd, how many active views have a resume that
// lists it: the totals of the folders of the screen Supply X Demand
@CcpEntityGrouperChildCounter(value = {VisEntityVirtualDddCounter.class}, counterKeyClass = VisDddCounterKeys.class, beforeDecoratorClass = JnGrouperChildCurrentCounterEntityBeforeWrite.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualDddCounter.class, value = VisDddCounterCombinations.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityViewedResumesOfTheMonth.class, value = VisViewedResumeMonthCombinations.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityViewedResumesOfTheRecruiter.class, value = VisViewedResumeRecruiterCombinations.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityVirtualViewedResumeDddGrouper.class, value = VisResumeDddCombinations.class)
@CcpEntityGrouperParentCombinations(parent = VisEntityResumeViewsOfTheMonth.class, value = VisResumeViewsOfTheMonthCombinations.class)
public class VisEntityViewedResume implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityViewedResume INSTANCE = new VisEntityViewedResume();

	private VisEntityViewedResume() {}

	/** The entity {@code vis_viewed_resume}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityViewedResume.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/**
		 * The {@code linkedin} field: part of the primary key, the LinkedIn address of the viewed resume; stored as its
		 * SHA-1 hash by {@code VisJsonTransformerLinkedinHash}.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(regexValidation = "^https://(www\\.)?linkedin\\.com/in/[a-zA-Z0-9-_%]*[a-zA-Z0-9_%]/?$")
		@CcpEntityFieldTransformer(VisJsonTransformerLinkedinHash.class)
		linkedin,

		/**
		 * The {@code email} field: part of the primary key, the e-mail of the recruiter who viewed the resume, validated
		 * as in {@code JnJsonCommonsFields}; stored as its SHA-1 hash by the {@code email} transformer of
		 * {@code JnJsonTransformersFieldsEntityDefault}.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,

		/**
		 * The {@code alias} field: required, text of 5 to 200 characters, the nickname the recruiter gave to the resume,
		 * since the resume itself is not kept in a readable form.
		 */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 5, maxLength = 200)
		alias,

		/**
		 * The {@code date} field: text, the date and time of the last save ({@code dd/MM/yyyy HH:mm:ss}), filled by the
		 * decorator of {@code @CcpEntityGrouperChild}.
		 */
		@CcpJsonFieldTypeString(exactLength = 19)
		date,

		/**
		 * The {@code ddd} field: list, the ddds of the viewed resume at the last save of the view, validated as in
		 * {@code VisJsonCommonsFields}; the groups of {@code vis_virtual_viewed_resume_ddd_grouper} the view is in.
		 */
		@CcpJsonFieldValidatorArray
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,

		/**
		 * The {@code insertionDate} field: the moment the record was inserted, kept by {@code @CcpEntityInsertionDate}
		 * (the value of the input is ignored), validated as in {@code JnJsonCommonsFields}.
		 */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		insertionDate,

		/**
		 * The {@code comment} field: text of 10 to 500 characters, not required (since 2026-11-12), why the view went to
		 * the twin; written by {@code /verifyLinkedinAddress} when the support operator finds that the LinkedIn of the
		 * resume exists and only this recruiter could not open it.
		 */
		@CcpJsonFieldTypeString(minLength = 10, maxLength = 500)
		comment,
	}
}
