package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterDeleteAnyWhereFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterDeleteFromMainEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.operations.CcpAfterInsertFromMainEntity;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.vis.business.resume.VisBusinessPutTheLinkedinInTheResumeTotals;
import com.vis.business.resume.VisBusinessTakeTheLinkedinOutOfTheResumeTotals;
import com.vis.json.fields.validation.VisJsonCommonsFields;

/**
 * The LinkedIn addresses whose viewing is allowed (since 2026-12-10): one record per address ({@code linkedinAddress}),
 * kept as it came (readable, not as a hash), its only field and primary key. Cached for 1 hour.
 * <p>
 * In the groups with one counter per resume, one per month ({@code jn_grouper}, parents {@code vis_virtual_resume_views_totals},
 * the views, and {@code vis_virtual_resume_job_posting_totals}, since 2026-12-10, the job postings that found the
 * resume), an address of this entity is the key of the resumes that use it, in place of their ids in
 * {@code vis_resume}: the insert puts the address there ({@link VisBusinessPutTheLinkedinInTheResumeTotals})
 * and the delete, or the delete everywhere, puts the ids back ({@link VisBusinessTakeTheLinkedinOutOfTheResumeTotals}),
 * both in the group of the current month; the groups of the next months count under the address while it is here.
 * Asynchronous, as the entities that write in {@code jn_grouper}: the consumer of its queue writes one address at a
 * time ({@code CcpMensageriaRecordLocks}), so an insert and a delete of the same address do not cross.
 */
@CcpAfterInsertFromMainEntity(execute = {VisBusinessPutTheLinkedinInTheResumeTotals.class}, operationHandlers = {})
@CcpAfterDeleteFromMainEntity(execute = {VisBusinessTakeTheLinkedinOutOfTheResumeTotals.class}, operationHandlers = {})
@CcpAfterDeleteAnyWhereFromMainEntity(execute = {VisBusinessTakeTheLinkedinOutOfTheResumeTotals.class}, operationHandlers = {})
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityAllowLinkedinViewing.Fields.class)
public class VisEntityAllowLinkedinViewing implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityAllowLinkedinViewing INSTANCE = new VisEntityAllowLinkedinViewing();

	private VisEntityAllowLinkedinViewing() {}

	/** The entity {@code vis_allow_linkedin_viewing}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityAllowLinkedinViewing.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/**
		 * The {@code linkedinAddress} field: the primary key, the pure address of a LinkedIn profile, validated as in
		 * {@code VisJsonCommonsFields}.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		linkedinAddress,
		;
	}
}
