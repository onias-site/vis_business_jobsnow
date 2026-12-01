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
 * Virtual entity whose id identifies the group of {@code JnEntityGrouper} of the job postings of {@code /saveJobPosting}
 * that found one resume in one week (since 2026-12-01): the child is a JSON text with the text of the job posting
 * ({@code description}), the millisecond of its saving ({@code timestamp}) and its id, so the owner of the resume reads,
 * week by week, the job postings whose search found the resume, even after the job postings themselves are discarded
 * (they last a day). The week is the one of the saving, by the Brazilian rule of the weeks
 * ({@code CcpEntityExpurgableOptions.weekly}), its year being the year of the week. Not a table of its own; cached for 1
 * hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualResumeJobPostingWeek.Fields.class)
public class VisEntityVirtualResumeJobPostingWeek {

	/** The entity {@code vis_virtual_resume_job_posting_week}, used only to calculate the id of the groups and to name them. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualResumeJobPostingWeek.class).entityInstance;

	/** The fields of the entity. */
	public static enum Fields implements CcpJsonFieldName{
		/** The year of the week of the saving ({@code YYYY}: December 31st of 2026 is in the first week of 2027). */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeNumberUnsigned(minValue = 2026, maxValue = 9999)
		year,
		/** The number of the week of the saving in its year, from 1 to 53. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeNumberUnsigned(minValue = 1, maxValue = 53)
		week,
		/**
		 * The id of the resume found by the search of the job posting: the SHA-1 of its e-mail, as {@code vis_resume} keeps
		 * it; up to 40 hexadecimal characters, with the sign of the hash of the Java when negative (41 characters).
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 41, regexValidation = "^-?[0-9a-fA-F]+$")
		resumeId,
		;
	}
}
