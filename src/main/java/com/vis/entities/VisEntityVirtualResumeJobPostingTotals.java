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
 * Virtual entity (no index of its own) whose id identifies the single group of {@code jn_grouper} that counts the job
 * postings of the support bot that found each resume (since 2026-12-10, child {@code vis_job_posting}): its only child is
 * a JSON text of counters, one key per resume with how many job postings ever found it ({@code resumeIds} of each job
 * posting inserted, counted by {@code VisBusinessCountTheJobPostingInTheResumeTotals}; the refused ones are not inserted
 * and do not count; the weekly purge of the job postings keeps the counts). The key of a resume is its id in
 * {@code vis_resume}, or its LinkedIn address, readable, while the address is in {@link VisEntityAllowLinkedinViewing},
 * as in {@link VisEntityVirtualResumeViewsTotals}. Every job posting writes this record, so every write is an atomic
 * script of the database. Read by id (OQL). Its only field always holds {@code resumeJobPostings}. Cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualResumeJobPostingTotals.Fields.class)
public class VisEntityVirtualResumeJobPostingTotals {

	/** The entity {@code vis_virtual_resume_job_posting_totals}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualResumeJobPostingTotals.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code counter} field: the primary key, always {@code resumeJobPostings}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 50)
		counter,
		;
	}

	/** The name of the counting. */
	public static enum Values implements CcpJsonFieldName{
		/** What is counted: the job postings that found each resume. */
		resumeJobPostings,
		;
	}

	/**
	 * The combination of the group: {@code {"counter": "resumeJobPostings"}}.
	 * @return the combination
	 */
	public static CcpJsonRepresentation getCombination() {
		CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON.put(Fields.counter, Values.resumeJobPostings);
		return combination;
	}
}
