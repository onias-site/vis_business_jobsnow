package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumber;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;

/**
 * The API keys of the endpoint that saves job postings, {@code POST /resume/{email}/job-postings} of the vis API (since
 * 2026-12-16): a key is given to a robot that saves job postings, which sends it in the header {@code apiKey} instead of
 * the session of a login; since 2026-12-17 also of the one that lists them by ddd, {@code GET
 * /resume/{email}/job-postings/ddd/{ddd}}. A key is accepted only by those endpoints, only for the e-mail it was issued to (the one of the
 * path) and only until it expires (one year after it is issued). Only the SHA-256 of the key is kept, as the primary
 * key: the key itself is shown once, when it is issued (script 198), and a key lost is issued again. Deleting the record
 * revokes the key (the cache keeps it for at most 1 hour). Written only by the deploy scripts, never by the system.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityJobPostingApiKey.Fields.class)
public class VisEntityJobPostingApiKey implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityJobPostingApiKey INSTANCE = new VisEntityJobPostingApiKey();

	private VisEntityJobPostingApiKey() {}

	/** The entity {@code vis_job_posting_api_key}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityJobPostingApiKey.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The primary key: the SHA-256 of the key, as {@code CcpHashDecorator.asString} writes it. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 65, regexValidation = "^-?[0-9a-fA-F]+$")
		apiKeyHash,
		/** The SHA-1 of the e-mail the key was issued to, as the {@code posterEmail} of {@code vis_job_posting}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		posterEmail,
		/** The millisecond from which the key is no longer accepted. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeNumber
		expiresAt,
		;
	}
}
