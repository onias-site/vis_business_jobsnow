package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumberUnsigned;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.vis.json.fields.validation.VisJsonCommonsFields;

/**
 * Virtual entity whose id identifies the group of {@code JnEntityGrouper} of the job postings of one region (ddd, 10 is
 * the home office) saved in one hour of one day (since 2026-12-17): the child is a JSON text with the text of the job
 * posting ready to be sent to a WhatsApp group ({@code description}, with the header and the footer of the publishing,
 * {@code VisJobPostingWhatsAppTextChildField}), the millisecond of its saving ({@code timestamp}) and its id.
 * <p>
 * The job postings of a ddd last 24 hours in these groups. {@code jn_grouper} has no validity by record, so the hour of
 * the saving is in the key: {@code VisBusinessJobPostingsOfTheDdd} reads by id the groups of the last 24 hours, and
 * {@code VisBusinessPurgeTheJobPostingsOfTheDdds} deletes, every hour, the groups of the hours before them. Not a table of
 * its own; cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualJobPostingDddHour.Fields.class)
public class VisEntityVirtualJobPostingDddHour {

	/** The entity {@code vis_virtual_job_posting_ddd_hour}, used only to calculate the id of the groups and to name them. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualJobPostingDddHour.class).entityInstance;

	/** The fields of the entity. */
	public static enum Fields implements CcpJsonFieldName{
		/** The day of the saving, {@code yyyyMMdd}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 8, maxLength = 8)
		day,
		/** The hour of the saving, from 0 to 23. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeNumberUnsigned(maxValue = 23)
		hour,
		/** The region of the job posting, 10 for the home office, validated as in {@code VisJsonCommonsFields}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,
		;
	}
}
