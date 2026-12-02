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
 * that asked for one skill in one week (since 2026-12-02): the skill is any of the text, each one found and its parents.
 * The child is a JSON text with the millisecond of the saving of the job posting ({@code timestamp}) and its id, so the
 * job postings of a skill, week by week, outlive the job postings themselves (they last a day). The week is the one of
 * the saving, by the Brazilian rule of the weeks ({@code CcpEntityExpurgableOptions.weekly}), its year being the year of
 * the week. Not a table of its own; cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualSkillJobPostingWeek.Fields.class)
public class VisEntityVirtualSkillJobPostingWeek {

	/** The entity {@code vis_virtual_skill_job_posting_week}, used only to calculate the id of the groups and to name them. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualSkillJobPostingWeek.class).entityInstance;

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
		/** A skill of the text of the job posting, found in it or a parent of one found, as the dictionary names it. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 2, maxLength = 50)
		skill,
		;
	}
}
