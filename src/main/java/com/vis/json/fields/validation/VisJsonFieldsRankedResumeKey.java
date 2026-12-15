package com.vis.json.fields.validation;

import com.vis.business.resume.VisBusinessCompareTheSkillsWithTheRankedResume;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * Input rules of the comparison of the skills of a resume of the rankings with the resume of the logged-in user
 * ({@code VisBusinessCompareTheSkillsWithTheRankedResume.INSTANCE}): the e-mail of the user, which the session puts in the request, and the
 * key of the row of the ranking.
 */
public enum VisJsonFieldsRankedResumeKey implements CcpJsonFieldName {

	/** The {@code email} field: required, validated as in {@code JnJsonCommonsFields}. */
	@CcpJsonFieldValidatorRequired
	@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
	email,

	/** The {@code key} field: required, the key of the row of the ranking (the id of the resume or its allowed LinkedIn address). */
	@CcpJsonFieldValidatorRequired
	@CcpJsonFieldTypeString(minLength = 1, maxLength = 300)
	key,
}
