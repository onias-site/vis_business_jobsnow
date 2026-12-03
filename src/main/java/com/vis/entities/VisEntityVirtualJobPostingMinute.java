package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumberUnsigned;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;

/**
 * Virtual entity whose id identifies the group of {@code JnEntityGrouper} of one minute of one day of the job postings
 * saved by {@code /saveJobPosting} (since 2026-12-03; by the hour until then): the child is a JSON text with the text of
 * the job posting ({@code description}) and its id, at most 10 children per group. The minute is chosen before the save
 * ({@code VisBusinessChooseThePublishingMinuteOfTheJobPosting}) and kept in the record ({@code publishingDay},
 * {@code publishingMinute}), which gives the group ({@code VisJobPostingMinuteCombinations}). Not a table of its own;
 * cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualJobPostingMinute.Fields.class)
public class VisEntityVirtualJobPostingMinute {

	/** The entity {@code vis_virtual_job_posting_minute}, used only to calculate the id of the groups and to name them. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualJobPostingMinute.class).entityInstance;

	/** The fields of the entity. */
	public static enum Fields implements CcpJsonFieldName{
		/** The day of the publishing, {@code yyyyMMdd}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 8, maxLength = 8)
		day,
		/** The minute of the day of the publishing, {@code hour * 60 + minute}: from 0 to 1439. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeNumberUnsigned(maxValue = 1439)
		minute,
		;
	}
}
