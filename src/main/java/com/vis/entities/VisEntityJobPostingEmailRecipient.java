package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityDisposable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityGrouperChildTotal;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.jn.entities.decorators.engine.JnDisposableEntity;
import com.jn.entities.decorators.engine.JnGrouperChildTotalEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * The recipients of the e-mail of resumes of a job posting of {@code /saveJobPosting} (since 2026-11-30): written by
 * {@code VisBusinessSendTheResumesToTheRecruiterOfTheJobPosting} only when the e-mail went (no failure of the sending and
 * an address not suppressed), one record per recipient, discarded day by day. Synchronous: it is written inside the queue
 * of {@code vis_job_posting}, never by an online request.
 */
@CcpEntityCache(3600)
@CcpEntityDisposable(value = JnDisposableEntity.class, timeOption = CcpEntityExpurgableOptions.daily)
// how many recipients there are now (since 2026-12-15): the child {"total": n} of the group of jn_virtual_records_total in
// jn_grouper, corrected on every write and by the hourly purge of the expired days; told by /sair of /salvarVaga
@CcpEntityGrouperChildTotal(JnGrouperChildTotalEntity.class)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityJobPostingEmailRecipient.Fields.class)
public class VisEntityJobPostingEmailRecipient implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityJobPostingEmailRecipient INSTANCE = new VisEntityJobPostingEmailRecipient();

	private VisEntityJobPostingEmailRecipient() {}

	/** The entity {@code vis_job_posting_email_recipient}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityJobPostingEmailRecipient.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code email} field: the primary key, the recipient of the e-mail, stored as its SHA-1 hash. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,
		;
	}
}
