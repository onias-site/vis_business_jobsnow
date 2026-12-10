package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.vis.json.fields.validation.VisJsonCommonsFields;

/**
 * The LinkedIn addresses whose viewing is allowed (since 2026-12-10): one record per address ({@code linkedinAddress}),
 * kept as it came (readable, not as a hash), its only field and primary key. Synchronous: no message and no group of
 * {@code jn_grouper}. Cached for 1 hour.
 */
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
