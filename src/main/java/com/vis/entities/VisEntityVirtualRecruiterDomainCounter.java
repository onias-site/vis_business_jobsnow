package com.vis.entities;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;

/**
 * Virtual entity (no index of its own) whose id identifies, for each domain of the e-mails of the recruiters, the group of
 * {@code jn_grouper} that counts how many active recruiters ({@code vis_recruiter}, main side only) have it now: its child
 * is a single JSON text, {@code {"recruiters": n}}, kept by {@code @CcpEntityGrouperChildCounter} of
 * {@code vis_recruiter} with {@code JnGrouperChildCurrentCounterEntityBeforeWrite} (the current state: the deactivation
 * and the delete subtract, the reactivation adds back; a group that reaches 0 is deleted). The non-professional domains
 * (the {@code NONPROFESSIONALDOMAINS} of {@code jn_system_parameter}) are all counted in the group {@code freelancer}
 * (since 2026-12-04). Read by id (OQL). Cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualRecruiterDomainCounter.Fields.class)
public class VisEntityVirtualRecruiterDomainCounter {

	/** The entity {@code vis_virtual_recruiter_domain_counter}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualRecruiterDomainCounter.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/**
		 * The {@code domain} field: the primary key, the domain of the e-mail of the recruiters in lower case, or
		 * {@code freelancer} for the non-professional ones.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 100)
		domain,
		;
	}

	/**
	 * The combination of the group of a domain: {@code {"domain": "<domain>"}}.
	 * @param domain the domain in lower case, or {@code freelancer}
	 * @return the combination
	 */
	public static CcpJsonRepresentation getCombination(String domain) {
		CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON.put(Fields.domain, domain);
		return combination;
	}
}
