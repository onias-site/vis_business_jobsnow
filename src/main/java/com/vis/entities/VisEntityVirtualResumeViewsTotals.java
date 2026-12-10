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
 * Virtual entity (no index of its own) whose id identifies the group of {@code jn_grouper} that counts the views of
 * every resume in a month (since 2026-12-10, child {@code vis_viewed_resume}; one group per month, {@code monthYear}): its
 * only child is a JSON text of counters, one key per resume with how many recruiters viewed it in the month (each
 * recruiter once a month, the month of the {@code date} of the view, as in {@link VisEntityResumeViewsOfTheMonth}). The key of a resume is its id in {@code vis_resume}, or its LinkedIn
 * address, readable, while the address is in {@link VisEntityAllowLinkedinViewing}: the address then stands for every
 * resume that uses it. Every view of every resume writes this record, so every write is an atomic script of the
 * database ({@code JnGrouperChildPreferredCounterOnBothSidesEntityBeforeWrite}). Read by id (OQL). Its field
 * {@code counter} always holds {@code resumeViews}. Cached for 1 hour.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityVirtualResumeViewsTotals.Fields.class)
public class VisEntityVirtualResumeViewsTotals {

	/** The entity {@code vis_virtual_resume_views_totals}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityVirtualResumeViewsTotals.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code counter} field: the primary key, always {@code resumeViews}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 50)
		counter,

		/** The {@code monthYear} field: part of the primary key, the month counted, as {@code yyyyMM} (since 2026-12-10). */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(regexValidation = "^[0-9]{4}(0[1-9]|1[0-2])$")
		monthYear,
		;
	}

	/** The name of the counting. */
	public static enum Values implements CcpJsonFieldName{
		/** What is counted: the views of each resume. */
		resumeViews,
		;
	}

	/**
	 * The combination of the group of a month: {@code {"counter": "resumeViews", "monthYear": "yyyyMM"}}.
	 * @param monthYear the month, as {@code yyyyMM}
	 * @return the combination
	 */
	public static CcpJsonRepresentation getCombination(String monthYear) {
		CcpJsonRepresentation combination = CcpOtherConstants.EMPTY_JSON
				.put(Fields.counter, Values.resumeViews)
				.put(Fields.monthYear, monthYear);
		return combination;
	}
}
