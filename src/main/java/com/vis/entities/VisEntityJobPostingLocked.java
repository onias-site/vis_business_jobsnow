package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityDisposable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.decorators.engine.JnDisposableEntity;
import com.vis.business.job.posting.VisJobPostingLockResult;
import com.vis.business.job.posting.VisJobPostingReportType;

/**
 * The users locked for the month by a decision of the support operator about a report of a fake job posting
 * ({@code /verifyFakeJobPostingReport}, since 2026-12-10): with the report accepted, who posted the job posting
 * ({@code result} {@code accepted}) cannot post another one; with the report reverted, who reported
 * ({@code result} {@code reverted}) cannot report another one. An inconclusive report locks nobody. The record keeps
 * the SHA-1 of the e-mail of the user ({@code email}), as the callers give it (no transformer: who posted a job posting
 * is kept in it only as the hash), and why the job posting was reported ({@code type}).
 * <p>
 * Discarded month by month ({@code monthly}): the lock lasts until the end of the month of the decision. The save of a
 * job posting and the report of one check it by id (FSED) and answer 429. Synchronous: it sends no message and has no
 * group; written by the support bot.
 */
@CcpEntityCache(3600)
@CcpEntityDisposable(value = JnDisposableEntity.class, timeOption = CcpEntityExpurgableOptions.monthly)
@CcpEntityFieldsValidator(VisEntityJobPostingLocked.Fields.class)
public class VisEntityJobPostingLocked implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityJobPostingLocked INSTANCE = new VisEntityJobPostingLocked();

	private VisEntityJobPostingLocked() {}

	/** The entity {@code vis_job_posting_locked}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityJobPostingLocked.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code email} field: part of the primary key, the SHA-1 of the e-mail of the user locked. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		email,

		/** The {@code result} field: part of the primary key, {@code accepted} (who posted) or {@code reverted} (who reported). */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingLockResult.class)
		result,

		/** The {@code type} field: required, why the job posting was reported. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(allowedValuesEnum = VisJobPostingReportType.class)
		type,
		;
	}
}
